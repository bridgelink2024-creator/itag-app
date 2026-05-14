package com.example.itag

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.os.Handler
import android.os.Looper
import java.util.UUID

class BleManager(
    private val context: Context,
    private val listener: Listener
) {
    interface Listener {
        fun onStatusChanged(status: String)
        fun onBatteryLevel(level: Int)
        fun onRssiUpdated(rssi: Int)
        fun onDisconnected()
        fun onAlarmTrigger(reason: String)
    }

    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        manager.adapter
    }

    private val scanner: BluetoothLeScanner? get() = bluetoothAdapter?.bluetoothLeScanner
    private var gatt: BluetoothGatt? = null
    private val handler = Handler(Looper.getMainLooper())
    private var rssiMonitor: Runnable? = null

    fun startScanAndConnect(targetMac: String) {
        listener.onStatusChanged("正在扫描: $targetMac")
        scanner?.startScan(scanCallback)
    }

    fun disconnect() {
        gatt?.disconnect()
        gatt?.close()
        gatt = null
        stopRssiMonitor()
    }

    fun ringTag() {
        val characteristic = gatt
            ?.getService(UUIDS.SERVICE_ITAG)
            ?.getCharacteristic(UUIDS.CHAR_RING_WRITE)
        if (characteristic != null) {
            characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            characteristic.value = byteArrayOf(0x01)
            gatt?.writeCharacteristic(characteristic)
        } else {
            listener.onAlarmTrigger("未找到响铃特征")
        }
    }

    fun requestBattery() {
        val characteristic = gatt
            ?.getService(UUIDS.SERVICE_BATTERY)
            ?.getCharacteristic(UUIDS.CHAR_BATTERY_LEVEL)
        if (characteristic != null) {
            gatt?.readCharacteristic(characteristic)
        }
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device ?: return
            if (device.address == TARGET_MAC) {
                scanner?.stopScan(this)
                connect(device)
            }
        }
    }

    private fun connect(device: BluetoothDevice) {
        listener.onStatusChanged("正在连接 ${device.address}")
        gatt = device.connectGatt(context, false, gattCallback)
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothGatt.STATE_CONNECTED) {
                listener.onStatusChanged("已连接")
                gatt.discoverServices()
                startRssiMonitor(gatt)
            } else if (newState == BluetoothGatt.STATE_DISCONNECTED) {
                listener.onStatusChanged("已断开")
                stopRssiMonitor()
                listener.onDisconnected()
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            enableBatteryNotify(gatt)
            requestBattery()
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            if (characteristic.uuid == UUIDS.CHAR_BATTERY_LEVEL) {
                val level = characteristic.getIntValue(BluetoothGattCharacteristic.FORMAT_UINT8, 0)
                if (level != null) {
                    listener.onBatteryLevel(level)
                }
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            if (characteristic.uuid == UUIDS.CHAR_BATTERY_LEVEL) {
                val level = characteristic.getIntValue(BluetoothGattCharacteristic.FORMAT_UINT8, 0)
                if (level != null) {
                    listener.onBatteryLevel(level)
                }
            }
        }

        override fun onReadRemoteRssi(gatt: BluetoothGatt, rssi: Int, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                listener.onRssiUpdated(rssi)
                if (rssi < RSSI_ALERT_THRESHOLD) {
                    listener.onAlarmTrigger("距离过远")
                }
            }
        }
    }

    private fun enableBatteryNotify(gatt: BluetoothGatt) {
        val characteristic = gatt
            .getService(UUIDS.SERVICE_BATTERY)
            ?.getCharacteristic(UUIDS.CHAR_BATTERY_LEVEL) ?: return
        gatt.setCharacteristicNotification(characteristic, true)
        val descriptor = characteristic.getDescriptor(UUIDS.DESC_CONFIG)
        descriptor?.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
        if (descriptor != null) {
            gatt.writeDescriptor(descriptor)
        }
    }

    private fun startRssiMonitor(gatt: BluetoothGatt) {
        rssiMonitor = object : Runnable {
            override fun run() {
                gatt.readRemoteRssi()
                handler.postDelayed(this, RSSI_POLL_MS)
            }
        }
        handler.post(rssiMonitor!!)
    }

    private fun stopRssiMonitor() {
        rssiMonitor?.let { handler.removeCallbacks(it) }
        rssiMonitor = null
    }

    companion object {
        private const val RSSI_POLL_MS = 3000L
        private const val RSSI_ALERT_THRESHOLD = -80
        const val TARGET_MAC = "FF:FF:12:9B:C7:50"
    }

    private object UUIDS {
        val SERVICE_BATTERY: UUID = UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb")
        val CHAR_BATTERY_LEVEL: UUID = UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb")
        val SERVICE_ITAG: UUID = UUID.fromString("0000ffe0-0000-1000-8000-00805f9b34fb")
        val CHAR_RING_WRITE: UUID = UUID.fromString("0000ffe2-0000-1000-8000-00805f9b34fb")
        val DESC_CONFIG: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }
}

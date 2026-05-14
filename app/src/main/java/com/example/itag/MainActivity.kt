package com.example.itag

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity(), BleManager.Listener {
    private lateinit var statusText: TextView
    private lateinit var batteryText: TextView
    private lateinit var rssiText: TextView
    private lateinit var scanButton: Button
    private lateinit var ringTagButton: Button
    private lateinit var ringPhoneButton: Button
    private lateinit var stopAlarmButton: Button

    private lateinit var bleManager: BleManager
    private lateinit var alarmController: AlarmController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.statusText)
        batteryText = findViewById(R.id.batteryText)
        rssiText = findViewById(R.id.rssiText)
        scanButton = findViewById(R.id.scanButton)
        ringTagButton = findViewById(R.id.ringTagButton)
        ringPhoneButton = findViewById(R.id.ringPhoneButton)
        stopAlarmButton = findViewById(R.id.stopAlarmButton)

        alarmController = AlarmController(this)
        bleManager = BleManager(this, this)

        scanButton.setOnClickListener {
            ensurePermissions()
            bleManager.startScanAndConnect(BleManager.TARGET_MAC)
        }

        ringTagButton.setOnClickListener {
            bleManager.ringTag()
        }

        ringPhoneButton.setOnClickListener {
            alarmController.startAlarm()
        }

        stopAlarmButton.setOnClickListener {
            alarmController.stopAlarm()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        bleManager.disconnect()
    }

    private fun ensurePermissions() {
        val permissions = listOf(
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.ACCESS_FINE_LOCATION
        )

        val needed = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (needed.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, needed.toTypedArray(), 1001)
        }
    }

    override fun onStatusChanged(status: String) {
        statusText.text = status
    }

    override fun onBatteryLevel(level: Int) {
        batteryText.text = "电量: $level%"
        if (level <= 10) {
            onAlarmTrigger("电量过低")
        }
    }

    override fun onRssiUpdated(rssi: Int) {
        rssiText.text = "信号: $rssi dBm"
    }

    override fun onDisconnected() {
        onAlarmTrigger("设备断线")
    }

    override fun onAlarmTrigger(reason: String) {
        statusText.text = "报警: $reason"
        alarmController.startAlarm()
    }
}

package com.example.itag

import android.content.Context
import android.media.AudioAttributes
import android.media.ToneGenerator
import android.media.AudioManager

class AlarmController(context: Context) {
    private val toneGenerator = ToneGenerator(AudioManager.STREAM_ALARM, 100)

    fun startAlarm() {
        toneGenerator.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 2000)
    }

    fun stopAlarm() {
        toneGenerator.stopTone()
    }
}

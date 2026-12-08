package com.example.mathalarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        Prefs.setTarget(c, 0L)
        c.startForegroundService(Intent(c, AlarmService::class.java))
    }
}

/** 再起動でタイマーが消えないよう、残り時間があれば予約し直す */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val t = Prefs.target(c)
        if (t > System.currentTimeMillis()) Alarms.schedule(c, t)
    }
}

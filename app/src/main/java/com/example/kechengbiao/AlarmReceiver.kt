package com.example.kechengbiao

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_ALARM) return
        val isEnd = intent.getBooleanExtra(EXTRA_IS_END, false)
        RingingService.start(context.applicationContext, isEnd)
        BellScheduler.scheduleAll(context.applicationContext)
    }

    companion object {
        const val ACTION_ALARM = "com.example.kechengbiao.ACTION_ALARM_RING"
        const val EXTRA_PERIOD_INDEX = "period_index"
        const val EXTRA_IS_END = "is_end"
    }
}

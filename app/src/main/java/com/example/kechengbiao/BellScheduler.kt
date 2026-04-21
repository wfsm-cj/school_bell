package com.example.kechengbiao

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import java.util.Calendar

object BellScheduler {

    private const val TAG = "BellScheduler"
    private const val BASE_REQUEST = 7100
    /** 无精确闹钟权限时，允许在目标时间点之后的一段时间内触发（系统不必定时的「窗口」闹钟） */
    private const val INEXACT_WINDOW_MS = 120_000L

    fun requestCode(periodIndex: Int, isEnd: Boolean): Int =
        BASE_REQUEST + periodIndex * 2 + if (isEnd) 1 else 0

    fun scheduleAll(context: Context) {
        val appContext = context.applicationContext
        val bellPrefs = BellPreferences(appContext)
        cancelAll(appContext)
        if (!bellPrefs.isBroadcastEnabled()) return

        val am = appContext.getSystemService(AlarmManager::class.java)
        val periods = bellPrefs.getPeriods()
        for (i in periods.indices) {
            val p = periods[i]
            scheduleOne(am, appContext, i, p.startHour, p.startMinute, false)
            scheduleOne(am, appContext, i, p.endHour, p.endMinute, true)
        }
    }

    private fun scheduleOne(
        am: AlarmManager,
        context: Context,
        periodIndex: Int,
        hour: Int,
        minute: Int,
        isEnd: Boolean,
    ) {
        val trigger = nextTriggerMillis(hour, minute)
        val intent = alarmIntent(context, periodIndex, isEnd)
        val req = requestCode(periodIndex, isEnd)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PendingIntent.FLAG_IMMUTABLE
            } else {
                0
            })
        val pi = PendingIntent.getBroadcast(
            context,
            req,
            intent,
            flags,
        )

        try {
            scheduleDelivery(am, context, trigger, pi, req)
        } catch (e: SecurityException) {
            Log.w(TAG, "闹钟权限受限，使用非精确排程: ${e.message}")
            scheduleInexactBestEffort(am, trigger, pi)
        }
    }

    /**
     * - Android 12+ 且已授予「闹钟和提醒」：精确 + 低电耗可用
     * - Android 12+ 未授予：部分机型上 [AlarmManager.setAlarmClock]/[AlarmManager.setExact] 均会抛错，
     *   必须用 [AlarmManager.setWindow] 或 [AlarmManager.set]，不再调用 setAlarmClock。
     * - Android 12 以下：沿用系统原有精确闹钟接口
     */
    private fun scheduleDelivery(
        am: AlarmManager,
        context: Context,
        trigger: Long,
        pi: PendingIntent,
        @Suppress("UNUSED_PARAMETER") requestCode: Int,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi)
            } else {
                scheduleInexactBestEffort(am, trigger, pi)
            }
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi)
        } else {
            @Suppress("DEPRECATION")
            am.setExact(AlarmManager.RTC_WAKEUP, trigger, pi)
        }
    }

    private fun scheduleInexactBestEffort(am: AlarmManager, trigger: Long, pi: PendingIntent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setWindow(AlarmManager.RTC_WAKEUP, trigger, INEXACT_WINDOW_MS, pi)
            } else {
                @Suppress("DEPRECATION")
                am.set(AlarmManager.RTC_WAKEUP, trigger, pi)
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "setWindow 被拒，改用 set: ${e.message}")
            @Suppress("DEPRECATION")
            am.set(AlarmManager.RTC_WAKEUP, trigger, pi)
        }
    }

    fun cancelAll(context: Context) {
        val appContext = context.applicationContext
        val am = appContext.getSystemService(AlarmManager::class.java)
        val count = BellPreferences(appContext).getPeriods().size
        for (i in 0 until count) {
            cancelOne(am, appContext, i, false)
            cancelOne(am, appContext, i, true)
        }
    }

    private fun cancelOne(am: AlarmManager, context: Context, periodIndex: Int, isEnd: Boolean) {
        val intent = alarmIntent(context, periodIndex, isEnd)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PendingIntent.FLAG_IMMUTABLE
            } else {
                0
            })
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode(periodIndex, isEnd),
            intent,
            flags,
        )
        am.cancel(pi)
    }

    private fun alarmIntent(context: Context, periodIndex: Int, isEnd: Boolean): Intent =
        Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_ALARM
            putExtra(AlarmReceiver.EXTRA_PERIOD_INDEX, periodIndex)
            putExtra(AlarmReceiver.EXTRA_IS_END, isEnd)
        }

    fun nextTriggerMillis(hour: Int, minute: Int): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
        }
        if (cal.timeInMillis <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }
}

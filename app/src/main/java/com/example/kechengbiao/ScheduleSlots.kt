package com.example.kechengbiao

/** 一天 10 节课：上午 4、下午 4、晚上 2 */
object ScheduleSlots {
    const val PERIOD_COUNT = 10
    private const val MORNING = 4
    private const val AFTERNOON = 4

    fun isMorningIndex(i: Int): Boolean = i in 0 until MORNING
    fun isAfternoonIndex(i: Int): Boolean = i in MORNING until MORNING + AFTERNOON
    fun isEveningIndex(i: Int): Boolean = i in MORNING + AFTERNOON until PERIOD_COUNT

    fun isPeriodEnabled(prefs: BellPreferences, periodIndex: Int): Boolean =
        when {
            isMorningIndex(periodIndex) -> prefs.isMorningEnabled()
            isAfternoonIndex(periodIndex) -> prefs.isAfternoonEnabled()
            isEveningIndex(periodIndex) -> prefs.isEveningEnabled()
            else -> false
        }
}

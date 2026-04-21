package com.example.kechengbiao

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

class BellPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isMorningEnabled(): Boolean = prefs.getBoolean(KEY_MORNING, true)

    fun setMorningEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_MORNING, enabled).apply()
    }

    fun isAfternoonEnabled(): Boolean = prefs.getBoolean(KEY_AFTERNOON, true)

    fun setAfternoonEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AFTERNOON, enabled).apply()
    }

    fun isEveningEnabled(): Boolean = prefs.getBoolean(KEY_EVENING, true)

    fun setEveningEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_EVENING, enabled).apply()
    }

    fun getStartRingtoneUri(): String? = prefs.getString(KEY_URI_START, null)

    fun setStartRingtoneUri(uri: String?) {
        prefs.edit().putString(KEY_URI_START, uri).apply()
    }

    fun getEndRingtoneUri(): String? = prefs.getString(KEY_URI_END, null)

    fun setEndRingtoneUri(uri: String?) {
        prefs.edit().putString(KEY_URI_END, uri).apply()
    }

    fun getPeriods(): List<BellPeriod> {
        val defaults = defaultPeriods()
        val raw = prefs.getString(KEY_PERIODS, null) ?: return defaults
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until ScheduleSlots.PERIOD_COUNT) {
                    if (i < arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(
                            BellPeriod(
                                o.getInt("sh"),
                                o.getInt("sm"),
                                o.getInt("eh"),
                                o.getInt("em"),
                            ),
                        )
                    } else {
                        add(defaults[i])
                    }
                }
            }
        } catch (_: Exception) {
            defaults
        }
    }

    fun setPeriods(periods: List<BellPeriod>) {
        val arr = JSONArray()
        for (p in periods) {
            arr.put(
                JSONObject().apply {
                    put("sh", p.startHour)
                    put("sm", p.startMinute)
                    put("eh", p.endHour)
                    put("em", p.endMinute)
                },
            )
        }
        prefs.edit().putString(KEY_PERIODS, arr.toString()).apply()
    }

    /** 将课表恢复为应用内置的默认时间（与首次安装时相同），并写入本地 */
    fun resetPeriodsToBuiltInDefault() {
        setPeriods(defaultPeriods())
    }

    /**
     * 内置默认课表（与「重置为默认时间」一致）。
     * 上午/下午多为 45 分钟一节；晚自习第一节 60 分钟、第二节 90 分钟。
     */
    private fun defaultPeriods(): List<BellPeriod> = listOf(
        BellPeriod(8, 0, 8, 45),
        BellPeriod(8, 55, 9, 40),
        BellPeriod(10, 10, 10, 55),
        BellPeriod(11, 5, 11, 50),
        BellPeriod(14, 0, 14, 45),
        BellPeriod(14, 55, 15, 40),
        BellPeriod(15, 50, 16, 35),
        BellPeriod(16, 45, 17, 30),
        BellPeriod(19, 0, 20, 0),
        BellPeriod(20, 10, 21, 40),
    )

    companion object {
        private const val PREFS_NAME = "kechengbiao_bell"
        private const val KEY_MORNING = "slot_morning"
        private const val KEY_AFTERNOON = "slot_afternoon"
        private const val KEY_EVENING = "slot_evening"
        private const val KEY_URI_START = "uri_start"
        private const val KEY_URI_END = "uri_end"
        private const val KEY_PERIODS = "periods"
    }
}

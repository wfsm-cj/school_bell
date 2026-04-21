package com.example.kechengbiao

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

class BellPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isBroadcastEnabled(): Boolean = prefs.getBoolean(KEY_ENABLED, true)

    fun setBroadcastEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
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
        val raw = prefs.getString(KEY_PERIODS, null) ?: return defaultPeriods()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        BellPeriod(
                            o.getInt("sh"),
                            o.getInt("sm"),
                            o.getInt("eh"),
                            o.getInt("em"),
                        )
                    )
                }
            }
        } catch (_: Exception) {
            defaultPeriods()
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
                }
            )
        }
        prefs.edit().putString(KEY_PERIODS, arr.toString()).apply()
    }

    private fun defaultPeriods(): List<BellPeriod> = listOf(
        BellPeriod(8, 0, 8, 45),
        BellPeriod(8, 55, 9, 40),
        BellPeriod(10, 0, 10, 45),
        BellPeriod(10, 55, 11, 40),
    )

    companion object {
        private const val PREFS_NAME = "kechengbiao_bell"
        private const val KEY_ENABLED = "enabled"
        private const val KEY_URI_START = "uri_start"
        private const val KEY_URI_END = "uri_end"
        private const val KEY_PERIODS = "periods"
    }
}

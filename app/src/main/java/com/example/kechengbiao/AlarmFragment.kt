package com.example.kechengbiao

import android.app.AlarmManager
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar

class AlarmFragment : Fragment() {

    private lateinit var prefs: BellPreferences
    private lateinit var periodsAdapter: PeriodsAdapter
    private val periods = mutableListOf<BellPeriod>()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_alarm, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = BellPreferences(requireContext())
        normalizePeriods()

        periodsAdapter = PeriodsAdapter(periods) { index, isStart ->
            showTimePicker(index, isStart)
        }
        view.findViewById<RecyclerView>(R.id.recycler_periods).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = periodsAdapter
        }

        view.findViewById<MaterialButton>(R.id.btn_reset_default_times).setOnClickListener {
            prefs.resetPeriodsToBuiltInDefault()
            normalizePeriods()
            periodsAdapter.refreshAll()
            BellScheduler.scheduleAll(requireContext())
            Snackbar.make(view, R.string.msg_reset_default_success, Snackbar.LENGTH_SHORT).show()
        }

        view.findViewById<MaterialButton>(R.id.btn_save).setOnClickListener {
            prefs.setPeriods(periods.toList())
            BellScheduler.scheduleAll(requireContext())
            Snackbar.make(view, R.string.msg_save_success, Snackbar.LENGTH_SHORT).show()
        }

        view.findViewById<MaterialButton>(R.id.btn_settings).setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val am = requireContext().getSystemService(AlarmManager::class.java)
                if (am?.canScheduleExactAlarms() == false) {
                    startActivity(
                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).setData(
                            Uri.parse("package:${requireContext().packageName}"),
                        ),
                    )
                    return@setOnClickListener
                }
            }
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(
                    Uri.parse("package:${requireContext().packageName}"),
                ),
            )
        }
    }

    private fun normalizePeriods() {
        val saved = prefs.getPeriods()
        periods.clear()
        for (i in 0 until ScheduleSlots.PERIOD_COUNT) {
            periods.add(saved.getOrElse(i) { BellPeriod(8, 0, 9, 0) })
        }
    }

    private fun showTimePicker(periodIndex: Int, isStart: Boolean) {
        val p = periods[periodIndex]
        val hour = if (isStart) p.startHour else p.endHour
        val minute = if (isStart) p.startMinute else p.endMinute
        TimePickerDialog(
            requireContext(),
            { _, h, mi ->
                periods[periodIndex] = if (isStart) {
                    p.copy(startHour = h, startMinute = mi)
                } else {
                    p.copy(endHour = h, endMinute = mi)
                }
                periodsAdapter.refreshIndex(periodIndex)
            },
            hour,
            minute,
            true,
        ).show()
    }
}

package com.example.kechengbiao

import android.Manifest
import android.app.AlarmManager
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.switchmaterial.SwitchMaterial

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: BellPreferences
    private lateinit var periodsAdapter: PeriodsAdapter
    private val periods = mutableListOf<BellPeriod>()

    private val pickStartAudio = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        result.data?.data?.let { uri ->
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (_: SecurityException) {
            }
            prefs.setStartRingtoneUri(uri.toString())
            refreshAudioHints()
        }
    }

    private val pickEndAudio = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        result.data?.data?.let { uri ->
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (_: SecurityException) {
            }
            prefs.setEndRingtoneUri(uri.toString())
            refreshAudioHints()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        prefs = BellPreferences(this)
        normalizePeriods()

        findViewById<SwitchMaterial>(R.id.switch_morning).apply {
            isChecked = prefs.isMorningEnabled()
            setOnCheckedChangeListener { _, c ->
                prefs.setMorningEnabled(c)
                BellScheduler.scheduleAll(this@MainActivity)
            }
        }
        findViewById<SwitchMaterial>(R.id.switch_afternoon).apply {
            isChecked = prefs.isAfternoonEnabled()
            setOnCheckedChangeListener { _, c ->
                prefs.setAfternoonEnabled(c)
                BellScheduler.scheduleAll(this@MainActivity)
            }
        }
        findViewById<SwitchMaterial>(R.id.switch_evening).apply {
            isChecked = prefs.isEveningEnabled()
            setOnCheckedChangeListener { _, c ->
                prefs.setEveningEnabled(c)
                BellScheduler.scheduleAll(this@MainActivity)
            }
        }

        findViewById<MaterialButton>(R.id.btn_stop_ring).setOnClickListener {
            RingingService.stop(this)
        }

        findViewById<MaterialButton>(R.id.btn_pick_start).setOnClickListener {
            startAudioPicker(pickStartAudio)
        }
        findViewById<MaterialButton>(R.id.btn_pick_end).setOnClickListener {
            startAudioPicker(pickEndAudio)
        }

        periodsAdapter = PeriodsAdapter(periods) { index, isStart ->
            showTimePicker(index, isStart)
        }
        findViewById<RecyclerView>(R.id.recycler_periods).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = periodsAdapter
        }

        findViewById<MaterialButton>(R.id.btn_save).setOnClickListener {
            prefs.setPeriods(periods.toList())
            BellScheduler.scheduleAll(this)
        }

        findViewById<MaterialButton>(R.id.btn_settings).setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val am = getSystemService(AlarmManager::class.java)
                if (am?.canScheduleExactAlarms() == false) {
                    startActivity(
                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).setData(
                            Uri.parse("package:$packageName"),
                        ),
                    )
                    return@setOnClickListener
                }
            }
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(Uri.parse("package:$packageName")))
        }

        refreshAudioHints()
        maybeAskNotificationPermission()
        BellScheduler.scheduleAll(this)
    }

    private fun maybeAskNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            return
        }
        ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_NOTIFY)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_NOTIFY) {
            BellScheduler.scheduleAll(this)
        }
    }

    private fun startAudioPicker(callback: ActivityResultLauncher<Intent>) {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "audio/*"
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
        }
        callback.launch(intent)
    }

    private fun refreshAudioHints() {
        findViewById<TextView>(R.id.tv_start_hint).text =
            if (prefs.getStartRingtoneUri() != null) getString(R.string.tone_selected) else getString(R.string.tone_not_set)
        findViewById<TextView>(R.id.tv_end_hint).text =
            if (prefs.getEndRingtoneUri() != null) getString(R.string.tone_selected) else getString(R.string.tone_not_set)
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
            this,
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

    companion object {
        private const val REQ_NOTIFY = 4401
    }
}

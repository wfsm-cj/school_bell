package com.example.kechengbiao

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.switchmaterial.SwitchMaterial

class GeneralFragment : Fragment() {

    private lateinit var prefs: BellPreferences

    private val pickStartAudio = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        result.data?.data?.let { uri ->
            try {
                requireContext().contentResolver.takePersistableUriPermission(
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
                requireContext().contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (_: SecurityException) {
            }
            prefs.setEndRingtoneUri(uri.toString())
            refreshAudioHints()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_general, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = BellPreferences(requireContext())

        view.findViewById<SwitchMaterial>(R.id.switch_morning).apply {
            isChecked = prefs.isMorningEnabled()
            setOnCheckedChangeListener { _, c ->
                prefs.setMorningEnabled(c)
                BellScheduler.scheduleAll(requireContext())
            }
        }
        view.findViewById<SwitchMaterial>(R.id.switch_afternoon).apply {
            isChecked = prefs.isAfternoonEnabled()
            setOnCheckedChangeListener { _, c ->
                prefs.setAfternoonEnabled(c)
                BellScheduler.scheduleAll(requireContext())
            }
        }
        view.findViewById<SwitchMaterial>(R.id.switch_evening).apply {
            isChecked = prefs.isEveningEnabled()
            setOnCheckedChangeListener { _, c ->
                prefs.setEveningEnabled(c)
                BellScheduler.scheduleAll(requireContext())
            }
        }

        view.findViewById<MaterialButton>(R.id.btn_stop_ring).setOnClickListener {
            RingingService.stop(requireContext())
        }

        view.findViewById<MaterialButton>(R.id.btn_pick_start).setOnClickListener {
            startAudioPicker(pickStartAudio)
        }
        view.findViewById<MaterialButton>(R.id.btn_pick_end).setOnClickListener {
            startAudioPicker(pickEndAudio)
        }

        refreshAudioHints()
    }

    private fun startAudioPicker(callback: androidx.activity.result.ActivityResultLauncher<Intent>) {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "audio/*"
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
        }
        callback.launch(intent)
    }

    private fun refreshAudioHints() {
        val v = view ?: return
        v.findViewById<TextView>(R.id.tv_start_hint).text =
            if (prefs.getStartRingtoneUri() != null) getString(R.string.tone_selected) else getString(R.string.tone_not_set)
        v.findViewById<TextView>(R.id.tv_end_hint).text =
            if (prefs.getEndRingtoneUri() != null) getString(R.string.tone_selected) else getString(R.string.tone_not_set)
    }
}

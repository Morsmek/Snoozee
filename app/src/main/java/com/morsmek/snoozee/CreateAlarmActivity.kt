package com.morsmek.snoozee

import android.os.Bundle
import android.widget.ToggleButton
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.morsmek.snoozee.data.Alarm
import com.morsmek.snoozee.data.AlarmDatabase
import com.morsmek.snoozee.databinding.ActivityCreateAlarmBinding
import kotlinx.coroutines.launch
import java.util.Calendar

class CreateAlarmActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCreateAlarmBinding
    private val viewModel: AlarmViewModel by viewModels()
    private var existingAlarm: Alarm? = null

    private val dayButtons: List<Pair<String, () -> ToggleButton>> by lazy {
        listOf(
            "MON" to { binding.btnMon },
            "TUE" to { binding.btnTue },
            "WED" to { binding.btnWed },
            "THU" to { binding.btnThu },
            "FRI" to { binding.btnFri },
            "SAT" to { binding.btnSat },
            "SUN" to { binding.btnSun }
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCreateAlarmBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val alarmId = intent.getIntExtra("ALARM_ID", -1)
        if (alarmId != -1) {
            loadExistingAlarm(alarmId)
        } else {
            initWithCurrentTime()
        }

        binding.btnSave.setOnClickListener { saveAlarm() }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun loadExistingAlarm(id: Int) {
        lifecycleScope.launch {
            val alarm = AlarmDatabase.getDatabase(this@CreateAlarmActivity).alarmDao().getAlarmById(id)
            alarm?.let {
                existingAlarm = it
                binding.timePicker.hour = it.hour
                binding.timePicker.minute = it.minute
                binding.etLabel.setText(it.label)
                supportActionBar?.title = "Edit Alarm"

                val selectedDays = it.daysOfWeek.split(",").filter { d -> d.isNotBlank() }
                dayButtons.forEach { (day, btn) ->
                    btn().isChecked = day in selectedDays
                }
            }
        }
    }

    private fun initWithCurrentTime() {
        val cal = Calendar.getInstance()
        binding.timePicker.hour = cal.get(Calendar.HOUR_OF_DAY)
        binding.timePicker.minute = cal.get(Calendar.MINUTE)
        supportActionBar?.title = "New Alarm"
    }

    private fun saveAlarm() {
        val hour = binding.timePicker.hour
        val minute = binding.timePicker.minute
        val label = binding.etLabel.text.toString().trim()

        val selectedDays = dayButtons
            .filter { (_, btn) -> btn().isChecked }
            .map { (day, _) -> day }
            .joinToString(",")

        val alarm = (existingAlarm?.copy(
            hour = hour,
            minute = minute,
            label = label,
            daysOfWeek = selectedDays,
            isEnabled = true
        ) ?: Alarm(
            hour = hour,
            minute = minute,
            label = label,
            daysOfWeek = selectedDays,
            isEnabled = true
        ))

        if (existingAlarm != null) {
            viewModel.updateAlarm(alarm)
        } else {
            viewModel.addAlarm(alarm)
        }

        finish()
    }
}

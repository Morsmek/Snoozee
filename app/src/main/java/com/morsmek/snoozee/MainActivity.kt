package com.morsmek.snoozee

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.morsmek.snoozee.data.Alarm
import com.morsmek.snoozee.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: AlarmViewModel by viewModels()
    private lateinit var adapter: AlarmAdapter

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* no-op if denied — alarm still works without notification banner */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)

        adapter = AlarmAdapter(
            onToggle = { alarm, enabled -> viewModel.toggleAlarm(alarm, enabled) },
            onEdit = { alarm -> openCreateAlarm(alarm) },
            onDelete = { alarm -> confirmDelete(alarm) }
        )

        binding.rvAlarms.layoutManager = LinearLayoutManager(this)
        binding.rvAlarms.adapter = adapter

        viewModel.allAlarms.observe(this) { alarms ->
            adapter.submitList(alarms)
            binding.tvEmpty.isVisible = alarms.isEmpty()
        }

        binding.fabAddAlarm.setOnClickListener { openCreateAlarm(null) }

        requestPermissions()
    }

    private fun openCreateAlarm(alarm: Alarm?) {
        val intent = Intent(this, CreateAlarmActivity::class.java)
        alarm?.let { intent.putExtra("ALARM_ID", it.id) }
        startActivity(intent)
    }

    private fun confirmDelete(alarm: Alarm) {
        AlertDialog.Builder(this)
            .setTitle("Delete alarm?")
            .setMessage("\"${alarm.label.ifEmpty { alarm.getDisplayTime() }}\" will be removed.")
            .setPositiveButton("Delete") { _, _ ->
                viewModel.deleteAlarm(alarm)
                Snackbar.make(binding.root, "Alarm deleted", Snackbar.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun requestPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (!alarmManager.canScheduleExactAlarms()) {
                AlertDialog.Builder(this)
                    .setTitle("Permission required")
                    .setMessage("Snoozee needs permission to schedule exact alarms so it can wake you up at the right time.")
                    .setPositiveButton("Grant") { _, _ ->
                        startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                            data = Uri.parse("package:$packageName")
                        })
                    }
                    .setNegativeButton("Later", null)
                    .show()
            }
        }
    }
}

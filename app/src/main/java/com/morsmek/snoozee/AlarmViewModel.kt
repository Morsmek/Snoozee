package com.morsmek.snoozee

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.viewModelScope
import com.morsmek.snoozee.data.Alarm
import com.morsmek.snoozee.data.AlarmDatabase
import com.morsmek.snoozee.data.AlarmRepository
import com.morsmek.snoozee.util.AlarmScheduler
import kotlinx.coroutines.launch

class AlarmViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: AlarmRepository
    val allAlarms: LiveData<List<Alarm>>

    init {
        val dao = AlarmDatabase.getDatabase(application).alarmDao()
        repository = AlarmRepository(dao)
        allAlarms = repository.allAlarms
    }

    fun addAlarm(alarm: Alarm) = viewModelScope.launch {
        val id = repository.insert(alarm).toInt()
        val saved = alarm.copy(id = id)
        if (saved.isEnabled) AlarmScheduler.schedule(getApplication(), saved)
    }

    fun updateAlarm(alarm: Alarm) = viewModelScope.launch {
        repository.update(alarm)
        AlarmScheduler.cancel(getApplication(), alarm)
        if (alarm.isEnabled) AlarmScheduler.schedule(getApplication(), alarm)
    }

    fun deleteAlarm(alarm: Alarm) = viewModelScope.launch {
        AlarmScheduler.cancel(getApplication(), alarm)
        repository.delete(alarm)
    }

    fun toggleAlarm(alarm: Alarm, enabled: Boolean) = viewModelScope.launch {
        repository.setEnabled(alarm.id, enabled)
        if (enabled) {
            AlarmScheduler.schedule(getApplication(), alarm.copy(isEnabled = true))
        } else {
            AlarmScheduler.cancel(getApplication(), alarm)
        }
    }
}

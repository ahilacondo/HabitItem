package com.solucionesmoviles.habititem

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class HabitViewModel(private val dao: HabitDao) : ViewModel() {

    val habits: StateFlow<List<Habit>> = dao.getAllHabits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addHabit(title: String, description: String, weeklyGoal: Int) {
        viewModelScope.launch {
            dao.insert(
                Habit(
                    title = title,
                    description = description,
                    weeklyGoal = weeklyGoal,
                    completedDates = emptyList()
                )
            )
        }
    }

    fun toggleHabit(habit: Habit, isChecked: Boolean) {
        val today = LocalDate.now().toString()
        val newDates = habit.completedDates.toMutableList()

        if (isChecked) {
            if (!newDates.contains(today)) newDates.add(today)
        } else {
            newDates.remove(today)
        }

        viewModelScope.launch {
            dao.update(habit.copy(completedDates = newDates))
        }
    }

    fun deleteHabit(habit: Habit) {
        viewModelScope.launch {
            dao.delete(habit)
        }
    }
}

class HabitViewModelFactory(private val dao: HabitDao) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HabitViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return HabitViewModel(dao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
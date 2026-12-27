package com.example.deepfocus.ui.today

import androidx.lifecycle.ViewModel
import com.example.deepfocus.AppContainer
import com.example.deepfocus.data.model.FocusTask
import com.example.deepfocus.data.repository.SessionRepository
import com.example.deepfocus.data.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

class TodayViewModel(
    private val taskRepository: TaskRepository = AppContainer.taskRepository,
    sessionRepository: SessionRepository = AppContainer.sessionRepository,
) : ViewModel() {

    val tasks: StateFlow<List<FocusTask>> = taskRepository.tasks
    val completedTodayTaskIds: Flow<Set<Long>> = sessionRepository.completedTodayTaskIds

    // The dialog checks the input first and shows the error. These checks are a safety net:
    // bad input never reaches the repository, whoever calls these functions.
    fun addTask(title: String, minutes: Int) {
        if (validateTask(title, minutes) != null) return
        taskRepository.add(title.trim(), minutes)
    }

    fun updateTask(task: FocusTask) {
        if (validateTask(task.title, task.minutes) != null) return
        taskRepository.update(task.copy(title = task.title.trim()))
    }

    fun deleteTask(task: FocusTask) {
        taskRepository.delete(task)
    }

    fun restoreTask(task: FocusTask) {
        taskRepository.restore(task)
    }
}

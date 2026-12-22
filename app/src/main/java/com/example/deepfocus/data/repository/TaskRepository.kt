package com.example.deepfocus.data.repository

import com.example.deepfocus.data.model.FocusTask
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class TaskRepository {
    private val _tasks = MutableStateFlow<List<FocusTask>>(emptyList())
    val tasks: StateFlow<List<FocusTask>> = _tasks.asStateFlow()
    private var nextId: Long = 1

    fun add(title: String, minutes: Int) {
        val id = nextId++ // outside update { }: it changes nextId, so it must run exactly once
        _tasks.update { current ->
            val order = (current.maxOfOrNull { it.order } ?: -1) + 1 // new target goes to the end
            current + FocusTask(id = id, title = title, minutes = minutes, order = order)
        }
    }

    fun update(task: FocusTask) {
        _tasks.update { current -> current.map { t -> if (t.id == task.id) task else t } }
    }

    fun delete(task: FocusTask) {
        _tasks.update { current -> current.filterNot { it.id == task.id } }
    }

    fun restore(task: FocusTask) {
        _tasks.update { current -> (current + task).sortedBy { it.order } }
    }

    fun getTask(id: Long): FocusTask? {
        return _tasks.value.find { it.id == id }
    }

}

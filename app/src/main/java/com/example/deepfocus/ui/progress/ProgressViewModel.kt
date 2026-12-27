package com.example.deepfocus.ui.progress


import android.os.Build
import androidx.annotation.RequiresApi
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.deepfocus.AppContainer
import com.example.deepfocus.data.model.FocusSession
import com.example.deepfocus.data.model.FocusTask
import com.example.deepfocus.data.repository.SessionRepository
import com.example.deepfocus.data.repository.TaskRepository
import com.example.deepfocus.data.repository.completedTaskIdsOn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class ProgressUiState(
    val streak: Int = 0,
    val todayMinutes: Int = 0,
    val doneCount: Int = 0,
    val totalCount: Int = 0,
)



class ProgressViewModel(
    sessionRepository: SessionRepository = AppContainer.sessionRepository,
    taskRepository: TaskRepository = AppContainer.taskRepository
) : ViewModel() {

    @RequiresApi(Build.VERSION_CODES.O)
    val uiState: StateFlow<ProgressUiState> = combine(
        taskRepository.tasks,
        sessionRepository.sessions,
    ) { tasks, sessions ->
        buildState(tasks, sessions, LocalDate.now())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProgressUiState())
}

@RequiresApi(Build.VERSION_CODES.O)
fun buildState(
    tasks: List<FocusTask>,
    sessions: List<FocusSession>,
    today: LocalDate,
): ProgressUiState {
    val completedDates = sessions.filter { it.completed }.map { it.date() }.toSet()

    // Your part: the seconds focused today
    val todaySeconds =  sessions.filter { it.date() == today }.sumOf { it.focusedSeconds }

    // Count tasks, not ids: a deleted target still has sessions, but must not be counted
    val doneIds = completedTaskIdsOn(today, sessions)
    val doneCount = tasks.count { it.id in doneIds }

    return ProgressUiState(
        streak = calculateStreak(completedDates, today),
        todayMinutes = todaySeconds / 60,
        doneCount = doneCount,
        totalCount = tasks.size,
    )
}

// The day a session ended
@RequiresApi(Build.VERSION_CODES.O)
fun FocusSession.date(): LocalDate =
    Instant.ofEpochMilli(endedAt).atZone(ZoneId.systemDefault()).toLocalDate()

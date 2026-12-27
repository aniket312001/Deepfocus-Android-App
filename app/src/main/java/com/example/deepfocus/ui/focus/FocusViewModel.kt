package com.example.deepfocus.ui.focus

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.deepfocus.AppContainer
import com.example.deepfocus.data.model.FocusTask
import com.example.deepfocus.data.repository.SessionRepository
import com.example.deepfocus.data.repository.TaskRepository
import com.example.deepfocus.data.repository.completedTaskIdsOn
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

// How often the loop looks at the clock. The number on screen is at most this late.
private const val TICK_MS = 250L

// Shorter sessions are not saved: they are accidental taps.
private const val MIN_SESSION_SECONDS = 60

// Everything the Focus screen draws, in one object. The screen only reads it.
data class FocusUiState(
    val title: String,
    val totalMs: Long,
    val remainingMs: Long,
    val timer: TimerState,
    val nextTask: FocusTask? = null, // filled in when the session ends; null = nothing left to offer
) {
    // How full the ring is: 1 = all time left, 0 = none left. Not stored, worked out each time it is read.
    // toFloat() first: Long / Long drops the decimals (30000 / 60000 = 0, not 0.5).
    val fraction: Float
        get() = if (totalMs == 0L) 0f else remainingMs.toFloat() / totalMs
}

class FocusViewModel(
    private val taskId: Long,
    private val taskRepository: TaskRepository = AppContainer.taskRepository,
    private val sessionRepository: SessionRepository = AppContainer.sessionRepository,
) : ViewModel() {

    // null = the task was not found. Same private/public pair as in TaskRepository:
    // only this ViewModel can change the state, the screen can only read it.
    private val _uiState = MutableStateFlow<FocusUiState?>(null)
    val uiState: StateFlow<FocusUiState?> = _uiState.asStateFlow()

    // The running countdown loop. Kept so pause() and stop() can cancel it.
    // Must stay ABOVE init: init starts the loop, and a "= null" written below init would run after it.
    private var tickJob: Job? = null

    // Real date and time of the start, for the saved session. Also above init, for the same reason.
    private var startedAt = 0L

    // Runs once, when the ViewModel is created. Keep it below the properties:
    // Kotlin runs the class from top to bottom, so init must come after what it uses.
    init {
        val task = taskRepository.getTask(taskId)
        // Not found happens after Android closed the app in the background: the screens come back,
        // but the in-memory list is empty again. Then the state stays null.
        if (task != null) {
            val totalMs = task.minutes * 60_000L // 1 minute = 60,000 ms; the L makes the result a Long
            _uiState.value = FocusUiState(
                title = task.title,
                totalMs = totalMs,
                remainingMs = totalMs, // nothing has run yet
                timer = TimerState.Idle,
            )
            startedAt = System.currentTimeMillis() // set once: resume() must not change it
            startTicking(totalMs) // Start was already tapped on Today, so the timer starts right away
        }
    }

    fun pause() {
        val timer = _uiState.value?.timer
        if (timer !is TimerState.Running) return // only a running timer can pause
        tickJob?.cancel()
        // Ask the clock again instead of using the last tick's value, which can be up to TICK_MS old.
        val left = (timer.endAt - SystemClock.elapsedRealtime()).coerceAtLeast(0)
        _uiState.update { it?.copy(remainingMs = left, timer = TimerState.Paused(left)) }
    }

    fun resume() {
        val timer = _uiState.value?.timer
        if (timer !is TimerState.Paused) return // only a paused timer can resume
        startTicking(timer.remainingMs) // a new endAt, counted from now
    }

    fun stop() {
        // How much time was left at this moment. A paused timer already knows, a running one asks the clock.
        val left = when (val timer = _uiState.value?.timer) {
            is TimerState.Running -> (timer.endAt - SystemClock.elapsedRealtime()).coerceAtLeast(0)
            is TimerState.Paused -> timer.remainingMs
            else -> return // nothing to stop
        }
        tickJob?.cancel()
        finish(remainingMs = left, completed = false)
    }

    // Remember when the time is up (endAt), then keep asking the clock how long is left.
    // Never "subtract 1 every second": a tick can come late, the clock is always right.
    private fun startTicking(remainingMs: Long) {
        if (tickJob?.isActive == true) return // one loop only: two would both write the time
        val endAt = SystemClock.elapsedRealtime() + remainingMs
        _uiState.update { it?.copy(timer = TimerState.Running(endAt)) }

        // viewModelScope cancels this loop by itself when the ViewModel is cleared (Back leaves Focus).
        tickJob = viewModelScope.launch {
            while (true) {
                val left = (endAt - SystemClock.elapsedRealtime()).coerceAtLeast(0) // a late tick could go below 0
                _uiState.update { it?.copy(remainingMs = left) }
                if (left == 0L) {
                    finish(remainingMs = 0, completed = true)
                    break
                }
                delay(TICK_MS) // cancel() stops the loop here
            }
        }
    }

    // Both ends of a session come here: reaching 0 (completed) and Stop (not completed).
    private fun finish(remainingMs: Long, completed: Boolean) {
        val state = _uiState.value ?: return
        // Pauses are not counted: the remaining time stands still while the timer is paused.
        val focusedSeconds = ((state.totalMs - remainingMs) / 1000).toInt()
        if (focusedSeconds >= MIN_SESSION_SECONDS) {
            sessionRepository.add(
                taskId = taskId,
                startedAt = startedAt,
                endedAt = System.currentTimeMillis(),
                focusedSeconds = focusedSeconds,
                completed = completed,
            )
        }
        // After add(), so the target that was just completed already counts as done.
        val doneIds = completedTaskIdsOn(LocalDate.now(), sessionRepository.sessions.value)
        val next = findNextTask(taskRepository.tasks.value, doneIds, currentId = taskId)
        _uiState.update {
            it?.copy(remainingMs = remainingMs, timer = TimerState.Finished(completed), nextTask = next)
        }
    }
}

// The first target in list order that is not done today. The current one is skipped too:
// after stopping Kotlin early, "Start next: Kotlin" would make no sense.
fun findNextTask(tasks: List<FocusTask>, doneIds: Set<Long>, currentId: Long): FocusTask? =
    tasks
        .filter { it.id != currentId && it.id !in doneIds }
        .minByOrNull { it.order }

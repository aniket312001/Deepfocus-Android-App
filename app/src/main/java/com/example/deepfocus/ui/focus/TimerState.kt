package com.example.deepfocus.ui.focus

sealed interface TimerState {
    data object Idle: TimerState
    data class Finished(val completed: Boolean): TimerState // true = reached 0, false = stopped early
    data class Running(val endAt : Long): TimerState
    data class Paused(val remainingMs : Long): TimerState
}
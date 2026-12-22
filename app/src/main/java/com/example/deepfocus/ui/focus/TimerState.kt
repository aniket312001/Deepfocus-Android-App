package com.example.deepfocus.ui.focus

sealed interface TimerState {
    data object Idle: TimerState
    data object Finished: TimerState
    data class Running(val endAt : Long): TimerState
    data class Paused(val remainingMs : Long): TimerState
}
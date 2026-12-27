package com.example.deepfocus.data.model

// One finished focus session: a record of what really happened. Never edited after it is saved.
data class FocusSession(
    val id: Long,
    val taskId: Long,        // which target it was for (FocusTask.id)
    val startedAt: Long,     // wall-clock time in ms, from System.currentTimeMillis()
    val endedAt: Long,       // same clock as startedAt
    val focusedSeconds: Int, // time really focused, pauses not counted
    val completed: Boolean,  // true = the timer reached 0, false = stopped early
)

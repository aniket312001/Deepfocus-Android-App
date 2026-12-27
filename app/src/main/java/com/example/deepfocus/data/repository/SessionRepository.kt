package com.example.deepfocus.data.repository

import com.example.deepfocus.data.model.FocusSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// Keeps every saved focus session. In memory for now: the list is empty again after the app is closed.
class SessionRepository {
    private val _sessions = MutableStateFlow<List<FocusSession>>(emptyList())
    val sessions: StateFlow<List<FocusSession>> = _sessions.asStateFlow()
    private var nextId: Long = 1

    // The targets done today. Worked out from sessions, not stored, so the two can never disagree.
    val completedTodayTaskIds: Flow<Set<Long>> =
        sessions.map { list -> completedTaskIdsOn(LocalDate.now(), list) }

    // Only add, no update or delete: a session is history.
    fun add(taskId: Long, startedAt: Long, endedAt: Long, focusedSeconds: Int, completed: Boolean) {
        val session = FocusSession(
            id = nextId++, // outside update { }, so it runs exactly once
            taskId = taskId,
            startedAt = startedAt,
            endedAt = endedAt,
            focusedSeconds = focusedSeconds,
            completed = completed,
        )
        _sessions.update { current -> current + session }
    }
}

// Ids of the targets with at least one completed session that ended on this date.
// A plain function: the date is passed in, so it can be tested with any day.
fun completedTaskIdsOn(
    date: LocalDate,
    sessions: List<FocusSession>,
    zone: ZoneId = ZoneId.systemDefault(),
): Set<Long> =
    sessions
        .filter { it.completed && Instant.ofEpochMilli(it.endedAt).atZone(zone).toLocalDate() == date }
        .map { it.taskId }
        .toSet()

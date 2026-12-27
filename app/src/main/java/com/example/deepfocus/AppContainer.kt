package com.example.deepfocus

import com.example.deepfocus.data.repository.SessionRepository
import com.example.deepfocus.data.repository.TaskRepository

// One shared instance of every repository. Every ViewModel uses these, so all screens see the same data.
// Day 7 turns this into a class created by DeepFocusApp, because Room will need the app Context.
object AppContainer {
    val taskRepository = TaskRepository()
    val sessionRepository = SessionRepository()
}

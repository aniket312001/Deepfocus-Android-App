package com.example.deepfocus.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable data object TodayRoute : NavKey
@Serializable data object ProgressRoute : NavKey
@Serializable data object SettingsRoute : NavKey
@Serializable data class FocusRoute(val taskId: Long) : NavKey
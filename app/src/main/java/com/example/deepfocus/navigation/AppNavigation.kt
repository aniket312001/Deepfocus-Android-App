package com.example.deepfocus.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.deepfocus.ui.focus.FocusScreen
import com.example.deepfocus.ui.progress.ProgressScreen
import com.example.deepfocus.ui.settings.SettingsScreen
import com.example.deepfocus.ui.today.TodayScreen

@Composable
fun AppNavigation() {
    val backStack = rememberNavBackStack(TodayRoute)   // the list, starts with Today
    val current = backStack.lastOrNull()               // the screen on top

    Scaffold(
        bottomBar = {
            if (current !is FocusRoute) {              // hide the bar on Focus
                NavigationBar {
                    NavigationBarItem(
                        selected = current == TodayRoute,
                        onClick = { backStack.goToTab(TodayRoute) },
                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                        label = { Text("Today") },
                    )
                    NavigationBarItem(
                        selected = current == ProgressRoute,
                        onClick = { backStack.goToTab(ProgressRoute) },
                        icon = { Icon(Icons.Default.DateRange, contentDescription = null) },
                        label = { Text("Progress") },
                    )
                    NavigationBarItem(
                        selected = current == SettingsRoute,
                        onClick = { backStack.goToTab(SettingsRoute) },
                        icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                        label = { Text("Settings") },
                    )
                }
            }
        }
    ) { innerPadding ->
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            modifier = Modifier.padding(innerPadding),
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),  // keeps each screen's remembered state
                rememberViewModelStoreNavEntryDecorator(),       // gives each screen its own ViewModel
            ),
            entryProvider = entryProvider {
                entry<TodayRoute> {
                    TodayScreen(onStart = { taskId -> backStack.add(FocusRoute(taskId)) })
                }
                entry<ProgressRoute> { ProgressScreen() }
                entry<SettingsRoute> { SettingsScreen() }
                entry<FocusRoute> { route ->
                    FocusScreen(
                        taskId = route.taskId,
                        // Replace, not add: Back then goes to Today, not to the finished timer.
                        onStartNext = { nextId -> backStack[backStack.lastIndex] = FocusRoute(nextId) },
                        onBackToToday = { backStack.goToTab(TodayRoute) },
                    )
                }
            },
        )
    }
}

// Tabs: Today always stays at the bottom, so Back from Progress/Settings goes to Today.
private fun NavBackStack<NavKey>.goToTab(tab: NavKey) {
    clear()
    add(TodayRoute)
    if (tab != TodayRoute) add(tab)
}
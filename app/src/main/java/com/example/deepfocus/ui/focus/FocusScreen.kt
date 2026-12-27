package com.example.deepfocus.ui.focus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.deepfocus.R
import com.example.deepfocus.data.model.FocusTask
import com.example.deepfocus.ui.theme.DeepFocusTheme

// Connects FocusViewModel to the UI. Everything visible is drawn by FocusContent.
@Composable
fun FocusScreen(
    taskId: Long,
    onStartNext: (taskId: Long) -> Unit,
    onBackToToday: () -> Unit,
    modifier: Modifier = Modifier,
    // The lambda runs only the first time. After a rotation the same ViewModel comes back,
    // so the timer keeps going. Each visit to Focus gets a new ViewModel
    // (rememberViewModelStoreNavEntryDecorator in AppNavigation).
    viewModel: FocusViewModel = viewModel { FocusViewModel(taskId) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Keep the screen on while the timer runs. The key (running) makes this run again when it changes;
    // onDispose switches it off: on pause, at the end, and when you leave Focus.
    val running = state?.timer is TimerState.Running
    val view = LocalView.current
    DisposableEffect(view, running) {
        view.keepScreenOn = running
        onDispose { view.keepScreenOn = false }
    }

    when (val current = state) { // a local val, so Kotlin knows it is not null in the else branch
        null -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.target_not_found), style = MaterialTheme.typography.bodyLarge)
        }
        else -> FocusContent(
            state = current,
            onPause = viewModel::pause,
            onResume = viewModel::resume,
            onStop = viewModel::stop,
            onStartNext = onStartNext,
            onBackToToday = onBackToToday,
            modifier = modifier,
        )
    }
}

// No ViewModel in here, only data and lambdas, so a @Preview can show it with a fake state.
@Composable
private fun FocusContent(
    state: FocusUiState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onStartNext: (taskId: Long) -> Unit,
    onBackToToday: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // BoxWithConstraints tells us how much room there is (maxWidth, maxHeight),
    // so a phone turned sideways gets the ring next to the buttons instead of above them.
    BoxWithConstraints(modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        val ringSize = minOf(maxWidth, maxHeight, 300.dp)
        if (maxWidth > maxHeight) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(48.dp),
            ) {
                TimerRing(state, ringSize)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(32.dp),
                ) {
                    FocusTitle(state.title)
                    TimerControls(state, onPause, onResume, onStop, onStartNext, onBackToToday)
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(32.dp),
            ) {
                FocusTitle(state.title)
                TimerRing(state, ringSize)
                TimerControls(state, onPause, onResume, onStop, onStartNext, onBackToToday)
            }
        }
    }
}

@Composable
private fun FocusTitle(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.headlineMedium,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

// The ring empties as the time runs out; the time left sits in the middle.
@Composable
private fun TimerRing(state: FocusUiState, size: Dp) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = { state.fraction },
            modifier = Modifier.fillMaxSize(),
            strokeWidth = 12.dp,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
        Text(
            formatTime(state.remainingMs),
            // "tnum" makes every digit the same width, so the time does not wobble as it changes.
            style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
        )
    }
}

// Which buttons show depends on the timer state. TimerState is sealed, so this when must cover all four.
@Composable
private fun TimerControls(
    state: FocusUiState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onStartNext: (taskId: Long) -> Unit,
    onBackToToday: () -> Unit,
) {
    // Same minimum width for every button, so the row doesn't jump when Pause turns into Resume.
    val buttonModifier = Modifier.widthIn(min = 120.dp)
    when (val timer = state.timer) {
        is TimerState.Running -> Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Button(onClick = onPause, modifier = buttonModifier) { Text(stringResource(R.string.pause)) }
            OutlinedButton(onClick = onStop, modifier = buttonModifier) { Text(stringResource(R.string.stop)) }
        }
        is TimerState.Paused -> Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Button(onClick = onResume, modifier = buttonModifier) { Text(stringResource(R.string.resume)) }
            OutlinedButton(onClick = onStop, modifier = buttonModifier) { Text(stringResource(R.string.stop)) }
        }
        is TimerState.Finished -> FinishedControls(
            title = state.title,
            completed = timer.completed,
            nextTask = state.nextTask,
            onStartNext = onStartNext,
            onBackToToday = onBackToToday,
        )
        TimerState.Idle -> Unit // shows nothing: the timer starts as soon as Focus opens
    }
}

// The end of a session: what happened, and what to do now.
@Composable
private fun FinishedControls(
    title: String,
    completed: Boolean,
    nextTask: FocusTask?,
    onStartNext: (taskId: Long) -> Unit,
    onBackToToday: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            if (completed) stringResource(R.string.target_done, title) else stringResource(R.string.session_stopped),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )
        if (nextTask != null) {
            Button(onClick = { onStartNext(nextTask.id) }) {
                Text(
                    stringResource(R.string.start_next, nextTask.title),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else if (completed) { // not after an early stop: this target may still be open
            Text(stringResource(R.string.all_targets_done), style = MaterialTheme.typography.bodyLarge)
        }
        OutlinedButton(onClick = onBackToToday) { Text(stringResource(R.string.back_to_today)) }
    }
}

@Preview(showBackground = true)
@Composable
private fun FocusContentRunningPreview() {
    DeepFocusTheme {
        FocusContent(
            state = FocusUiState(
                title = "Kotlin",
                totalMs = 60 * 60_000L,
                remainingMs = 24 * 60_000L + 59_000L,
                timer = TimerState.Running(endAt = 0L),
            ),
            onPause = {}, onResume = {}, onStop = {}, onStartNext = {}, onBackToToday = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 800, heightDp = 380)
@Composable
private fun FocusContentPausedLandscapePreview() {
    DeepFocusTheme {
        FocusContent(
            state = FocusUiState(
                title = "Data structures",
                totalMs = 90 * 60_000L,
                remainingMs = 75 * 60_000L,
                timer = TimerState.Paused(remainingMs = 75 * 60_000L),
            ),
            onPause = {}, onResume = {}, onStop = {}, onStartNext = {}, onBackToToday = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun FocusContentFinishedPreview() {
    DeepFocusTheme {
        FocusContent(
            state = FocusUiState(
                title = "Kotlin",
                totalMs = 60 * 60_000L,
                remainingMs = 0L,
                timer = TimerState.Finished(completed = true),
                nextTask = FocusTask(id = 2, title = "DSA", minutes = 45, order = 1),
            ),
            onPause = {}, onResume = {}, onStop = {}, onStartNext = {}, onBackToToday = {},
        )
    }
}

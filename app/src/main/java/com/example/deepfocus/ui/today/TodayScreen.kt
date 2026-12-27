package com.example.deepfocus.ui.today

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.deepfocus.R
import com.example.deepfocus.data.model.FocusTask
import com.example.deepfocus.ui.components.TaskRow
import com.example.deepfocus.ui.theme.DeepFocusTheme
import kotlinx.coroutines.launch

// Connects the ViewModel to the UI. Everything visible is drawn by TodayContent.
@Composable
fun TodayScreen(
    onStart: (taskId: Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TodayViewModel = viewModel(),
) {
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    // A plain Flow has no current value, so it needs one to start with.
    val doneIds by viewModel.completedTodayTaskIds.collectAsStateWithLifecycle(initialValue = emptySet())

    TodayContent(
        tasks = tasks,
        doneIds = doneIds,
        onStart = onStart,
        onAdd = viewModel::addTask,
        onUpdate = viewModel::updateTask,
        onDelete = viewModel::deleteTask,
        onRestore = viewModel::restoreTask,
        modifier = modifier,
    )
}

// No ViewModel in here, only data and lambdas, so a @Preview can show it with fake tasks.
@Composable
private fun TodayContent(
    tasks: List<FocusTask>,
    doneIds: Set<Long>,
    onStart: (taskId: Long) -> Unit,
    onAdd: (title: String, minutes: Int) -> Unit,
    onUpdate: (FocusTask) -> Unit,
    onDelete: (FocusTask) -> Unit,
    onRestore: (FocusTask) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Which dialog is open. Saveable, so an open dialog survives rotation.
    // We keep the id, not the FocusTask: an id fits in the saved state, a FocusTask doesn't.
    var adding by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current

    fun deleteWithUndo(task: FocusTask) {
        onDelete(task)
        snackbarHostState.currentSnackbarData?.dismiss() // a new delete replaces the old snackbar
        scope.launch { // showSnackbar suspends until the snackbar goes away
            val result = snackbarHostState.showSnackbar(
                message = resources.getString(R.string.task_deleted, task.title),
                actionLabel = resources.getString(R.string.undo),
            )
            if (result == SnackbarResult.ActionPerformed) onRestore(task)
        }
    }

    Scaffold(
        modifier = modifier,
        // AppNavigation's Scaffold already keeps us clear of the status bar and the bottom bar.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = { adding = true }) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_target))
            }
        },
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            Text(
                stringResource(R.string.today_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(16.dp),
            )
            if (tasks.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text(
                        stringResource(R.string.today_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 88.dp), // room so the FAB never covers the last row
                ) {
                    items(tasks, key = { it.id }) { task ->
                        TaskRow(
                            task = task,
                            done = task.id in doneIds,
                            onClick = { editingId = task.id },
                            onStart = { onStart(task.id) },
                            modifier = Modifier.animateItem(), // rows slide in/out on delete and undo
                        )
                    }
                }
            }
        }
    }

    if (adding) {
        TaskDialog(
            task = null,
            onSave = { title, minutes ->
                onAdd(title, minutes)
                adding = false
            },
            onDismiss = { adding = false },
        )
    }

    // Look the task up by id each time, so the dialog always shows the current version.
    val editing = tasks.find { it.id == editingId }
    if (editing != null) {
        TaskDialog(
            task = editing,
            onSave = { title, minutes ->
                onUpdate(editing.copy(title = title, minutes = minutes))
                editingId = null
            },
            onDismiss = { editingId = null },
            onDelete = {
                editingId = null
                deleteWithUndo(editing)
            },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TodayContentPreview() {
    DeepFocusTheme {
        TodayContent(
            tasks = listOf(
                FocusTask(id = 1, title = "Kotlin", minutes = 60, order = 0),
                FocusTask(id = 2, title = "DSA", minutes = 45, order = 1),
                FocusTask(id = 3, title = "English", minutes = 30, order = 2),
            ),
            doneIds = setOf(1L),
            onStart = {}, onAdd = { _, _ -> }, onUpdate = {}, onDelete = {}, onRestore = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TodayContentEmptyPreview() {
    DeepFocusTheme {
        TodayContent(
            tasks = emptyList(),
            doneIds = emptySet(),
            onStart = {}, onAdd = { _, _ -> }, onUpdate = {}, onDelete = {}, onRestore = {},
        )
    }
}

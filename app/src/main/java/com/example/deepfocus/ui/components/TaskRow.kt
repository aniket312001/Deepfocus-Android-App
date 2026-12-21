package com.example.deepfocus.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.example.deepfocus.R
import com.example.deepfocus.data.model.FocusTask
import com.example.deepfocus.ui.theme.DeepFocusTheme

// One target in the Today list. Stateless: it only shows the task it gets and reports taps upwards.
@Composable
fun TaskRow(
    task: FocusTask,
    onClick: () -> Unit, // tap on the row: edit
    onStart: () -> Unit, // tap on Start: open Focus
    modifier: Modifier = Modifier,
) {
    ListItem(
        headlineContent = {
            Text(task.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        supportingContent = {
            Text(stringResource(R.string.task_minutes, task.minutes))
        },
        trailingContent = {
            FilledTonalButton(onClick = onStart) {
                Text(stringResource(R.string.start))
            }
        },
        // onClickLabel is what TalkBack says: "Double-tap to edit target".
        modifier = modifier.clickable(
            onClickLabel = stringResource(R.string.edit_target),
            onClick = onClick,
        ),
    )
}

@Preview(showBackground = true)
@Composable
private fun TaskRowPreview() {
    DeepFocusTheme {
        TaskRow(
            task = FocusTask(id = 1, title = "Kotlin", minutes = 60, order = 0),
            onClick = {},
            onStart = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TaskRowLongTitlePreview() {
    DeepFocusTheme {
        TaskRow(
            task = FocusTask(id = 2, title = "Data structures and algorithms practice", minutes = 600, order = 1),
            onClick = {},
            onStart = {},
        )
    }
}

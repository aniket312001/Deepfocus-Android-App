package com.example.deepfocus.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.deepfocus.R
import com.example.deepfocus.data.model.FocusTask
import com.example.deepfocus.ui.theme.DeepFocusTheme

// One dialog for both adding (task = null) and editing (task = the target to change).
// onDelete = null hides the Delete button, which is what adding wants.
@Composable
fun TaskDialog(
    task: FocusTask?,
    onSave: (title: String, minutes: Int) -> Unit,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    // rememberSaveable: what the user typed survives rotation.
    var title by rememberSaveable { mutableStateOf(task?.title ?: "") }
    var minutesText by rememberSaveable { mutableStateOf(task?.minutes?.toString() ?: "") }
    // Errors appear only after the first Save tap; from then on they update while typing.
    var triedToSave by rememberSaveable { mutableStateOf(false) }

    val error = if (triedToSave) validateTask(title, minutesText.toIntOrNull()) else null
    val minutesError = if (error == TaskInputError.MINUTES_INVALID) error else null
    val titleError = if (error == TaskInputError.MINUTES_INVALID) null else error

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (task == null) R.string.dialog_new_target else R.string.dialog_edit_target))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.label_title)) },
                    singleLine = true,
                    isError = titleError != null,
                    supportingText = { if (titleError != null) Text(stringResource(titleError.messageRes)) },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next, // the keyboard's Enter key jumps to the minutes field
                    ),
                )
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { minutesText = it },
                    label = { Text(stringResource(R.string.label_minutes)) },
                    singleLine = true,
                    isError = minutesError != null,
                    supportingText = { if (minutesError != null) Text(stringResource(minutesError.messageRes)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val minutes = minutesText.toIntOrNull()
                    if (minutes != null && validateTask(title, minutes) == null) {
                        onSave(title, minutes)
                    } else {
                        triedToSave = true // shows the error text; the dialog stays open
                    }
                },
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
            }
        },
    )
}

@Preview
@Composable
private fun TaskDialogEditPreview() {
    DeepFocusTheme {
        TaskDialog(
            task = FocusTask(id = 1, title = "Kotlin", minutes = 60, order = 0),
            onSave = { _, _ -> },
            onDismiss = {},
            onDelete = {},
        )
    }
}

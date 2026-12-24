package fr.luteal.core.designsystem.component

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import fr.luteal.app.R

/** The only confirmation for an action that loses data: the confirming action is always red. */
@Composable
fun ConfirmDialog(
    title: String,
    body: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmText: String = stringResource(R.string.meds_delete),
    dismissText: String = stringResource(R.string.action_cancel)
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) { Text(confirmText) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(dismissText) }
        }
    )
}

/** Asked when leaving a form whose changes are not stored. */
@Composable
fun DiscardDialog(onDiscard: () -> Unit, onKeep: () -> Unit) {
    ConfirmDialog(
        title = stringResource(R.string.entry_discard_title),
        body = stringResource(R.string.entry_discard_body),
        confirmText = stringResource(R.string.entry_discard_confirm),
        dismissText = stringResource(R.string.entry_discard_keep),
        onConfirm = onDiscard,
        onDismiss = onKeep
    )
}

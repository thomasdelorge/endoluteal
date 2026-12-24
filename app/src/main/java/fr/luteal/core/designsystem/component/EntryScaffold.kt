package fr.luteal.core.designsystem.component

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import fr.luteal.app.R
import fr.luteal.core.designsystem.theme.LutealSpacing
import kotlinx.coroutines.launch

/** Destructive action of a form, always confirmed before [onConfirm] runs. */
class EntryDeletion(
    val title: String,
    val body: String,
    /** `null` for a plain « Supprimer ». */
    val actionText: String? = null,
    val onConfirm: suspend () -> Unit
)

/**
 * The only frame for a form, in the journal and in the settings catalogues.
 *
 * @param fields every value the user can change. Leaving with a value that differs from the
 * opening ones asks for confirmation.
 * @param loaded `false` until the stored values are in the form; saving stays disabled meanwhile.
 * @param savedKey changes when the form has been stored without closing: current values become the
 * new reference.
 * @param missing what still prevents saving, shown above the button; `null` when nothing does.
 */
@Composable
fun EntryScaffold(
    title: String,
    onBack: () -> Unit,
    onConfirm: suspend () -> Unit,
    fields: List<Any?>,
    modifier: Modifier = Modifier,
    loaded: Boolean = true,
    savedKey: String? = null,
    missing: String? = null,
    deletion: EntryDeletion? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val current = fields.toString()
    var reference by rememberSaveable(savedKey) { mutableStateOf(current.takeIf { loaded }) }
    LaunchedEffect(loaded, savedKey) {
        if (loaded && reference == null) reference = current
    }
    var askDiscard by rememberSaveable { mutableStateOf(false) }
    var askDelete by rememberSaveable { mutableStateOf(false) }
    // A second tap while the first one is still writing would record the entry twice.
    var working by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun run(action: suspend () -> Unit) {
        if (working) return
        working = true
        scope.launch {
            try {
                action()
            } finally {
                working = false
            }
        }
    }
    val leave = {
        if (reference != null && reference != current) askDiscard = true else onBack()
    }
    BackHandler(onBack = leave)

    FullScreenEntry {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(LutealSpacing.md),
            verticalArrangement = Arrangement.spacedBy(LutealSpacing.sm)
        ) {
            ScreenTopBar(title = title, onBack = leave)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(LutealSpacing.sm),
                content = content
            )
            if (missing != null && loaded) {
                Text(
                    text = missing,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(LutealSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (deletion != null) {
                    IconButton(onClick = { askDelete = true }, enabled = !working) {
                        Icon(
                            imageVector = if (deletion.actionText == null) Icons.Rounded.Delete else Icons.Rounded.Archive,
                            contentDescription = deletion.actionText ?: stringResource(R.string.meds_delete),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
                LutealPrimaryButton(
                    text = stringResource(R.string.meds_save),
                    onClick = { run(onConfirm) },
                    enabled = loaded && missing == null && !working,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (askDelete && deletion != null) {
        ConfirmDialog(
            title = deletion.title,
            body = deletion.body,
            confirmText = deletion.actionText ?: stringResource(R.string.meds_delete),
            onConfirm = {
                askDelete = false
                run(deletion.onConfirm)
            },
            onDismiss = { askDelete = false }
        )
    }
    if (askDiscard) {
        DiscardDialog(
            onDiscard = {
                askDiscard = false
                onBack()
            },
            onKeep = { askDiscard = false }
        )
    }
}

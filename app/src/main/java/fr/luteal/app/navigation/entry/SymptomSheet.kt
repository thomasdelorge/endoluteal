package fr.luteal.app.navigation.entry

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import fr.luteal.app.R
import fr.luteal.core.designsystem.component.DateTimeField
import fr.luteal.core.designsystem.component.EntryDeletion
import fr.luteal.core.designsystem.component.EntryScaffold
import fr.luteal.core.designsystem.component.LutealTextField
import fr.luteal.core.designsystem.component.bodymap.BodyMap
import fr.luteal.core.model.PainMark
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

@Composable
fun SymptomSheet(
    initialDate: LocalDate,
    existingEventId: String?,
    viewModel: SymptomEntryViewModel,
    onDismiss: () -> Unit
) {
    val zone = remember { ZoneId.systemDefault() }
    var loaded by rememberSaveable { mutableStateOf(existingEventId == null) }
    var at by rememberSaveable { mutableStateOf(entryStart(initialDate, zone)) }
    var notes by rememberSaveable { mutableStateOf("") }
    var marks by rememberSaveable { mutableStateOf<List<PainMark>>(emptyList()) }

    LaunchedEffect(existingEventId) {
        if (loaded || existingEventId == null) return@LaunchedEffect
        val event = viewModel.get(existingEventId) ?: return@LaunchedEffect
        at = LocalDateTime.ofInstant(event.startAt, zone)
        notes = event.notes
        marks = event.marks
        loaded = true
    }

    EntryScaffold(
        title = stringResource(R.string.symptom_title),
        onBack = onDismiss,
        fields = listOf(at, notes, marks),
        loaded = loaded,
        missing = if (marks.isEmpty()) stringResource(R.string.symptom_missing_marks) else null,
        deletion = existingEventId?.let { id ->
            EntryDeletion(
                title = stringResource(R.string.symptom_delete_title),
                body = stringResource(R.string.symptom_delete_body),
                onConfirm = {
                    viewModel.delete(id)
                    onDismiss()
                }
            )
        },
        onConfirm = {
            viewModel.save(
                eventId = existingEventId,
                at = at.atZone(zone).toInstant(),
                zoneId = zone,
                notes = notes,
                marks = marks
            )
            onDismiss()
        }
    ) {
        DateTimeField(value = at, onValueChange = { at = it })
        BodyMap(marks = marks, onMarksChange = { marks = it })
        LutealTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text(stringResource(R.string.symptom_notes)) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Opening date of a new entry: the chosen day, at the current time. */
internal fun entryStart(date: LocalDate, zone: ZoneId): LocalDateTime =
    date.atTime(LocalDateTime.now(zone).toLocalTime())

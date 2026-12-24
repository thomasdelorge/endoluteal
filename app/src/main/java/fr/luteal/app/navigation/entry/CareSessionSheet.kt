package fr.luteal.app.navigation.entry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.luteal.app.R
import fr.luteal.core.designsystem.component.DateTimeField
import fr.luteal.core.designsystem.component.EntryDeletion
import fr.luteal.core.designsystem.component.EntryScaffold
import fr.luteal.core.designsystem.component.LutealTextField
import fr.luteal.core.designsystem.component.LutealToggleRow
import fr.luteal.core.designsystem.component.PainScale
import fr.luteal.core.designsystem.theme.LutealSpacing
import fr.luteal.core.model.EventPayload
import fr.luteal.core.model.PainMark
import fr.luteal.core.model.care.CareType
import fr.luteal.core.model.care.CareTypeSeed
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** New sessions are TENS ones; older sessions of another type keep that type. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CareSessionSheet(
    initialDate: LocalDate,
    existingEventId: String?,
    viewModel: CareSessionEntryViewModel,
    onDismiss: () -> Unit
) {
    val careTypes by viewModel.careTypes.collectAsStateWithLifecycle()
    val zone = remember { ZoneId.systemDefault() }
    var loaded by rememberSaveable { mutableStateOf(existingEventId == null) }
    var at by rememberSaveable { mutableStateOf(entryStart(initialDate, zone)) }
    var typeId by rememberSaveable { mutableStateOf(CareTypeSeed.TENS_ID) }
    var typeName by rememberSaveable { mutableStateOf("") }
    var programName by rememberSaveable { mutableStateOf("") }
    var durationMinutes by rememberSaveable { mutableStateOf("") }
    var painBefore by rememberSaveable { mutableStateOf<Int?>(null) }
    var afterIntensity by rememberSaveable { mutableStateOf<Int?>(null) }
    var afterMarks by rememberSaveable { mutableStateOf<List<PainMark>>(emptyList()) }
    var notes by rememberSaveable { mutableStateOf("") }
    var scheduleReminder by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(Unit) { viewModel.ensureTens() }

    LaunchedEffect(existingEventId) {
        if (loaded || existingEventId == null) return@LaunchedEffect
        val event = viewModel.get(existingEventId) ?: return@LaunchedEffect
        val payload = event.payload as? EventPayload.CareSession ?: return@LaunchedEffect
        val after = viewModel.painCheckFor(existingEventId)?.marks.orEmpty()
        at = LocalDateTime.ofInstant(event.startAt, zone)
        notes = event.notes
        typeId = payload.careTypeId
        typeName = payload.careTypeName
        programName = payload.programName
        durationMinutes = payload.durationMinutes.takeIf { it > 0 }?.toString().orEmpty()
        painBefore = payload.painBefore
        afterMarks = after.placed()
        afterIntensity = after.maxOfOrNull { it.intensity }
        loaded = true
    }

    // A session keeps its own type even when that type is no longer in the catalogue.
    val type = careTypes.find { it.id == typeId } ?: CareType(typeId, typeName, emptyList(), false)
    val isTens = typeId == CareTypeSeed.TENS_ID
    val duration = durationMinutes.toIntOrNull() ?: 0

    EntryScaffold(
        title = if (isTens) stringResource(R.string.care_tens_title) else type.name.ifBlank { stringResource(R.string.care_title) },
        onBack = onDismiss,
        fields = listOf(
            at, programName, durationMinutes, painBefore, afterIntensity, afterMarks, notes, scheduleReminder
        ),
        loaded = loaded,
        missing = when {
            isTens && programName.isBlank() -> stringResource(R.string.care_missing_program)
            duration <= 0 -> stringResource(R.string.care_missing_duration)
            else -> null
        },
        deletion = existingEventId?.let { id ->
            EntryDeletion(
                title = stringResource(R.string.care_delete_title),
                body = stringResource(R.string.care_delete_body),
                onConfirm = {
                    viewModel.delete(id)
                    onDismiss()
                }
            )
        },
        onConfirm = {
            val saved = viewModel.save(
                eventId = existingEventId,
                careType = if (isTens) type.copy(name = type.name.ifBlank { CareTypeSeed.tens().name }) else type,
                programName = programName.trim(),
                startAt = at.atZone(zone).toInstant(),
                durationMinutes = duration,
                painBefore = painBefore,
                zoneId = zone,
                notes = notes
            )
            val after = marksWith(afterIntensity, afterMarks)
            if (existingEventId == null) {
                if (scheduleReminder) viewModel.schedulePainFollowup(saved.eventId, saved.endAt)
            } else if (after.isNotEmpty()) {
                viewModel.savePainCheck(existingEventId, after)
            }
            onDismiss()
        }
    ) {
        if (type.programs.isNotEmpty()) {
            Text(stringResource(R.string.care_program), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(LutealSpacing.xs)) {
                type.programs.forEach { program ->
                    FilterChip(
                        selected = program.name == programName,
                        onClick = {
                            programName = program.name
                            if (program.defaultDurationMinutes > 0) {
                                durationMinutes = program.defaultDurationMinutes.toString()
                            }
                        },
                        label = { Text(program.name) }
                    )
                }
            }
        }
        if (isTens) {
            LutealTextField(
                value = programName,
                onValueChange = { programName = it },
                label = { Text(stringResource(R.string.care_program_name)) },
                supportingText = { Text(stringResource(R.string.care_program_remembered)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        DateTimeField(value = at, onValueChange = { at = it })
        LutealTextField(
            value = durationMinutes,
            onValueChange = { durationMinutes = it.filter { ch -> ch.isDigit() } },
            label = { Text(stringResource(R.string.care_duration)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (isTens) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(LutealSpacing.xs)) {
                listOf(
                    30 to R.string.care_tens_duration_30,
                    60 to R.string.care_tens_duration_60,
                    90 to R.string.care_tens_duration_90,
                    120 to R.string.care_tens_duration_120
                ).forEach { (minutes, label) ->
                    FilterChip(
                        selected = duration == minutes,
                        onClick = { durationMinutes = minutes.toString() },
                        label = { Text(stringResource(label)) }
                    )
                }
            }
        }
        Text(stringResource(R.string.care_pain_before), style = MaterialTheme.typography.titleMedium)
        PainScale(value = painBefore, onValueChange = { painBefore = it })
        if (existingEventId == null) {
            LutealToggleRow(
                title = stringResource(R.string.care_reminder),
                description = stringResource(R.string.care_reminder_body),
                checked = scheduleReminder,
                onCheckedChange = { scheduleReminder = it }
            )
        } else {
            PainEntry(
                title = stringResource(R.string.care_pain_after),
                intensity = afterIntensity,
                onIntensityChange = { afterIntensity = it },
                placed = afterMarks,
                onPlacedChange = { afterMarks = it }
            )
        }
        LutealTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text(stringResource(R.string.symptom_notes)) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

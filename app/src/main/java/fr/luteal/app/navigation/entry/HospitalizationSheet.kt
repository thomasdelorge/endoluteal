package fr.luteal.app.navigation.entry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import fr.luteal.core.common.LocalizedDateFormatter
import fr.luteal.core.designsystem.component.DateField
import fr.luteal.core.designsystem.component.DateTimeField
import fr.luteal.core.designsystem.component.EntryDeletion
import fr.luteal.core.designsystem.component.EntryScaffold
import fr.luteal.core.designsystem.component.LutealCard
import fr.luteal.core.designsystem.component.LutealSecondaryButton
import fr.luteal.core.designsystem.component.LutealTextField
import fr.luteal.core.designsystem.component.LutealToggleRow
import fr.luteal.core.designsystem.component.PainScale
import fr.luteal.core.designsystem.component.TimeField
import fr.luteal.core.designsystem.theme.LutealSpacing
import fr.luteal.core.model.EventPayload
import java.io.Serializable
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

@Composable
fun HospitalizationSheet(
    initialDate: LocalDate,
    existingEventId: String?,
    viewModel: HospitalizationEntryViewModel,
    onDismiss: () -> Unit
) {
    val zone = remember { ZoneId.systemDefault() }
    var loaded by rememberSaveable { mutableStateOf(existingEventId == null) }
    var admissionAt by rememberSaveable { mutableStateOf(entryStart(initialDate, zone)) }
    var hasDischarge by rememberSaveable { mutableStateOf(false) }
    var dischargeAt by rememberSaveable { mutableStateOf(admissionAt.plusDays(1)) }
    var place by rememberSaveable { mutableStateOf("") }
    var reason by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var exams by rememberSaveable { mutableStateOf<List<EventPayload.HospitalExam>>(emptyList()) }
    var meds by rememberSaveable {
        mutableStateOf<List<EventPayload.HospitalAdministeredMedication>>(emptyList())
    }
    var editingExam by rememberSaveable { mutableStateOf<IndexedDraft<EventPayload.HospitalExam>?>(null) }
    var editingMed by rememberSaveable {
        mutableStateOf<IndexedDraft<EventPayload.HospitalAdministeredMedication>?>(null)
    }

    LaunchedEffect(existingEventId) {
        if (loaded || existingEventId == null) return@LaunchedEffect
        val event = viewModel.get(existingEventId) ?: return@LaunchedEffect
        admissionAt = LocalDateTime.ofInstant(event.startAt, zone)
        hasDischarge = event.endAt != null
        dischargeAt = event.endAt?.let { LocalDateTime.ofInstant(it, zone) } ?: admissionAt.plusDays(1)
        notes = event.notes
        (event.payload as? EventPayload.Hospitalization)?.let { payload ->
            place = payload.place
            reason = payload.reason
            exams = payload.exams
            meds = payload.administeredMedications
        }
        loaded = true
    }

    EntryScaffold(
        title = stringResource(R.string.hospital_title),
        onBack = onDismiss,
        fields = listOf(admissionAt, hasDischarge, dischargeAt, place, reason, notes, exams, meds),
        loaded = loaded,
        missing = if (hasDischarge && dischargeAt.isBefore(admissionAt)) {
            stringResource(R.string.hospital_discharge_before_admission)
        } else {
            null
        },
        deletion = existingEventId?.let { id ->
            EntryDeletion(
                title = stringResource(R.string.hospital_delete_title),
                body = stringResource(R.string.hospital_delete_body),
                onConfirm = {
                    viewModel.delete(id)
                    onDismiss()
                }
            )
        },
        onConfirm = {
            viewModel.save(
                eventId = existingEventId,
                startAt = admissionAt.atZone(zone).toInstant(),
                endAt = if (hasDischarge) dischargeAt.atZone(zone).toInstant() else null,
                zoneId = zone,
                notes = notes,
                payload = EventPayload.Hospitalization(
                    place = place,
                    reason = reason,
                    exams = exams,
                    administeredMedications = meds
                )
            )
            onDismiss()
        }
    ) {
        Text(stringResource(R.string.hospital_admission), style = MaterialTheme.typography.titleMedium)
        DateTimeField(
            value = admissionAt,
            onValueChange = {
                // The stay keeps its length when the admission moves.
                dischargeAt = dischargeAt.plus(ChronoUnit.MINUTES.between(admissionAt, it), ChronoUnit.MINUTES)
                admissionAt = it
            }
        )
        LutealToggleRow(
            title = stringResource(R.string.hospital_has_discharge),
            description = stringResource(R.string.hospital_has_discharge_body),
            checked = hasDischarge,
            onCheckedChange = { hasDischarge = it }
        )
        if (hasDischarge) {
            Text(stringResource(R.string.hospital_discharge), style = MaterialTheme.typography.titleMedium)
            DateTimeField(value = dischargeAt, onValueChange = { dischargeAt = it })
        }
        LutealTextField(
            value = place,
            onValueChange = { place = it },
            label = { Text(stringResource(R.string.hospital_place)) },
            modifier = Modifier.fillMaxWidth()
        )
        LutealTextField(
            value = reason,
            onValueChange = { reason = it },
            label = { Text(stringResource(R.string.hospital_reason)) },
            modifier = Modifier.fillMaxWidth()
        )
        Text(stringResource(R.string.hospital_exams), style = MaterialTheme.typography.titleMedium)
        exams.forEachIndexed { index, exam ->
            LutealCard(onClick = { editingExam = IndexedDraft(index, exam) }) {
                Text(exam.name.ifBlank { stringResource(R.string.hospital_exam_name) })
                if (exam.date.isNotBlank()) {
                    Text(displayDate(exam.date), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        LutealSecondaryButton(
            text = stringResource(R.string.hospital_add_exam),
            onClick = { editingExam = IndexedDraft(null, EventPayload.HospitalExam()) },
            modifier = Modifier.fillMaxWidth()
        )
        Text(stringResource(R.string.hospital_medications), style = MaterialTheme.typography.titleMedium)
        meds.forEachIndexed { index, med ->
            LutealCard(onClick = { editingMed = IndexedDraft(index, med) }) {
                Text(med.freeText.ifBlank { stringResource(R.string.hospital_med_name) })
                if (med.administeredAt.isNotBlank()) {
                    Text(med.administeredAt, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        LutealSecondaryButton(
            text = stringResource(R.string.hospital_add_med),
            onClick = { editingMed = IndexedDraft(null, EventPayload.HospitalAdministeredMedication()) },
            modifier = Modifier.fillMaxWidth()
        )
        LutealTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text(stringResource(R.string.symptom_notes)) },
            modifier = Modifier.fillMaxWidth()
        )
    }

    editingExam?.let { draft ->
        RowDialog(
            title = stringResource(R.string.hospital_exam),
            canSave = draft.value.name.isNotBlank(),
            onSave = {
                exams = exams.with(draft)
                editingExam = null
            },
            // Nothing is written until the form itself is saved, so removing a row needs no confirmation.
            onRemove = draft.index?.let { index ->
                {
                    exams = exams.filterIndexed { i, _ -> i != index }
                    editingExam = null
                }
            },
            onDismiss = { editingExam = null }
        ) {
            val exam = draft.value
            fun edit(value: EventPayload.HospitalExam) {
                editingExam = draft.copy(value = value)
            }
            LutealTextField(
                value = exam.name,
                onValueChange = { edit(exam.copy(name = it)) },
                label = { Text(stringResource(R.string.hospital_exam_name)) },
                modifier = Modifier.fillMaxWidth()
            )
            DateField(
                value = runCatching { LocalDate.parse(exam.date) }.getOrNull(),
                onValueChange = { edit(exam.copy(date = it.toString())) },
                // Dates typed freely in older versions stay readable until one is picked.
                label = stringResource(R.string.datetime_field_date) +
                    exam.date.takeIf { raw -> raw.isNotBlank() && displayDate(raw) == raw }?.let { " $it" }.orEmpty()
            )
            LutealTextField(
                value = exam.result,
                onValueChange = { edit(exam.copy(result = it)) },
                label = { Text(stringResource(R.string.hospital_exam_result)) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
    editingMed?.let { draft ->
        RowDialog(
            title = stringResource(R.string.hospital_med),
            canSave = draft.value.freeText.isNotBlank() || draft.value.medicationId != null,
            onSave = {
                meds = meds.with(draft)
                editingMed = null
            },
            onRemove = draft.index?.let { index ->
                {
                    meds = meds.filterIndexed { i, _ -> i != index }
                    editingMed = null
                }
            },
            onDismiss = { editingMed = null }
        ) {
            val med = draft.value
            fun edit(value: EventPayload.HospitalAdministeredMedication) {
                editingMed = draft.copy(value = value)
            }
            LutealTextField(
                value = med.freeText,
                onValueChange = { edit(med.copy(freeText = it)) },
                label = { Text(stringResource(R.string.hospital_med_name)) },
                modifier = Modifier.fillMaxWidth()
            )
            val time = runCatching { LocalTime.parse(med.administeredAt) }.getOrNull()
            TimeField(
                value = time,
                onValueChange = { edit(med.copy(administeredAt = LocalizedDateFormatter.formatTime(it))) },
                label = stringResource(R.string.hospital_med_time) +
                    med.administeredAt.takeIf { it.isNotBlank() && time == null }?.let { " $it" }.orEmpty()
            )
            Text(stringResource(R.string.hospital_med_pain_after), style = MaterialTheme.typography.titleSmall)
            PainScale(value = med.painAfter, onValueChange = { edit(med.copy(painAfter = it)) })
        }
    }
}

/** A row being edited; [index] is `null` until it is added to the list. */
private data class IndexedDraft<T : Serializable>(val index: Int?, val value: T) : Serializable

private fun <T : Serializable> List<T>.with(draft: IndexedDraft<T>): List<T> =
    if (draft.index == null) this + draft.value
    else mapIndexed { i, row -> if (i == draft.index) draft.value else row }

private fun displayDate(raw: String): String =
    runCatching { LocalizedDateFormatter.formatNumericDate(LocalDate.parse(raw)) }.getOrDefault(raw)

@Composable
private fun RowDialog(
    title: String,
    canSave: Boolean,
    onSave: () -> Unit,
    onRemove: (() -> Unit)?,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(LutealSpacing.sm)
            ) {
                content()
                if (onRemove != null) {
                    TextButton(
                        onClick = onRemove,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) { Text(stringResource(R.string.hospital_remove_row)) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSave, enabled = canSave) { Text(stringResource(R.string.hospital_row_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

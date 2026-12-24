package fr.luteal.app.navigation.entry

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.luteal.app.R
import fr.luteal.core.designsystem.component.ConfirmDialog
import fr.luteal.core.designsystem.component.DateTimeField
import fr.luteal.core.designsystem.component.EntryDeletion
import fr.luteal.core.designsystem.component.EntryScaffold
import fr.luteal.core.designsystem.component.LutealNotice
import fr.luteal.core.designsystem.component.LutealTextField
import fr.luteal.core.designsystem.component.LutealToggleRow
import fr.luteal.core.designsystem.component.SettingsSearchableDropdownField
import fr.luteal.core.model.PainMark
import fr.luteal.core.model.meds.AlertSeverity
import fr.luteal.core.model.meds.SafetyAlert
import fr.luteal.core.model.meds.SafetyAlertType
import fr.luteal.core.model.meds.SafetyReport
import fr.luteal.core.model.meds.formatUnits
import fr.luteal.core.model.meds.parseDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.launch

@Composable
fun MedicationIntakeSheet(
    initialDate: LocalDate,
    initialMedicationId: String?,
    existingEventId: String? = null,
    viewModel: MedicationIntakeViewModel,
    onOpenCatalog: () -> Unit,
    onDismiss: () -> Unit
) {
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val zone = remember { ZoneId.systemDefault() }
    var loaded by rememberSaveable { mutableStateOf(existingEventId == null) }
    var medicationId by rememberSaveable { mutableStateOf(initialMedicationId) }
    var units by rememberSaveable { mutableStateOf("1") }
    var at by rememberSaveable { mutableStateOf(entryStart(initialDate, zone)) }
    var intensity by rememberSaveable { mutableStateOf<Int?>(null) }
    var marks by rememberSaveable { mutableStateOf<List<PainMark>>(emptyList()) }
    var afterIntensity by rememberSaveable { mutableStateOf<Int?>(null) }
    var afterMarks by rememberSaveable { mutableStateOf<List<PainMark>>(emptyList()) }
    var scheduleNextReminder by rememberSaveable { mutableStateOf(true) }
    var report by remember { mutableStateOf<SafetyReport?>(null) }
    var askDanger by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(existingEventId) {
        if (loaded || existingEventId == null) return@LaunchedEffect
        val event = viewModel.getEvent(existingEventId) ?: return@LaunchedEffect
        val intake = viewModel.intakeForEvent(existingEventId) ?: return@LaunchedEffect
        val after = viewModel.painCheckFor(existingEventId)?.marks.orEmpty()
        val reminder = viewModel.isNextReminderScheduled(existingEventId)
        at = LocalDateTime.ofInstant(event.startAt, zone)
        medicationId = intake.medicationId
        units = formatUnits(intake.units)
        marks = event.marks.placed()
        intensity = event.marks.maxOfOrNull { it.intensity }
        afterMarks = after.placed()
        afterIntensity = after.maxOfOrNull { it.intensity }
        scheduleNextReminder = reminder
        loaded = true
    }

    val unitCount = parseDecimal(units)?.takeIf { it > 0.0 }
    val startAt = at.atZone(zone).toInstant()
    LaunchedEffect(medicationId, unitCount, startAt, catalog) {
        val id = medicationId
        report = if (id == null || unitCount == null) {
            null
        } else {
            viewModel.evaluate(id, unitCount, startAt, existingEventId)
        }
    }

    suspend fun persist(dangerAcknowledged: Boolean) {
        viewModel.saveIntake(
            medicationId = medicationId ?: return,
            units = unitCount ?: return,
            at = startAt,
            marks = marksWith(intensity, marks),
            dangerAcknowledged = dangerAcknowledged,
            eventId = existingEventId,
            scheduleNextReminder = scheduleNextReminder
        )
        val after = marksWith(afterIntensity, afterMarks)
        if (existingEventId != null && after.isNotEmpty()) {
            viewModel.savePainCheck(existingEventId, after)
        }
        onDismiss()
    }

    val medications = catalog.medications.filter { !it.archived || it.id == medicationId }
    val medication = medications.find { it.id == medicationId }

    EntryScaffold(
        title = stringResource(R.string.intake_title),
        onBack = onDismiss,
        fields = listOf(
            medicationId, units, at, intensity, marks, afterIntensity, afterMarks, scheduleNextReminder
        ),
        loaded = loaded,
        missing = when {
            medicationId == null -> stringResource(R.string.intake_missing_medication)
            unitCount == null -> stringResource(R.string.intake_missing_units)
            else -> null
        },
        deletion = existingEventId?.let { id ->
            EntryDeletion(
                title = stringResource(R.string.intake_delete_title),
                body = stringResource(R.string.intake_delete_body),
                onConfirm = {
                    viewModel.deleteIntake(id)
                    onDismiss()
                }
            )
        },
        onConfirm = {
            // Evaluated again: the displayed report may still be the one of the previous values.
            val current = viewModel.evaluate(medicationId.orEmpty(), unitCount ?: 0.0, startAt, existingEventId)
            if (current.alerts.any { it.severity == AlertSeverity.DANGER }) {
                askDanger = true
            } else {
                persist(dangerAcknowledged = false)
            }
        }
    ) {
        if (medications.isEmpty()) {
            LutealNotice(
                text = stringResource(R.string.intake_no_medication),
                actionText = stringResource(R.string.intake_open_catalog),
                onAction = onOpenCatalog
            )
        } else {
            SettingsSearchableDropdownField(
                label = stringResource(R.string.intake_medication),
                selectedId = medicationId.orEmpty(),
                options = medications.map { it.id to it.name },
                onSelect = { medicationId = it },
                searchPlaceholder = stringResource(R.string.intake_search)
            )
        }
        LutealTextField(
            value = units,
            onValueChange = { units = it },
            label = { Text(stringResource(R.string.intake_units)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        DateTimeField(value = at, onValueChange = { at = it })
        report?.alerts.orEmpty().forEach { alert ->
            LutealNotice(text = alertText(alert), isError = true)
        }
        val repeatHours = medication?.repeatEveryHours
        if (repeatHours != null && repeatHours > 0) {
            LutealToggleRow(
                title = stringResource(R.string.intake_schedule_next_reminder),
                description = stringResource(R.string.intake_schedule_next_reminder_body, repeatHours),
                checked = scheduleNextReminder,
                onCheckedChange = { scheduleNextReminder = it }
            )
        }
        PainEntry(
            title = stringResource(R.string.intake_pain_before),
            intensity = intensity,
            onIntensityChange = { intensity = it },
            placed = marks,
            onPlacedChange = { marks = it }
        )
        if (existingEventId != null) {
            PainEntry(
                title = stringResource(R.string.intake_pain_after),
                intensity = afterIntensity,
                onIntensityChange = { afterIntensity = it },
                placed = afterMarks,
                onPlacedChange = { afterMarks = it }
            )
        }
    }

    if (askDanger) {
        ConfirmDialog(
            title = stringResource(R.string.intake_danger_title),
            body = stringResource(R.string.intake_danger_body),
            confirmText = stringResource(R.string.intake_confirm),
            onConfirm = {
                askDanger = false
                scope.launch { persist(dangerAcknowledged = true) }
            },
            onDismiss = { askDanger = false }
        )
    }
}

@Composable
private fun alertText(alert: SafetyAlert): String = when (alert.type) {
    SafetyAlertType.DAILY_MAX_EXCEEDED -> stringResource(
        R.string.meds_alert_daily,
        alert.actualMg ?: 0.0,
        alert.limitMg ?: 0.0
    )
    SafetyAlertType.PER_INTAKE_MAX_EXCEEDED -> stringResource(
        R.string.meds_alert_intake,
        alert.actualMg ?: 0.0,
        alert.limitMg ?: 0.0
    )
    SafetyAlertType.CONTRAINDICATED_SUBSTANCE -> stringResource(R.string.meds_alert_contraindication)
}

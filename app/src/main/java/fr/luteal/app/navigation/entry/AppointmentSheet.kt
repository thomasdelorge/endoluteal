package fr.luteal.app.navigation.entry

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.luteal.app.R
import fr.luteal.core.designsystem.component.DateTimeField
import fr.luteal.core.designsystem.component.EntryDeletion
import fr.luteal.core.designsystem.component.EntryScaffold
import fr.luteal.core.designsystem.component.LutealTextField
import fr.luteal.core.designsystem.component.SettingsDropdownField
import fr.luteal.core.designsystem.theme.LutealSpacing
import fr.luteal.core.model.professional.ReimbursementStatus
import fr.luteal.core.model.professional.formatCents
import fr.luteal.core.model.professional.parseEurosToCents
import fr.luteal.core.model.professional.remainingChargeCents
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

@Composable
fun AppointmentSheet(
    initialDate: LocalDate,
    existingEventId: String?,
    viewModel: AppointmentEntryViewModel,
    onDismiss: () -> Unit
) {
    val professionals by viewModel.professionals.collectAsStateWithLifecycle()
    val attachments by viewModel.attachments.collectAsStateWithLifecycle()
    val attachmentJob by viewModel.attachmentJob.collectAsStateWithLifecycle()
    val aiEnabled by viewModel.openRouterAiEnabled.collectAsStateWithLifecycle()
    val canUseOpenRouter = viewModel.hasOpenRouterKey && aiEnabled
    val zone = remember { ZoneId.systemDefault() }
    var loaded by rememberSaveable { mutableStateOf(existingEventId == null) }
    var startAt by rememberSaveable {
        mutableStateOf(
            if (initialDate == LocalDate.now(zone)) entryStart(initialDate, zone) else initialDate.atTime(9, 0)
        )
    }
    var endAt by rememberSaveable { mutableStateOf(startAt.plusHours(1)) }
    var selectedProfessionalId by rememberSaveable { mutableStateOf<String?>(null) }
    var importedTitle by rememberSaveable { mutableStateOf("") }
    var location by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var report by rememberSaveable { mutableStateOf("") }
    var feeText by rememberSaveable { mutableStateOf("") }
    var reimbursementStatus by rememberSaveable { mutableStateOf(ReimbursementStatus.UNSPECIFIED) }
    var cpamText by rememberSaveable { mutableStateOf("") }
    var mutuelleText by rememberSaveable { mutableStateOf("") }
    var mapsUnavailable by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    var persistedEventId by rememberSaveable { mutableStateOf(existingEventId) }

    LaunchedEffect(persistedEventId) {
        viewModel.watchAttachments(persistedEventId)
    }

    LaunchedEffect(existingEventId) {
        if (loaded || existingEventId == null) return@LaunchedEffect
        val event = viewModel.getEvent(existingEventId) ?: return@LaunchedEffect
        val appointment = viewModel.getAppointment(existingEventId)
        startAt = LocalDateTime.ofInstant(event.startAt, zone)
        endAt = event.endAt?.let { LocalDateTime.ofInstant(it, zone) } ?: startAt.plusHours(1)
        importedTitle = event.notes
        if (appointment != null) {
            selectedProfessionalId = appointment.professionalId.takeIf { it.isNotBlank() }
            location = appointment.location
            description = appointment.description
            report = appointment.report
            feeText = appointment.feeCents?.let(::formatCents).orEmpty()
            reimbursementStatus = appointment.reimbursementStatus
            cpamText = appointment.cpamCents?.let(::formatCents).orEmpty()
            mutuelleText = appointment.mutuelleCents?.let(::formatCents).orEmpty()
        }
        loaded = true
    }

    suspend fun save(): String? {
        val id = viewModel.save(
            eventId = persistedEventId,
            professionalId = selectedProfessionalId ?: return null,
            startAt = startAt.atZone(zone).toInstant(),
            endAt = endAt.atZone(zone).toInstant(),
            zoneId = zone,
            title = importedTitle,
            location = location,
            description = description,
            report = report,
            feeCents = parseEurosToCents(feeText),
            reimbursementStatus = reimbursementStatus,
            cpamCents = parseEurosToCents(cpamText),
            mutuelleCents = parseEurosToCents(mutuelleText)
        )
        persistedEventId = id
        return id
    }

    val amounts = listOf(feeText, cpamText, mutuelleText)
    EntryScaffold(
        title = stringResource(R.string.appointment_title),
        onBack = onDismiss,
        fields = listOf(
            startAt, endAt, selectedProfessionalId, importedTitle, location, description, report, reimbursementStatus
        ) + amounts,
        loaded = loaded,
        savedKey = persistedEventId,
        missing = when {
            selectedProfessionalId == null -> stringResource(R.string.appointment_missing_professional)
            endAt.isBefore(startAt) -> stringResource(R.string.appointment_end_before_start)
            amounts.any { it.isNotBlank() && parseEurosToCents(it) == null } ->
                stringResource(R.string.appointment_invalid_amount)
            else -> null
        },
        deletion = persistedEventId?.let { id ->
            EntryDeletion(
                title = stringResource(R.string.appointment_delete_title),
                body = stringResource(R.string.appointment_delete_body),
                onConfirm = {
                    viewModel.delete(id)
                    onDismiss()
                }
            )
        },
        onConfirm = {
            save()
            onDismiss()
        }
    ) {
            // Title, professional, location and description can all be edited
            // locally and override the calendar on the next sync.
            LutealTextField(
                value = importedTitle,
                onValueChange = { importedTitle = it },
                label = { Text(stringResource(R.string.appointment_subject)) },
                modifier = Modifier.fillMaxWidth()
            )
            ProfessionalPickerField(
                professionals = professionals,
                selectedId = selectedProfessionalId,
                onSelected = { selectedProfessionalId = it },
                onCreate = viewModel::createProfessional
            )
            val mapsChooserTitle = stringResource(R.string.appointment_open_maps)
            Row(verticalAlignment = Alignment.CenterVertically) {
                LutealTextField(
                    value = location,
                    onValueChange = {
                        location = it
                        mapsUnavailable = false
                    },
                    label = { Text(stringResource(R.string.appointment_location)) },
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val query = Uri.encode(location.trim())
                        val view = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$query"))
                        try {
                            context.startActivity(Intent.createChooser(view, mapsChooserTitle))
                        } catch (_: ActivityNotFoundException) {
                            mapsUnavailable = true
                        }
                    },
                    enabled = location.isNotBlank()
                ) {
                    Icon(Icons.Rounded.Place, contentDescription = stringResource(R.string.appointment_open_maps))
                }
            }
            if (mapsUnavailable) {
                Text(stringResource(R.string.appointment_maps_unavailable))
            }
            LutealTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(stringResource(R.string.appointment_description)) },
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = LutealSpacing.sm))

            // Quand — date and time.
            Text(stringResource(R.string.appointment_section_when), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.appointment_start))
            DateTimeField(
                value = startAt,
                onValueChange = {
                    // The visit keeps its length when its start moves.
                    endAt = endAt.plus(ChronoUnit.MINUTES.between(startAt, it), ChronoUnit.MINUTES)
                    startAt = it
                }
            )
            Text(stringResource(R.string.appointment_end))
            DateTimeField(value = endAt, onValueChange = { endAt = it })

            HorizontalDivider(modifier = Modifier.padding(vertical = LutealSpacing.sm))

            // Remboursement — cost and reimbursements.
            Text(stringResource(R.string.appointment_section_reimbursement), style = MaterialTheme.typography.titleMedium)
            LutealTextField(
                value = feeText,
                onValueChange = { feeText = it },
                label = { Text(stringResource(R.string.appointment_fee)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            SettingsDropdownField(
                label = stringResource(R.string.appointment_reimbursement),
                selectedLabel = reimbursementLabel(reimbursementStatus),
                options = ReimbursementStatus.entries.map { status ->
                    status.name to reimbursementLabel(status)
                },
                onSelect = { reimbursementStatus = ReimbursementStatus.fromStored(it) }
            )
            LutealTextField(
                value = cpamText,
                onValueChange = { cpamText = it },
                label = { Text(stringResource(R.string.appointment_cpam)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            LutealTextField(
                value = mutuelleText,
                onValueChange = { mutuelleText = it },
                label = { Text(stringResource(R.string.appointment_mutuelle)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            val remaining = remainingChargeCents(
                parseEurosToCents(feeText),
                parseEurosToCents(cpamText),
                parseEurosToCents(mutuelleText)
            )
            if (remaining != null) {
                Text(stringResource(R.string.appointment_remaining, formatCents(remaining)))
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = LutealSpacing.sm))

            AppointmentAttachmentsSection(
                eventId = persistedEventId,
                selectedProfessionalId = selectedProfessionalId,
                viewModel = viewModel,
                onEnsureSaved = { save() }
            )

            AppointmentAiDerivedSections(
                attachments = attachments,
                canUseOpenRouter = canUseOpenRouter,
                summarizeRunning = attachmentJob is AttachmentJobState.Running,
                onSummarizeTranscript = { viewModel.summarize(it) }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = LutealSpacing.sm))

            // CR — the clinical report, free-form multiline.
            Text(stringResource(R.string.appointment_section_report), style = MaterialTheme.typography.titleMedium)
            LutealTextField(
                value = report,
                onValueChange = { report = it },
                label = { Text(stringResource(R.string.appointment_report)) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 4
            )
    }
}

@Composable
private fun reimbursementLabel(status: ReimbursementStatus): String = when (status) {
    ReimbursementStatus.UNSPECIFIED -> stringResource(R.string.appointment_reimbursement_empty)
    ReimbursementStatus.IN_PROGRESS -> stringResource(R.string.appointment_reimbursement_pending)
    ReimbursementStatus.NO -> stringResource(R.string.appointment_reimbursement_no)
    ReimbursementStatus.DONE -> stringResource(R.string.appointment_reimbursement_done)
}

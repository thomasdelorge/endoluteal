package fr.luteal.app.navigation.entry

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.luteal.app.R
import fr.luteal.core.designsystem.component.EntryScaffold
import fr.luteal.core.designsystem.component.LutealTextField

@Composable
fun AppointmentReportSheet(
    eventId: String,
    viewModel: AppointmentEntryViewModel,
    onDismiss: () -> Unit
) {
    val professionals by viewModel.professionals.collectAsStateWithLifecycle()
    var loaded by rememberSaveable { mutableStateOf(false) }
    var professionalId by rememberSaveable { mutableStateOf<String?>(null) }
    var report by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(eventId) {
        if (loaded) return@LaunchedEffect
        val event = viewModel.getEvent(eventId) ?: return@LaunchedEffect
        val appointment = viewModel.getAppointment(eventId)
        val suggested = appointment?.professionalId?.takeIf { it.isNotBlank() }
            ?: viewModel.suggestProfessionalId(event.notes, appointment?.location.orEmpty())
        report = appointment?.report.orEmpty()
        professionalId = suggested
        loaded = true
    }

    EntryScaffold(
        title = stringResource(R.string.appointment_report_prompt_title),
        onBack = onDismiss,
        fields = listOf(professionalId, report),
        loaded = loaded,
        missing = if (professionalId == null) stringResource(R.string.appointment_missing_professional) else null,
        onConfirm = {
            professionalId?.let { viewModel.saveReport(eventId, it, report) }
            onDismiss()
        }
    ) {
        Text(
            stringResource(R.string.appointment_report_prompt_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        ProfessionalPickerField(
            professionals = professionals,
            selectedId = professionalId,
            onSelected = { professionalId = it },
            onCreate = viewModel::createProfessional
        )
        LutealTextField(
            value = report,
            onValueChange = { report = it },
            label = { Text(stringResource(R.string.appointment_report)) },
            modifier = Modifier.fillMaxWidth(),
            minLines = 4
        )
    }
}

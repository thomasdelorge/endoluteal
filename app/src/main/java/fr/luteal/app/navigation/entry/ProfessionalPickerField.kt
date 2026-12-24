package fr.luteal.app.navigation.entry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import fr.luteal.app.R
import fr.luteal.core.designsystem.component.LutealTextField
import fr.luteal.core.designsystem.component.SettingsDropdownField
import fr.luteal.core.designsystem.theme.LutealSpacing
import fr.luteal.core.model.professional.Professional
import fr.luteal.core.model.professional.Specialty
import kotlinx.coroutines.launch

/** Professional of a visit, with creation in place. */
@Composable
fun ProfessionalPickerField(
    professionals: List<Professional>,
    selectedId: String?,
    onSelected: (String) -> Unit,
    onCreate: suspend (String, Specialty, String) -> String,
    modifier: Modifier = Modifier
) {
    var creating by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(modifier = modifier.fillMaxWidth()) {
        if (professionals.isNotEmpty()) {
            SettingsDropdownField(
                label = stringResource(R.string.appointment_professional),
                selectedLabel = professionals.find { it.id == selectedId }?.pickerLabel().orEmpty(),
                options = professionals.map { it.id to it.pickerLabel() },
                onSelect = onSelected
            )
        }
        TextButton(onClick = { creating = true }) {
            Text(stringResource(R.string.appointment_add_professional))
        }
    }
    if (creating) {
        NewProfessionalDialog(
            onDismiss = { creating = false },
            onSave = { name, specialty, custom ->
                creating = false
                scope.launch { onSelected(onCreate(name, specialty, custom)) }
            }
        )
    }
}

private fun Professional.pickerLabel() = "$name · ${displaySpecialty()}"

@Composable
private fun NewProfessionalDialog(
    onDismiss: () -> Unit,
    onSave: (String, Specialty, String) -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var specialty by rememberSaveable { mutableStateOf(Specialty.GYNECOLOGIST) }
    var customSpecialty by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.appointment_new_professional_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(LutealSpacing.sm)) {
                LutealTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.professional_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                SettingsDropdownField(
                    label = stringResource(R.string.timeline_filter_specialty),
                    selectedLabel = specialty.label,
                    options = Specialty.entries.map { it.name to it.label },
                    onSelect = { specialty = Specialty.fromStored(it) }
                )
                if (specialty == Specialty.OTHER) {
                    LutealTextField(
                        value = customSpecialty,
                        onValueChange = { customSpecialty = it },
                        label = { Text(stringResource(R.string.professional_custom_specialty)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name, specialty, customSpecialty) },
                enabled = name.isNotBlank()
            ) { Text(stringResource(R.string.meds_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

package fr.luteal.app.navigation.settings.professionals

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.luteal.app.R
import fr.luteal.core.designsystem.component.CatalogScreen
import fr.luteal.core.designsystem.component.EntryDeletion
import fr.luteal.core.designsystem.component.EntryScaffold
import fr.luteal.core.designsystem.component.LutealCard
import fr.luteal.core.designsystem.component.LutealEmptyState
import fr.luteal.core.designsystem.component.LutealTextField
import fr.luteal.core.designsystem.component.SettingsDropdownField
import fr.luteal.core.model.professional.Professional
import fr.luteal.core.model.professional.Specialty
import java.io.Serializable
import java.util.UUID

private sealed interface ProfessionalsPage : Serializable {
    data object List : ProfessionalsPage
    data class Edit(val professionalId: String?) : ProfessionalsPage
}

@Composable
fun ProfessionalsSettingsScreen(
    onBack: () -> Unit,
    viewModel: ProfessionalCatalogViewModel = hiltViewModel()
) {
    val professionals by viewModel.professionals.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf<ProfessionalsPage>(ProfessionalsPage.List) }
    val backToList = { page = ProfessionalsPage.List }
    BackHandler(onBack = onBack)

    when (val shown = page) {
        is ProfessionalsPage.Edit -> {
            val existing = professionals.find { it.id == shown.professionalId }
            // The stored entry is not read yet: an empty editor would overwrite it.
            if (shown.professionalId != null && existing == null) return
            ProfessionalEditor(
                professional = existing,
                onBack = backToList,
                onSave = {
                    viewModel.save(it)
                    backToList()
                },
                onDelete = {
                    existing?.let { viewModel.delete(it.id) }
                    backToList()
                }
            )
        }
        ProfessionalsPage.List -> CatalogScreen(
            title = stringResource(R.string.settings_professionals_title),
            onBack = onBack,
            addText = stringResource(R.string.professional_add),
            onAdd = { page = ProfessionalsPage.Edit(null) }
        ) {
            if (professionals.isEmpty()) {
                LutealEmptyState(
                    title = stringResource(R.string.professionals_empty_title),
                    body = stringResource(R.string.professionals_empty_body),
                    actionText = stringResource(R.string.professional_add),
                    onAction = { page = ProfessionalsPage.Edit(null) },
                    icon = Icons.Rounded.HealthAndSafety
                )
            }
            professionals.forEach { professional ->
                LutealCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { page = ProfessionalsPage.Edit(professional.id) }
                ) {
                    Text(professional.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        listOf(professional.displaySpecialty(), professional.place)
                            .filter { it.isNotBlank() }
                            .joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfessionalEditor(
    professional: Professional?,
    onBack: () -> Unit,
    onSave: (Professional) -> Unit,
    onDelete: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf(professional?.name.orEmpty()) }
    var specialty by rememberSaveable {
        mutableStateOf(professional?.specialty ?: Specialty.GENERAL_PRACTITIONER)
    }
    var custom by rememberSaveable { mutableStateOf(professional?.customSpecialty.orEmpty()) }
    var place by rememberSaveable { mutableStateOf(professional?.place.orEmpty()) }
    var phone by rememberSaveable { mutableStateOf(professional?.phone.orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(professional?.notes.orEmpty()) }

    EntryScaffold(
        title = stringResource(if (professional == null) R.string.professional_new else R.string.professional_edit),
        onBack = onBack,
        fields = listOf(name, specialty, custom, place, phone, notes),
        missing = if (name.isBlank()) stringResource(R.string.catalog_missing_name) else null,
        deletion = professional?.let {
            EntryDeletion(
                title = stringResource(R.string.professional_delete_title),
                body = stringResource(R.string.professional_delete_body),
                onConfirm = onDelete
            )
        },
        onConfirm = {
            onSave(
                Professional(
                    id = professional?.id ?: UUID.randomUUID().toString(),
                    name = name.trim(),
                    specialty = specialty,
                    customSpecialty = custom.trim(),
                    place = place.trim(),
                    phone = phone.trim(),
                    notes = notes.trim()
                )
            )
        }
    ) {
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
                value = custom,
                onValueChange = { custom = it },
                label = { Text(stringResource(R.string.professional_custom_specialty)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        LutealTextField(
            value = place,
            onValueChange = { place = it },
            label = { Text(stringResource(R.string.professional_place)) },
            modifier = Modifier.fillMaxWidth()
        )
        LutealTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text(stringResource(R.string.professional_phone)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        LutealTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text(stringResource(R.string.professional_notes)) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

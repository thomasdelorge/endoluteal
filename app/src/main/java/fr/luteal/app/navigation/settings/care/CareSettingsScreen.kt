package fr.luteal.app.navigation.settings.care

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Spa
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
import fr.luteal.core.model.care.CareProgram
import fr.luteal.core.model.care.CareTypeSeed
import java.io.Serializable

private sealed interface TensProgramsPage : Serializable {
    data object List : TensProgramsPage
    data class Edit(val programName: String?) : TensProgramsPage
}

@Composable
fun CareSettingsScreen(
    onBack: () -> Unit,
    viewModel: CareCatalogViewModel = hiltViewModel()
) {
    val types by viewModel.types.collectAsStateWithLifecycle()
    val programs = types.find { it.id == CareTypeSeed.TENS_ID }?.programs
    var page by rememberSaveable { mutableStateOf<TensProgramsPage>(TensProgramsPage.List) }
    val backToList = { page = TensProgramsPage.List }
    BackHandler(onBack = onBack)

    when (val shown = page) {
        is TensProgramsPage.Edit -> {
            val existing = programs?.find { it.name == shown.programName }
            // The stored program is not read yet: an empty editor would overwrite it.
            if (programs == null || (shown.programName != null && existing == null)) return
            TensProgramEditor(
                program = existing,
                otherNames = programs.map { it.name } - setOfNotNull(existing?.name),
                onBack = backToList,
                onSave = { program ->
                    if (existing == null) {
                        viewModel.addProgram(CareTypeSeed.TENS_ID, program)
                    } else {
                        viewModel.renameProgram(CareTypeSeed.TENS_ID, existing.name, program)
                    }
                    backToList()
                },
                onDelete = {
                    existing?.let { viewModel.removeProgram(CareTypeSeed.TENS_ID, it.name) }
                    backToList()
                }
            )
        }
        TensProgramsPage.List -> CatalogScreen(
            title = stringResource(R.string.care_tens_programs_title),
            onBack = onBack,
            addText = stringResource(R.string.care_add_program),
            onAdd = { page = TensProgramsPage.Edit(null) }
        ) {
            if (programs?.isEmpty() == true) {
                LutealEmptyState(
                    title = stringResource(R.string.care_programs_empty_title),
                    body = stringResource(R.string.care_programs_empty_body),
                    actionText = stringResource(R.string.care_add_program),
                    onAction = { page = TensProgramsPage.Edit(null) },
                    icon = Icons.Rounded.Spa
                )
            }
            programs.orEmpty().forEach { program ->
                LutealCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { page = TensProgramsPage.Edit(program.name) }
                ) {
                    Text(program.name, style = MaterialTheme.typography.titleMedium)
                    if (program.defaultDurationMinutes > 0) {
                        Text(
                            stringResource(R.string.care_program_minutes, program.defaultDurationMinutes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TensProgramEditor(
    program: CareProgram?,
    otherNames: List<String>,
    onBack: () -> Unit,
    onSave: (CareProgram) -> Unit,
    onDelete: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf(program?.name.orEmpty()) }
    var duration by rememberSaveable {
        mutableStateOf(program?.defaultDurationMinutes?.takeIf { it > 0 }?.toString().orEmpty())
    }
    EntryScaffold(
        title = stringResource(if (program == null) R.string.care_new_program else R.string.care_edit_program),
        onBack = onBack,
        fields = listOf(name, duration),
        missing = when {
            name.isBlank() -> stringResource(R.string.catalog_missing_name)
            name.trim() in otherNames -> stringResource(R.string.care_program_name_taken)
            else -> null
        },
        deletion = program?.let {
            EntryDeletion(
                title = stringResource(R.string.care_program_delete_title),
                body = stringResource(R.string.care_program_delete_body),
                onConfirm = onDelete
            )
        },
        onConfirm = { onSave(CareProgram(name.trim(), duration.toIntOrNull() ?: 0)) }
    ) {
        LutealTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.care_program_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        LutealTextField(
            value = duration,
            onValueChange = { duration = it.filter { ch -> ch.isDigit() } },
            label = { Text(stringResource(R.string.care_program_duration)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

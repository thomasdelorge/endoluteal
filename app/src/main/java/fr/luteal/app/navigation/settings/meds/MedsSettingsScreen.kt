package fr.luteal.app.navigation.settings.meds

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import fr.luteal.core.designsystem.component.LutealNotice
import fr.luteal.core.designsystem.component.LutealSecondaryButton
import fr.luteal.core.designsystem.component.LutealTextField
import fr.luteal.core.designsystem.component.SettingsDropdownField
import fr.luteal.core.model.meds.Composition
import fr.luteal.core.model.meds.DrugClass
import fr.luteal.core.model.meds.Medication
import fr.luteal.core.model.meds.Substance
import fr.luteal.core.model.meds.formatUnits
import fr.luteal.core.model.meds.parseDecimal
import java.io.Serializable
import java.util.UUID
import kotlin.math.roundToInt

private sealed interface MedsPage : Serializable {
    data object List : MedsPage
    data class MedicationForm(val id: String?) : MedsPage
    data object Substances : MedsPage
    data class SubstanceForm(val id: String?) : MedsPage
}

@Composable
fun MedsSettingsScreen(
    onBack: () -> Unit,
    viewModel: MedicationCatalogViewModel = hiltViewModel()
) {
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf<MedsPage>(MedsPage.List) }
    val toList = { page = MedsPage.List }
    val toSubstances = { page = MedsPage.Substances }
    BackHandler { if (page == MedsPage.Substances) toList() else onBack() }

    when (val shown = page) {
        is MedsPage.MedicationForm -> {
            val existing = catalog.medications.find { it.id == shown.id }
            // The stored entry is not read yet: an empty editor would overwrite it.
            if (shown.id != null && existing == null) return
            MedicationForm(
                medication = existing,
                substances = catalog.substances,
                onBack = toList,
                onSave = {
                    viewModel.saveMedication(it)
                    toList()
                }
            )
        }
        is MedsPage.SubstanceForm -> {
            val existing = catalog.substances.find { it.id == shown.id }
            if (shown.id != null && existing == null) return
            SubstanceForm(
                substance = existing,
                onBack = toSubstances,
                onSave = {
                    viewModel.saveSubstance(it)
                    toSubstances()
                }
            )
        }
        MedsPage.List -> CatalogScreen(
            title = stringResource(R.string.settings_meds_title),
            onBack = onBack,
            addText = stringResource(R.string.meds_add_medication),
            onAdd = { page = MedsPage.MedicationForm(null) }
        ) {
            if (catalog.medications.isEmpty()) {
                LutealEmptyState(
                    title = stringResource(R.string.meds_empty),
                    body = stringResource(R.string.meds_empty_body),
                    actionText = stringResource(R.string.meds_add_medication),
                    onAction = { page = MedsPage.MedicationForm(null) },
                    icon = Icons.Rounded.Medication
                )
            }
            catalog.medications.sortedBy { it.archived }.forEach { medication ->
                LutealCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { page = MedsPage.MedicationForm(medication.id) }
                ) {
                    val composition = medication.compositions.mapNotNull { part ->
                        catalog.substances.find { it.id == part.substanceId }?.name
                    }.joinToString(" · ")
                    Text(medication.name, style = MaterialTheme.typography.titleMedium)
                    if (composition.isNotBlank()) {
                        Text(composition, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (medication.archived) {
                        Text(
                            stringResource(R.string.meds_archived),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            LutealSecondaryButton(
                text = stringResource(R.string.meds_open_substances),
                onClick = toSubstances,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = stringResource(R.string.meds_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        MedsPage.Substances -> CatalogScreen(
            title = stringResource(R.string.meds_substances),
            onBack = toList,
            addText = stringResource(R.string.meds_new_substance),
            onAdd = { page = MedsPage.SubstanceForm(null) }
        ) {
            catalog.substances.forEach { substance ->
                LutealCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { page = MedsPage.SubstanceForm(substance.id) }
                ) {
                    Text(substance.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        substanceLimitsSummary(substance),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun substanceLimitsSummary(substance: Substance): String {
    val parts = mutableListOf<String>()
    val periodMax = substance.maxPerIntakeMg
    val hours = substance.minIntervalMinutes?.let { (it / 60.0).roundToInt() }
    if (periodMax != null && hours != null) {
        parts += stringResource(R.string.meds_substance_limit_period, periodMax, hours)
    }
    substance.maxDailyMg?.let { parts += stringResource(R.string.meds_substance_limit_daily, it) }
    return parts.joinToString(" · ").ifBlank { stringResource(R.string.meds_substance_no_limits) }
}

@Composable
private fun SectionTitle(title: String) {
    Text(title, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun MedicationForm(
    medication: Medication?,
    substances: List<Substance>,
    onBack: () -> Unit,
    onSave: (Medication) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(medication?.name.orEmpty()) }
    var repeatHours by rememberSaveable { mutableStateOf(medication?.repeatEveryHours?.toString().orEmpty()) }
    var rows by rememberSaveable {
        mutableStateOf(
            medication?.compositions?.map { it.substanceId to formatUnits(it.amountMgPerUnit) }
                ?.ifEmpty { null } ?: listOf("" to "")
        )
    }
    var contraindicatedIds by rememberSaveable {
        mutableStateOf(medication?.contraindicatedSubstanceIds.orEmpty())
    }
    val compositions = rows.mapNotNull { (substanceId, amount) ->
        val mg = parseDecimal(amount) ?: 0.0
        if (substanceId.isBlank() || mg <= 0.0) null else Composition(substanceId, mg)
    }
    // An untouched extra row is dropped, a half-filled one is not: it would vanish without a word.
    val incomplete = rows.count { (substanceId, amount) -> substanceId.isNotBlank() || amount.isNotBlank() } !=
        compositions.size

    fun edited(archived: Boolean) = Medication(
        id = medication?.id ?: UUID.randomUUID().toString(),
        name = name.trim(),
        form = medication?.form.orEmpty(),
        contraindications = medication?.contraindications.orEmpty(),
        archived = archived,
        compositions = compositions,
        contraindicatedSubstanceIds = contraindicatedIds,
        repeatEveryHours = repeatHours.toIntOrNull()?.takeIf { it > 0 }
    )

    EntryScaffold(
        title = stringResource(if (medication == null) R.string.meds_new_medication else R.string.meds_edit_medication),
        onBack = onBack,
        fields = listOf(name, repeatHours, rows, contraindicatedIds),
        missing = when {
            name.isBlank() -> stringResource(R.string.catalog_missing_name)
            compositions.isEmpty() || incomplete -> stringResource(R.string.meds_missing_composition)
            else -> null
        },
        deletion = medication?.takeIf { !it.archived }?.let {
            EntryDeletion(
                title = stringResource(R.string.meds_archive_title),
                body = stringResource(R.string.meds_archive_confirm),
                actionText = stringResource(R.string.meds_archive),
                // Archives the stored entry: unsaved or invalid edits must not come along.
                onConfirm = { onSave(it.copy(archived = true)) }
            )
        },
        onConfirm = { onSave(edited(archived = medication?.archived ?: false)) }
    ) {
        if (medication?.archived == true) {
            LutealNotice(
                text = stringResource(R.string.meds_archived_notice),
                actionText = stringResource(R.string.meds_restore),
                onAction = { onSave(medication.copy(archived = false)) }
            )
        }
        LutealTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.meds_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        LutealTextField(
            value = repeatHours,
            onValueChange = { repeatHours = it.filter { ch -> ch.isDigit() } },
            label = { Text(stringResource(R.string.meds_repeat_every_hours)) },
            supportingText = { Text(stringResource(R.string.meds_optional)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        SectionTitle(stringResource(R.string.meds_section_composition))
        rows.forEachIndexed { index, row ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                SettingsDropdownField(
                    label = stringResource(R.string.meds_target_substance),
                    selectedLabel = substances.find { it.id == row.first }?.name.orEmpty(),
                    options = substances.map { it.id to it.name },
                    onSelect = { picked ->
                        rows = rows.toMutableList().also { it[index] = picked to row.second }
                    },
                    modifier = Modifier.weight(1f)
                )
                if (rows.size > 1) {
                    IconButton(onClick = { rows = rows.filterIndexed { i, _ -> i != index } }) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.meds_remove_substance)
                        )
                    }
                }
            }
            LutealTextField(
                value = row.second,
                onValueChange = { value ->
                    rows = rows.toMutableList().also { it[index] = row.first to value }
                },
                label = { Text(stringResource(R.string.meds_amount_mg)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        LutealSecondaryButton(
            text = stringResource(R.string.meds_add_composition),
            onClick = { rows = rows + ("" to "") },
            modifier = Modifier.fillMaxWidth()
        )
        SectionTitle(stringResource(R.string.meds_section_contraindications))
        contraindicatedIds.forEach { substanceId ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    substances.find { it.id == substanceId }?.name ?: substanceId,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { contraindicatedIds = contraindicatedIds - substanceId }) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.meds_remove_substance)
                    )
                }
            }
        }
        val available = substances.filter { it.id !in contraindicatedIds }
        if (available.isNotEmpty()) {
            SettingsDropdownField(
                label = stringResource(R.string.meds_add_contraindicated_substance),
                selectedLabel = "",
                options = available.map { it.id to it.name },
                onSelect = { contraindicatedIds = contraindicatedIds + it }
            )
        }
    }
}

@Composable
private fun SubstanceForm(
    substance: Substance?,
    onBack: () -> Unit,
    onSave: (Substance) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(substance?.name.orEmpty()) }
    var maxPeriod by rememberSaveable {
        mutableStateOf(substance?.maxPerIntakeMg?.let(::formatUnits).orEmpty())
    }
    val storedHours = substance?.minIntervalMinutes?.let { (it / 60.0).roundToInt().toString() }.orEmpty()
    var everyHours by rememberSaveable { mutableStateOf(storedHours) }
    var maxDaily by rememberSaveable { mutableStateOf(substance?.maxDailyMg?.let(::formatUnits).orEmpty()) }

    EntryScaffold(
        title = stringResource(if (substance == null) R.string.meds_new_substance else R.string.meds_edit_substance),
        onBack = onBack,
        fields = listOf(name, maxPeriod, everyHours, maxDaily),
        missing = when {
            name.isBlank() -> stringResource(R.string.catalog_missing_name)
            // An unreadable limit would be stored as « no limit » and silence the dose alerts.
            listOf(maxPeriod, maxDaily).any { it.isNotBlank() && (parseDecimal(it) ?: 0.0) <= 0.0 } ->
                stringResource(R.string.meds_invalid_limit)
            else -> null
        },
        onConfirm = {
            onSave(
                Substance(
                    id = substance?.id ?: UUID.randomUUID().toString(),
                    name = name.trim(),
                    drugClass = substance?.drugClass ?: DrugClass.OTHER,
                    maxDailyMg = parseDecimal(maxDaily),
                    maxPerIntakeMg = parseDecimal(maxPeriod),
                    // The field shows rounded hours: untouched, the stored minutes stay.
                    minIntervalMinutes = if (everyHours == storedHours) {
                        substance?.minIntervalMinutes
                    } else {
                        everyHours.toIntOrNull()?.takeIf { it > 0 }?.times(60)
                    },
                    validated = substance?.validated ?: true,
                    notes = substance?.notes.orEmpty()
                )
            )
        }
    ) {
        LutealTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.meds_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        SectionTitle(stringResource(R.string.meds_section_limits))
        LutealTextField(
            value = maxPeriod,
            onValueChange = { maxPeriod = it },
            label = { Text(stringResource(R.string.meds_max_period)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        LutealTextField(
            value = everyHours,
            onValueChange = { everyHours = it.filter { ch -> ch.isDigit() } },
            label = { Text(stringResource(R.string.meds_every_hours)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        LutealTextField(
            value = maxDaily,
            onValueChange = { maxDaily = it },
            label = { Text(stringResource(R.string.meds_max_daily)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

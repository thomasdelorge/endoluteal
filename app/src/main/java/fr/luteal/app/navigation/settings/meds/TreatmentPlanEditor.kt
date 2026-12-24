package fr.luteal.app.navigation.settings.meds

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import fr.luteal.app.R
import fr.luteal.core.designsystem.component.DateField
import fr.luteal.core.designsystem.component.EntryDeletion
import fr.luteal.core.designsystem.component.EntryScaffold
import fr.luteal.core.designsystem.component.LutealNotice
import fr.luteal.core.designsystem.component.LutealTextField
import fr.luteal.core.designsystem.component.SettingsSearchableDropdownField
import fr.luteal.core.designsystem.component.TimeListField
import fr.luteal.core.model.meds.TreatmentPlan
import fr.luteal.core.model.meds.formatUnits
import fr.luteal.core.model.meds.parseDecimal
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

@Composable
fun TreatmentPlanEditor(
    medications: List<Pair<String, String>>,
    plan: TreatmentPlan?,
    onBack: () -> Unit,
    onOpenCatalog: () -> Unit,
    onSave: (TreatmentPlan) -> Unit,
    onDelete: () -> Unit
) {
    var medicationId by rememberSaveable { mutableStateOf(plan?.medicationId) }
    var units by rememberSaveable { mutableStateOf(formatUnits(plan?.unitsPerDose ?: 1.0)) }
    var times by rememberSaveable { mutableStateOf(plan?.timesOfDay ?: listOf(LocalTime.of(8, 0))) }
    var start by rememberSaveable { mutableStateOf(plan?.startDate ?: LocalDate.now()) }
    var end by rememberSaveable { mutableStateOf(plan?.endDate) }
    val count = parseDecimal(units)?.takeIf { it > 0.0 }

    EntryScaffold(
        title = stringResource(if (plan == null) R.string.meds_new_plan else R.string.meds_edit_plan),
        onBack = onBack,
        fields = listOf(medicationId, units, times, start, end),
        missing = when {
            medicationId == null -> stringResource(R.string.intake_missing_medication)
            count == null -> stringResource(R.string.intake_missing_units)
            times.isEmpty() -> stringResource(R.string.meds_missing_time)
            end?.isBefore(start) == true -> stringResource(R.string.appointment_end_before_start)
            else -> null
        },
        deletion = plan?.let {
            EntryDeletion(
                title = stringResource(R.string.meds_plan_delete_title),
                body = stringResource(R.string.meds_plan_delete_body),
                onConfirm = onDelete
            )
        },
        onConfirm = {
            val id = medicationId
            if (id != null && count != null) {
                onSave(
                    TreatmentPlan(
                        id = plan?.id ?: UUID.randomUUID().toString(),
                        medicationId = id,
                        unitsPerDose = count,
                        timesOfDay = times,
                        startDate = start,
                        endDate = end,
                        active = plan?.active ?: true,
                        continuousHormonal = plan?.continuousHormonal ?: false
                    )
                )
            }
        }
    ) {
        if (medications.isEmpty()) {
            LutealNotice(
                text = stringResource(R.string.meds_plan_no_medication),
                actionText = stringResource(R.string.intake_open_catalog),
                onAction = onOpenCatalog
            )
        } else {
            SettingsSearchableDropdownField(
                label = stringResource(R.string.intake_medication),
                selectedId = medicationId.orEmpty(),
                options = medications,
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
        TimeListField(
            times = times,
            onTimesChange = { times = it },
            label = stringResource(R.string.meds_times_label),
            modifier = Modifier.fillMaxWidth()
        )
        DateField(value = start, onValueChange = { start = it }, label = stringResource(R.string.meds_start))
        DateField(value = end, onValueChange = { end = it }, label = stringResource(R.string.meds_end))
        if (end != null) {
            TextButton(onClick = { end = null }) { Text(stringResource(R.string.meds_clear_end)) }
        }
    }
}

package fr.luteal.app.navigation.settings.meds

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.luteal.app.R
import fr.luteal.app.navigation.meds.MedsViewModel
import fr.luteal.core.common.LocalizedDateFormatter
import fr.luteal.core.designsystem.component.CatalogScreen
import fr.luteal.core.designsystem.component.LutealCard
import fr.luteal.core.designsystem.component.LutealEmptyState
import java.io.Serializable

private sealed interface PlansPage : Serializable {
    data object List : PlansPage
    data class Edit(val planId: String?) : PlansPage
}

@Composable
fun TreatmentPlansSettingsScreen(
    onBack: () -> Unit,
    onOpenCatalog: () -> Unit,
    viewModel: MedsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf<PlansPage>(PlansPage.List) }
    val backToList = { page = PlansPage.List }
    BackHandler(onBack = onBack)

    when (val shown = page) {
        is PlansPage.Edit -> {
            val row = state.plans.find { it.plan.id == shown.planId }
            val existing = row?.plan
            // A plan can still point to a medication archived since.
            val archived = row?.takeIf { it.plan.medicationId !in state.medications.map { m -> m.first } }
            // The stored plan is not read yet: an empty editor would overwrite it.
            if (shown.planId != null && existing == null) return
            TreatmentPlanEditor(
                medications = state.medications + listOfNotNull(archived?.let { it.plan.medicationId to it.name }),
                plan = existing,
                onBack = backToList,
                onOpenCatalog = onOpenCatalog,
                onSave = {
                    viewModel.upsertPlan(it)
                    backToList()
                },
                onDelete = {
                    existing?.let { viewModel.deletePlan(it.id) }
                    backToList()
                }
            )
        }
        PlansPage.List -> CatalogScreen(
            title = stringResource(R.string.meds_plans),
            onBack = onBack,
            addText = stringResource(R.string.meds_add_plan),
            onAdd = { page = PlansPage.Edit(null) }
        ) {
            if (state.plans.isEmpty()) {
                LutealEmptyState(
                    title = stringResource(R.string.meds_plans_empty),
                    body = stringResource(R.string.meds_plans_empty_body),
                    actionText = stringResource(R.string.meds_add_plan),
                    onAction = { page = PlansPage.Edit(null) },
                    icon = Icons.Rounded.Event
                )
            }
            state.plans.forEach { row ->
                LutealCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { page = PlansPage.Edit(row.plan.id) }
                ) {
                    Text(row.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        row.plan.timesOfDay.joinToString(", ") { LocalizedDateFormatter.formatTime(it) },
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    row.nextAt?.let {
                        Text(
                            stringResource(R.string.meds_next_slot, LocalizedDateFormatter.formatNumericDateTime(it)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Text(
                stringResource(R.string.meds_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

package fr.luteal.app.navigation.meds

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.luteal.app.R
import fr.luteal.app.navigation.ScreenHeader
import fr.luteal.core.common.LocalizedDateFormatter
import fr.luteal.core.designsystem.component.LutealCard
import fr.luteal.core.designsystem.component.LutealEmptyState
import fr.luteal.core.designsystem.component.LutealPrimaryButton
import fr.luteal.core.designsystem.component.LutealSecondaryButton
import fr.luteal.core.designsystem.theme.LutealSpacing
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun MedsScreen(
    onLogIntake: () -> Unit,
    onOpenIntake: (eventId: String, date: LocalDate) -> Unit,
    onOpenCatalog: () -> Unit,
    onOpenPlans: () -> Unit,
    viewModel: MedsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val zone = remember { ZoneId.systemDefault() }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(LutealSpacing.md),
        verticalArrangement = Arrangement.spacedBy(LutealSpacing.sm)
    ) {
        ScreenHeader(
            title = stringResource(R.string.nav_medications),
            subtitle = stringResource(R.string.meds_disclaimer)
        )
        if (!state.loaded) return@Column
        if (state.medications.isEmpty()) {
            LutealEmptyState(
                title = stringResource(R.string.meds_empty),
                body = stringResource(R.string.meds_empty_body),
                actionText = stringResource(R.string.intake_open_catalog),
                onAction = onOpenCatalog,
                icon = Icons.Rounded.Medication
            )
        } else {
            LutealPrimaryButton(
                text = stringResource(R.string.meds_log_intake),
                onClick = onLogIntake,
                modifier = Modifier.fillMaxWidth()
            )
            LutealSecondaryButton(
                text = stringResource(R.string.meds_plans),
                onClick = onOpenPlans,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Text(stringResource(R.string.meds_recent), style = MaterialTheme.typography.titleMedium)
        if (state.recentIntakes.isEmpty()) {
            Text(
                stringResource(R.string.meds_recent_empty),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        state.recentIntakes.forEach { intake ->
            val takenLabel = intake.takenAt.atZone(zone).toLocalDateTime()
                .let(LocalizedDateFormatter::formatNumericDateTime)
            val nextLabel = intake.nextReminderAt?.atZone(zone)?.toLocalDateTime()
                ?.let(LocalizedDateFormatter::formatNumericDateTime)
            LutealCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    onOpenIntake(
                        intake.eventId,
                        intake.takenAt.atZone(zone).toLocalDate()
                    )
                }
            ) {
                Text(intake.name, style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.meds_last_intake, takenLabel))
                if (nextLabel != null) {
                    Text(
                        stringResource(R.string.meds_next_possible, nextLabel),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        TreatmentEffectCard()
    }
}

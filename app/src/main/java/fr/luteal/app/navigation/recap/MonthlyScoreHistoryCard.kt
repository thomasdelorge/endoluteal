package fr.luteal.app.navigation.recap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.luteal.app.R
import fr.luteal.core.data.repository.QuestionnaireResultRepository
import fr.luteal.core.designsystem.component.LutealCard
import fr.luteal.core.designsystem.component.LutealSecondaryButton
import fr.luteal.core.designsystem.theme.LutealSpacing
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class MonthlyScoreRow(
    val periodLabel: String,
    val score: Int
)

@HiltViewModel
class MonthlyScoreHistoryViewModel @Inject constructor(
    repository: QuestionnaireResultRepository
) : ViewModel() {
    val rows: StateFlow<List<MonthlyScoreRow>> = repository.observeAll().map { results ->
        results.map { MonthlyScoreRow(periodLabel = it.period.format(PERIOD_FORMAT), score = it.score) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private companion object {
        val PERIOD_FORMAT: DateTimeFormatter =
            DateTimeFormatter.ofPattern("MMMM yyyy", Locale.FRENCH)
    }
}

@Composable
fun MonthlyScoreHistoryCard(
    onOpen: (YearMonth) -> Unit,
    viewModel: MonthlyScoreHistoryViewModel = hiltViewModel()
) {
    val rows by viewModel.rows.collectAsStateWithLifecycle()
    LutealCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(LutealSpacing.xs)) {
            Text(
                text = stringResource(R.string.monthly_score_history_title),
                style = MaterialTheme.typography.titleMedium
            )
            if (rows.isEmpty()) {
                Text(
                    text = stringResource(R.string.monthly_score_history_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                rows.forEach { row ->
                    Text(
                        text = stringResource(
                            R.string.monthly_score_history_row,
                            row.periodLabel,
                            row.score
                        ),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            LutealSecondaryButton(
                text = stringResource(R.string.monthly_open_current),
                onClick = { onOpen(YearMonth.now()) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

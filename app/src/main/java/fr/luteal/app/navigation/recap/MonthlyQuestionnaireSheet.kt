package fr.luteal.app.navigation.recap

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.luteal.app.R
import fr.luteal.core.common.LocalizedDateFormatter
import fr.luteal.core.designsystem.component.DiscardDialog
import fr.luteal.core.designsystem.component.FullScreenEntry
import fr.luteal.core.designsystem.component.LutealPrimaryButton
import fr.luteal.core.designsystem.component.ScreenTopBar
import fr.luteal.core.designsystem.theme.LutealSpacing
import fr.luteal.core.model.recap.InspiredMonthlyQuestionnaire
import java.time.YearMonth
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MonthlyQuestionnaireSheet(
    period: YearMonth,
    viewModel: MonthlyQuestionnaireViewModel,
    onDismiss: () -> Unit
) {
    LaunchedEffect(period) { viewModel.openPeriod(period) }
    val answers by viewModel.answers.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { InspiredMonthlyQuestionnaire.QUESTION_COUNT })

    val changed by viewModel.changed.collectAsStateWithLifecycle()
    var askDiscard by rememberSaveable { mutableStateOf(false) }
    val leave = { if (changed) askDiscard = true else onDismiss() }
    BackHandler(onBack = leave)
    if (askDiscard) {
        DiscardDialog(
            onDiscard = {
                viewModel.discard()
                onDismiss()
            },
            onKeep = { askDiscard = false }
        )
    }

    FullScreenEntry {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(LutealSpacing.md),
            verticalArrangement = Arrangement.spacedBy(LutealSpacing.sm)
        ) {
            ScreenTopBar(title = stringResource(R.string.monthly_questionnaire_title), onBack = leave)
            Text(
                text = LocalizedDateFormatter.formatMonthYear(period.atDay(1), Locale.FRENCH),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = stringResource(R.string.monthly_questionnaire_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalPager(
                state = pagerState,
                verticalAlignment = Alignment.Top,
                modifier = Modifier.weight(1f)
            ) { page ->
                Column(verticalArrangement = Arrangement.spacedBy(LutealSpacing.sm)) {
                    Text(
                        stringResource(
                            R.string.monthly_question_position,
                            page + 1,
                            InspiredMonthlyQuestionnaire.QUESTION_COUNT
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(stringResource(viewModel.questionRes(page)), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.monthly_answer_scale),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(LutealSpacing.xs)) {
                        (InspiredMonthlyQuestionnaire.ANSWER_MIN..InspiredMonthlyQuestionnaire.ANSWER_MAX).forEach { value ->
                            FilterChip(
                                selected = answers[page] == value,
                                onClick = { viewModel.setAnswer(page, value) },
                                label = { Text(value.toString()) }
                            )
                        }
                    }
                }
            }
            val lastPage = pagerState.currentPage == InspiredMonthlyQuestionnaire.QUESTION_COUNT - 1
            val missing = answers.count { it == null }
            if (lastPage && missing > 0) {
                Text(
                    pluralStringResource(R.plurals.monthly_missing_answers, missing, missing),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            LutealPrimaryButton(
                text = stringResource(if (lastPage) R.string.meds_save else R.string.recap_continue),
                onClick = {
                    if (lastPage) {
                        viewModel.save(onDismiss)
                    } else {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    }
                },
                enabled = !lastPage || missing == 0,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

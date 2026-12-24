package fr.luteal.app.navigation.recap

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.luteal.app.R
import fr.luteal.app.navigation.recap.steps.BowelStep
import fr.luteal.app.navigation.recap.steps.CycleStep
import fr.luteal.app.navigation.recap.steps.GeneralStep
import fr.luteal.app.navigation.recap.steps.PAIN_STEP_SUBPAGES
import fr.luteal.app.navigation.recap.steps.PainStep
import fr.luteal.app.navigation.recap.steps.PsyStep
import fr.luteal.core.common.LocalizedDateFormatter
import fr.luteal.core.designsystem.component.FullScreenEntry
import fr.luteal.core.designsystem.component.LutealPrimaryButton
import fr.luteal.core.designsystem.component.LutealSecondaryButton
import fr.luteal.core.designsystem.component.ScreenTopBar
import fr.luteal.core.designsystem.theme.LutealSpacing
import fr.luteal.core.model.recap.RecapStep
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun RecapWizardSheet(
    date: LocalDate,
    viewModel: RecapWizardViewModel,
    startAtFirstPage: Boolean = false,
    onDismiss: () -> Unit
) {
    LaunchedEffect(date) { viewModel.open(date) }
    val recap by viewModel.recap.collectAsStateWithLifecycle()
    val cycleUi by viewModel.cycleUi.collectAsStateWithLifecycle()
    val hideDyspareunia by viewModel.hideDyspareunia.collectAsStateWithLifecycle()
    val hideLibido by viewModel.hideLibido.collectAsStateWithLifecycle()
    val steps = RecapStep.ordered
    val pagerState = rememberPagerState(pageCount = { steps.size })
    val scope = rememberCoroutineScope()
    val drafts = remember { mutableStateMapOf<Int, StepDraft>() }
    var painSubPage by rememberSaveable { mutableIntStateOf(0) }
    val activePage = pagerState.settledPage
    val currentStep = steps.getOrNull(activePage)

    // Only touched steps are stored: an untouched one swiped past would record « no bleeding ».
    fun saveTouched(exceptPage: Int? = null) {
        drafts.filter { (page, draft) -> page != exceptPage && draft.changed }.forEach { (page, draft) ->
            drafts[page] = draft.copy(changed = false)
            draft.save {}
        }
    }

    fun close() {
        saveTouched()
        viewModel.clear()
        onDismiss()
    }
    BackHandler(onBack = ::close)
    // Rotation: the steps restart from the stored recap.
    DisposableEffect(Unit) { onDispose { saveTouched() } }

    var positioned by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(recap?.date, startAtFirstPage) {
        val loaded = recap ?: return@LaunchedEffect
        if (positioned) return@LaunchedEffect
        positioned = true
        val target = loaded.wizardStartPage(startAtFirstPage)
        if (pagerState.currentPage != target) {
            pagerState.scrollToPage(target)
        }
    }

    LaunchedEffect(activePage) {
        saveTouched(exceptPage = activePage)
        if (steps.getOrNull(activePage) != RecapStep.PAIN) {
            painSubPage = 0
        }
    }

    fun continueFrom(page: Int) {
        if (steps[page] == RecapStep.PAIN && painSubPage < PAIN_STEP_SUBPAGES - 1) {
            painSubPage += 1
            return
        }
        val draft = drafts[page] ?: return
        drafts[page] = draft.copy(changed = false)
        draft.save {
            if (page < steps.lastIndex) {
                scope.launch { pagerState.animateScrollToPage(page + 1) }
            } else {
                close()
            }
        }
    }

    FullScreenEntry {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(LutealSpacing.md),
            verticalArrangement = Arrangement.spacedBy(LutealSpacing.sm)
        ) {
            ScreenTopBar(title = stringResource(R.string.recap_wizard_title), onBack = ::close)
            Text(
                text = LocalizedDateFormatter.formatFullDate(date, Locale.FRENCH),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val progress = (recap?.completedSteps?.size ?: 0).toFloat() / steps.size
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            val currentRecap = recap
            if (currentRecap == null) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                HorizontalPager(
                    state = pagerState,
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.weight(1f)
                ) { page ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(LutealSpacing.sm)
                    ) {
                        when (steps[page]) {
                            RecapStep.CYCLE -> CycleStep(cycleUi, currentRecap.cycle) { payload, changed ->
                                drafts[page] = StepDraft(changed) { viewModel.finishCycleStep(payload, it) }
                            }
                            RecapStep.PAIN -> PainStep(
                                hideDyspareunia = hideDyspareunia,
                                initial = currentRecap.pain,
                                subPage = if (page == activePage) painSubPage else 0
                            ) { payload, changed ->
                                drafts[page] = StepDraft(changed) { viewModel.finishPainStep(payload, it) }
                            }
                            RecapStep.PSY -> PsyStep(hideLibido, currentRecap.psy) { payload, changed ->
                                drafts[page] = StepDraft(changed) { viewModel.finishPsyStep(payload, it) }
                            }
                            RecapStep.GENERAL -> GeneralStep(currentRecap.general) { payload, changed ->
                                drafts[page] = StepDraft(changed) { viewModel.finishGeneralStep(payload, it) }
                            }
                            RecapStep.BOWEL -> BowelStep(currentRecap.bowel) { payload, changed ->
                                drafts[page] = StepDraft(changed) { viewModel.finishBowelStep(payload, it) }
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(LutealSpacing.sm)
            ) {
                val onPainScales = currentStep == RecapStep.PAIN && painSubPage > 0
                if (currentRecap != null && (activePage > 0 || onPainScales)) {
                    LutealSecondaryButton(
                        text = stringResource(R.string.recap_previous),
                        onClick = {
                            if (onPainScales) {
                                painSubPage -= 1
                            } else {
                                scope.launch { pagerState.animateScrollToPage(activePage - 1) }
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("recap_previous")
                    )
                }
                LutealPrimaryButton(
                    text = stringResource(
                        if (activePage == steps.lastIndex) R.string.meds_save else R.string.recap_continue
                    ),
                    onClick = { continueFrom(activePage) },
                    enabled = currentRecap != null && drafts[activePage] != null,
                    modifier = Modifier.weight(1f).testTag("recap_continue")
                )
            }
        }
    }
}

/** What a step would store now; [changed] when it differs from what is already stored. */
private data class StepDraft(val changed: Boolean, val save: (onDone: () -> Unit) -> Unit)

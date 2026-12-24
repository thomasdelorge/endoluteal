package fr.luteal.app.navigation.recap

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import fr.luteal.app.R
import fr.luteal.app.navigation.recap.steps.CycleStep
import fr.luteal.core.model.recap.RecapCyclePayload
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CycleStepEditRegressionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun saveUsesLatestInitialAfterRecapReload() {
        var initial by mutableStateOf(
            RecapCyclePayload(hasBleeding = true, bleedingIntensity = "HEAVY")
        )
        var draft: RecapCyclePayload? = null
        var changed = false
        composeRule.setContent {
            CycleStep(ui = null, initial = initial) { payload, isChanged ->
                draft = payload
                changed = isChanged
            }
        }
        composeRule.waitForIdle()
        assertEquals(true, draft?.hasBleeding)
        assertEquals("HEAVY", draft?.bleedingIntensity)
        assertEquals(true, draft?.acceptEstimatedPhase)
        assertEquals("", draft?.phaseOverride)

        initial = RecapCyclePayload(hasBleeding = false)
        composeRule.waitForIdle()
        assertEquals(false, draft?.hasBleeding)
        assertEquals("", draft?.bleedingIntensity)
        assertEquals(false, changed)
    }

    @Test
    fun onlyATouchedStepIsReportedAsChanged() {
        var draft: RecapCyclePayload? = null
        var changed = false
        composeRule.setContent {
            CycleStep(ui = null, initial = RecapCyclePayload()) { payload, isChanged ->
                draft = payload
                changed = isChanged
            }
        }
        composeRule.waitForIdle()
        assertEquals(false, changed)

        val context = ApplicationProvider.getApplicationContext<Context>()
        composeRule.onAllNodesWithText(context.getString(R.string.recap_bleeding_none))[0].performClick()
        composeRule.onNodeWithText(context.getString(R.string.recap_bleeding_yes_heavy)).performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        assertEquals(true, changed)
        assertEquals("HEAVY", draft?.bleedingIntensity)
    }
}

package fr.luteal.app.navigation.recap

import fr.luteal.core.data.repository.QuestionnaireResult
import fr.luteal.core.data.repository.QuestionnaireResultRepository
import java.time.Instant
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MonthlyQuestionnaireViewModelTest {

    private val saved = mutableListOf<List<Int>>()
    private val viewModel by lazy {
        MonthlyQuestionnaireViewModel(object : QuestionnaireResultRepository {
            override suspend fun allOnce() = emptyList<QuestionnaireResult>()
            override fun observeAll() = flowOf(emptyList<QuestionnaireResult>())
            override suspend fun getForPeriod(period: YearMonth): QuestionnaireResult? = null
            override suspend fun save(period: YearMonth, answers: List<Int>): QuestionnaireResult {
                saved += answers
                return QuestionnaireResult("id", period, answers, 0, Instant.EPOCH)
            }
        })
    }

    @Before
    fun setup() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun savesOnlyOnceEveryQuestionIsAnswered() {
        (0..3).forEach { viewModel.setAnswer(it, 1) }
        viewModel.save {}
        assertTrue(saved.isEmpty())

        viewModel.setAnswer(4, 0)
        assertTrue(viewModel.changed.value)
        viewModel.save {}
        assertFalse(viewModel.changed.value)
        assertEquals(listOf(listOf(1, 1, 1, 1, 0)), saved)
    }
}

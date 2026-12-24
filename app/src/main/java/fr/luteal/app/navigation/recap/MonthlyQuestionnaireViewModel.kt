package fr.luteal.app.navigation.recap

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.luteal.app.R
import fr.luteal.core.data.repository.QuestionnaireResultRepository
import fr.luteal.core.model.recap.InspiredMonthlyQuestionnaire
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private val NO_ANSWERS: List<Int?> = List(InspiredMonthlyQuestionnaire.QUESTION_COUNT) { null }

@HiltViewModel
class MonthlyQuestionnaireViewModel @Inject constructor(
    private val repository: QuestionnaireResultRepository
) : ViewModel() {
    private val _period = MutableStateFlow(YearMonth.now())
    val period: StateFlow<YearMonth> = _period.asStateFlow()

    private val _answers = MutableStateFlow(NO_ANSWERS)
    /** `null` until the question is answered: an untouched question must not count as the best score. */
    val answers: StateFlow<List<Int?>> = _answers.asStateFlow()

    private val _changed = MutableStateFlow(false)
    val changed: StateFlow<Boolean> = _changed.asStateFlow()

    fun openPeriod(period: YearMonth) {
        // Called again after a rotation: the answers given so far stay.
        if (_changed.value && _period.value == period) return
        _period.value = period
        _changed.value = false
        viewModelScope.launch {
            val existing = repository.getForPeriod(period)
            _answers.value = existing?.answers ?: NO_ANSWERS
        }
    }

    fun discard() {
        _changed.value = false
    }

    fun setAnswer(index: Int, value: Int) {
        _answers.value = _answers.value.toMutableList().also { it[index] = value }
        _changed.value = true
    }

    fun save(onDone: () -> Unit) {
        val complete = _answers.value.filterNotNull()
        if (complete.size != InspiredMonthlyQuestionnaire.QUESTION_COUNT) return
        viewModelScope.launch {
            repository.save(_period.value, complete)
            _changed.value = false
            onDone()
        }
    }

    fun questionRes(index: Int): Int = when (index) {
        0 -> R.string.monthly_q1
        1 -> R.string.monthly_q2
        2 -> R.string.monthly_q3
        3 -> R.string.monthly_q4
        else -> R.string.monthly_q5
    }
}

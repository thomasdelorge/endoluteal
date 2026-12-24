package fr.luteal.core.model.care

object CareTypeSeed {
    const val TENS_ID = "care-tens"

    fun tens() = CareType(TENS_ID, "TENS", emptyList(), false)
}

package fr.luteal.core.model.meds

/** French decimal input: accepts both `1,5` and `1.5`. */
fun parseDecimal(raw: String): Double? = raw.trim().replace(',', '.').toDoubleOrNull()

fun formatUnits(units: Double): String =
    if (units % 1.0 == 0.0) units.toInt().toString() else units.toString().replace('.', ',')

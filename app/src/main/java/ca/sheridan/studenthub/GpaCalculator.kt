package ca.sheridan.studenthub

import java.math.BigDecimal
import java.math.RoundingMode

data class Grade(val id: String, val code: String, val credits: BigDecimal, val mark: String, val pending: Boolean)

object GpaCalculator {
    private data class Band(val minimum: Int, val letter: String, val tenths: Int)

    // Sheridan Office of the Registrar: myotr.sheridancollege.ca/grading_systems.html
    private val scale = listOf(
        Band(90, "A+", 40), Band(85, "A", 38), Band(80, "A-", 36),
        Band(75, "B+", 33), Band(70, "B", 30), Band(65, "C+", 25),
        Band(60, "C", 20), Band(55, "D+", 15), Band(50, "D", 10), Band(0, "F", 0)
    )
    private val unweighted = setOf("S", "U", "I", "AG", "AS", "BT", "CTN", "NG", "W")
    private fun percent(mark: String) = mark.removeSuffix("%").toBigDecimalOrNull()
        ?.takeIf { it >= BigDecimal.ZERO && it <= BigDecimal("100") }

    private fun points(mark: String): Int? {
        if (mark in setOf("FNE", "TM")) return 0
        val number = percent(mark)
        return if (number == null) scale.find { it.letter == mark }?.tenths
            else scale.first { number >= it.minimum.toBigDecimal() }.tenths
    }

    fun validMark(mark: String) = mark in unweighted || points(mark) != null

    fun calculateGpa(records: List<Grade>): BigDecimal? {
        val attempts = records.filter { !it.pending && points(it.mark) != null }
            .groupBy { it.code.uppercase().filterNot(Char::isWhitespace) }
        if (attempts.isEmpty()) return null
        var credits = BigDecimal.ZERO
        var weighted = BigDecimal.ZERO
        for (group in attempts.values) {
            val best = group.maxWith(compareBy<Grade> { points(it.mark)!! }
                .thenBy { percent(it.mark) ?: BigDecimal.ZERO })
            credits += best.credits
            weighted += best.credits * BigDecimal.valueOf(points(best.mark)!!.toLong(), 1)
        }
        return weighted.divide(credits, 2, RoundingMode.HALF_UP)
    }

    fun standing(gpa: BigDecimal, degree: Boolean): String = when {
        gpa >= BigDecimal("3.90") -> "High Honours Standing"
        gpa >= BigDecimal("3.60") -> "Honours Standing"
        gpa >= (if (degree) BigDecimal("2.50") else BigDecimal("2.00")) -> "Good Standing"
        else -> "Below Good Standing"
    }
}

package ca.sheridan.studenthub

import kotlin.math.min

/** Annual 2026 estimate for a single Ontario resident, one job and full-year CPP eligibility. */
class TaxCalculator {
    data class Result(
        val gross: Double, val taxable: Double, val baseCpp: Double, val enhancedCpp: Double,
        val ei: Double, val federal: Double, val ontario: Double, val premium: Double,
        val federalTuitionCredit: Double, val ontarioTuitionCredit: Double,
        val federalCarry: Double, val ontarioCarry: Double, val transferable: Double,
        val newRoom: Double
    )

    private fun progressive(income: Double, floors: List<Int>, rates: List<Double>): Double =
        floors.indices.sumOf { i ->
            val top = floors.getOrNull(i + 1)?.toDouble() ?: income
            (min(income, top) - floors[i]).coerceAtLeast(0.0) * rates[i]
        }

    fun calculate(gross: Double, tuition: Double, priorFederal: Double, priorOntario: Double,
                  rrsp: Double, classroom: Boolean): Result {
        val pensionable = (min(gross, 74600.0) - 3500).coerceAtLeast(0.0)
        val baseCpp = pensionable * 0.0495
        val enhanced = pensionable * 0.01 + (min(gross, 85000.0) - 74600).coerceAtLeast(0.0) * 0.04
        val ei = min(gross, 68900.0) * 0.0163
        val payrollCreditBase = if (classroom) 0.0 else baseCpp + ei
        val taxable = (gross - rrsp - enhanced - if (classroom) baseCpp + ei else 0.0).coerceAtLeast(0.0)
        val federalBase = progressive(taxable, listOf(0,58523,117045,181440,258482),
            listOf(.14,.205,.26,.29,.33))
        val personal = 16452 - 1623 * ((taxable - 181440) / 77042).coerceIn(0.0, 1.0)
        val beforeTuition = (federalBase - .14 * (personal + min(gross,1501.0) + payrollCreditBase)).coerceAtLeast(0.0)
        val used = min(priorFederal + tuition, beforeTuition / .14)
        val usedCurrent = (used - priorFederal).coerceAtLeast(0.0)
        val transferable = (min(5000.0, tuition) - usedCurrent).coerceAtLeast(0.0)
        val ontarioBase = progressive(taxable, listOf(0,53891,107785,150000,220000),
            listOf(.0505,.0915,.1116,.1216,.1316))
        val beforeLegacy = (ontarioBase - .0505 * (12989 + payrollCreditBase)).coerceAtLeast(0.0)
        val legacyUsed = min(priorOntario, beforeLegacy / .0505)
        val basic = (beforeLegacy - legacyUsed * .0505).coerceAtLeast(0.0)
        val withSurtax = basic + .20 * (basic - 5818).coerceAtLeast(0.0) + .36 * (basic - 7446).coerceAtLeast(0.0)
        val reduction = (600 - withSurtax).coerceIn(0.0, withSurtax)
        val lift = (min(875.0, gross * .0505) - .05 * (taxable - 32500).coerceAtLeast(0.0)).coerceAtLeast(0.0)
        val premium = when {
            taxable <= 36000 -> ((taxable - 20000) * .06).coerceIn(0.0,300.0)
            taxable <= 48000 -> 300 + min(150.0,(taxable - 36000) * .06)
            taxable <= 72000 -> 450 + min(150.0,(taxable - 48000) * .25)
            taxable <= 200000 -> 600 + min(150.0,(taxable - 72000) * .25)
            else -> 750 + min(150.0,(taxable - 200000) * .25)
        }
        return Result(gross, taxable, baseCpp, enhanced, ei, (beforeTuition - used * .14).coerceAtLeast(0.0),
            (withSurtax - reduction - lift).coerceAtLeast(0.0) + premium, premium,
            used * .14, legacyUsed * .0505, (priorFederal + tuition - used).coerceAtLeast(0.0),
            (priorOntario - legacyUsed).coerceAtLeast(0.0), transferable, min(35390.0, gross * .18))
    }
}

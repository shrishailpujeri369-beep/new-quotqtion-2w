package com.example.util

import kotlin.math.pow

data class EmiCalculationResult(
    val monthlyEmi: Double,
    val totalPayable: Double,
    val totalInterest: Double,
    val isValid: Boolean
)

object EmiCalculator {
    /**
     * Standard reducing-balance EMI formula:
     * EMI = P * r * (1 + r)^n / ((1 + r)^n - 1)
     */
    fun calculateReducingBalanceEmi(
        loanAmount: Double,
        annualInterestRatePercent: Double,
        tenureMonths: Int
    ): EmiCalculationResult {
        if (loanAmount <= 0.0 || tenureMonths <= 0 || annualInterestRatePercent < 0.0) {
            return EmiCalculationResult(0.0, 0.0, 0.0, isValid = false)
        }
        if (annualInterestRatePercent == 0.0) {
            val emi = loanAmount / tenureMonths
            return EmiCalculationResult(
                monthlyEmi = emi,
                totalPayable = loanAmount,
                totalInterest = 0.0,
                isValid = true
            )
        }
        val monthlyRate = annualInterestRatePercent / 12.0 / 100.0
        val factor = (1.0 + monthlyRate).pow(tenureMonths.toDouble())
        val emi = (loanAmount * monthlyRate * factor) / (factor - 1.0)
        val totalPayable = emi * tenureMonths
        val totalInterest = (totalPayable - loanAmount).coerceAtLeast(0.0)
        return EmiCalculationResult(
            monthlyEmi = emi,
            totalPayable = totalPayable,
            totalInterest = totalInterest,
            isValid = !emi.isNaN() && !emi.isInfinite()
        )
    }
}

package com.example.mahilashaktiunnati

import com.example.mahilashaktiunnati.data.LoanEntity
import com.example.mahilashaktiunnati.data.LoanRepaymentEntity
import com.example.mahilashaktiunnati.data.LoanWithRepayments
import com.example.mahilashaktiunnati.data.simpleInterest
import com.example.mahilashaktiunnati.data.totalDue
import com.example.mahilashaktiunnati.data.totalRepaid
import org.junit.Assert.assertEquals
import org.junit.Test

class FinanceLogicTest {
    @Test
    fun simpleInterestAndRepaymentsAreCalculatedFromLoanData() {
        val oneYearAgo = 1_700_000_000_000L
        val now = oneYearAgo + 365L * 86_400_000L
        val loan = LoanWithRepayments(
            loan = LoanEntity(
                id = 1,
                memberId = 1,
                principal = 10_000.0,
                annualInterestRate = 12.0,
                purpose = "Tailoring machine",
                startDate = oneYearAgo
            ),
            repayments = listOf(
                LoanRepaymentEntity(loanId = 1, amount = 2_000.0),
                LoanRepaymentEntity(loanId = 1, amount = 1_500.0)
            )
        )

        assertEquals(1_200.0, loan.simpleInterest(now), 0.01)
        assertEquals(11_200.0, loan.totalDue(now), 0.01)
        assertEquals(3_500.0, loan.totalRepaid(), 0.01)
    }
}

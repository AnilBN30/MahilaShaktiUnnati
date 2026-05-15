package com.example.mahilashaktiunnati.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

class ShgRepository(private val database: AppDatabase) {
    private val dao = database.shgDao()
    private val money = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    private val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)

    fun observeMembersWithSavings(): Flow<List<MemberWithSavings>> = dao.observeMembersWithSavings()
    fun observeMembers(): Flow<List<MemberEntity>> = dao.observeMembers()
    fun observeLoans(): Flow<List<LoanWithRepayments>> = dao.observeLoansWithRepayments()
    fun observeActiveLoans(): Flow<List<LoanWithRepayments>> = dao.observeLoansByStatus(LOAN_ACTIVE)

    suspend fun addMember(name: String, phone: String, village: String, photoUri: String?) {
        require(name.isNotBlank()) { "Member name is required" }
        dao.insertMember(
            MemberEntity(
                name = name.trim(),
                phone = phone.trim(),
                village = village.trim(),
                photoUri = photoUri
            )
        )
    }

    suspend fun addSavings(memberId: Long, weekLabel: String, amount: Double, paid: Boolean) {
        require(memberId > 0) { "Select a member" }
        require(weekLabel.isNotBlank()) { "Week label is required" }
        require(amount >= 0) { "Amount cannot be negative" }
        dao.insertSavings(
            SavingsEntryEntity(
                memberId = memberId,
                weekLabel = weekLabel.trim(),
                amount = amount,
                status = if (paid) SAVINGS_PAID else SAVINGS_PENDING
            )
        )
    }

    suspend fun createLoan(memberId: Long, principal: Double, rate: Double, purpose: String) {
        require(memberId > 0) { "Select a member" }
        require(principal > 0) { "Loan amount must be greater than zero" }
        require(rate >= 0) { "Interest rate cannot be negative" }
        database.withTransaction {
            if (dao.activeLoanCount(memberId) > 0) {
                throw IllegalStateException("This member already has an active loan")
            }
            dao.insertLoan(
                LoanEntity(
                    memberId = memberId,
                    principal = principal,
                    annualInterestRate = rate,
                    purpose = purpose.trim().ifBlank { "Group loan" }
                )
            )
        }
    }

    suspend fun addRepayment(loanId: Long, amount: Double) {
        require(loanId > 0) { "Select a loan" }
        require(amount > 0) { "Repayment must be greater than zero" }
        database.withTransaction {
            dao.insertRepayment(LoanRepaymentEntity(loanId = loanId, amount = amount))
            val loan = dao.loanWithRepayments(loanId) ?: return@withTransaction
            if (loan.totalRepaid() >= loan.totalDue()) {
                dao.updateLoanStatus(loanId, LOAN_CLOSED)
            }
        }
    }

    fun paidSavingsTotal(members: List<MemberWithSavings>): Double {
        return members.sumOf { member ->
            member.savings.filter { it.status == SAVINGS_PAID }.sumOf { it.amount }
        }
    }

    fun exportSummary(members: List<MemberWithSavings>, loans: List<LoanWithRepayments>): String {
        val totalSavings = paidSavingsTotal(members)
        val activeLoans = loans.filter { it.loan.status == LOAN_ACTIVE }
        val outstanding = activeLoans.sumOf { max(0.0, it.totalDue() - it.totalRepaid()) }

        return buildString {
            appendLine("Mahila-Shakti Unnati SHG Summary")
            appendLine("Date: ${dateFormat.format(Date())}")
            appendLine("Members: ${members.size}")
            appendLine("Total paid savings: ${money.format(totalSavings)}")
            appendLine("Active loans: ${activeLoans.size}")
            appendLine("Outstanding loan balance: ${money.format(outstanding)}")
            appendLine()
            appendLine("Member details:")
            members.forEach { item ->
                val paid = item.savings.count { it.status == SAVINGS_PAID }
                val pending = item.savings.count { it.status == SAVINGS_PENDING }
                val amount = item.savings.filter { it.status == SAVINGS_PAID }.sumOf { it.amount }
                appendLine("- ${item.member.name}: paid weeks $paid, pending weeks $pending, savings ${money.format(amount)}")
            }
        }.trim()
    }
}

fun LoanWithRepayments.simpleInterest(now: Long = System.currentTimeMillis()): Double {
    val days = max(1.0, (now - loan.startDate).toDouble() / 86_400_000.0)
    return loan.principal * (loan.annualInterestRate / 100.0) * (days / 365.0)
}

fun LoanWithRepayments.totalRepaid(): Double = repayments.sumOf { it.amount }

fun LoanWithRepayments.totalDue(now: Long = System.currentTimeMillis()): Double {
    return loan.principal + simpleInterest(now)
}

package com.example.mahilashaktiunnati.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ShgDao {
    @Transaction
    @Query("SELECT * FROM members ORDER BY name COLLATE NOCASE")
    fun observeMembersWithSavings(): Flow<List<MemberWithSavings>>

    @Query("SELECT * FROM members ORDER BY name COLLATE NOCASE")
    fun observeMembers(): Flow<List<MemberEntity>>

    @Transaction
    @Query("SELECT * FROM loans ORDER BY startDate DESC")
    fun observeLoansWithRepayments(): Flow<List<LoanWithRepayments>>

    @Transaction
    @Query("SELECT * FROM loans WHERE status = :status ORDER BY startDate DESC")
    fun observeLoansByStatus(status: String): Flow<List<LoanWithRepayments>>

    @Insert
    suspend fun insertMember(member: MemberEntity): Long

    @Insert
    suspend fun insertSavings(entry: SavingsEntryEntity): Long

    @Insert
    suspend fun insertLoan(loan: LoanEntity): Long

    @Insert
    suspend fun insertRepayment(repayment: LoanRepaymentEntity): Long

    @Query("SELECT COUNT(*) FROM loans WHERE memberId = :memberId AND status = :status")
    suspend fun activeLoanCount(memberId: Long, status: String = LOAN_ACTIVE): Int

    @Transaction
    @Query("SELECT * FROM loans WHERE id = :loanId LIMIT 1")
    suspend fun loanWithRepayments(loanId: Long): LoanWithRepayments?

    @Query("UPDATE loans SET status = :status WHERE id = :loanId")
    suspend fun updateLoanStatus(loanId: Long, status: String)

    @Query("SELECT * FROM members WHERE id = :memberId LIMIT 1")
    suspend fun memberById(memberId: Long): MemberEntity?
}

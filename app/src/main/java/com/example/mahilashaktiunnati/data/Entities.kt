package com.example.mahilashaktiunnati.data

import androidx.room.Embedded
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

const val SAVINGS_PAID = "PAID"
const val SAVINGS_PENDING = "PENDING"
const val LOAN_ACTIVE = "ACTIVE"
const val LOAN_CLOSED = "CLOSED"

@Entity(tableName = "members")
data class MemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String,
    val village: String,
    val photoUri: String? = null,
    @ColumnInfo(defaultValue = "0") val literacyScore: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "savings_entries",
    foreignKeys = [
        ForeignKey(
            entity = MemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("memberId")]
)
data class SavingsEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val memberId: Long,
    val weekLabel: String,
    val amount: Double,
    val status: String,
    val recordedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "loans",
    foreignKeys = [
        ForeignKey(
            entity = MemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("memberId")]
)
data class LoanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val memberId: Long,
    val principal: Double,
    val annualInterestRate: Double,
    val purpose: String,
    val status: String = LOAN_ACTIVE,
    val startDate: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "loan_repayments",
    foreignKeys = [
        ForeignKey(
            entity = LoanEntity::class,
            parentColumns = ["id"],
            childColumns = ["loanId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("loanId")]
)
data class LoanRepaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val loanId: Long,
    val amount: Double,
    val paidAt: Long = System.currentTimeMillis()
)

data class MemberWithSavings(
    @Embedded val member: MemberEntity,
    @Relation(parentColumn = "id", entityColumn = "memberId")
    val savings: List<SavingsEntryEntity>
)

data class LoanWithRepayments(
    @Embedded val loan: LoanEntity,
    @Relation(parentColumn = "id", entityColumn = "loanId")
    val repayments: List<LoanRepaymentEntity>
)

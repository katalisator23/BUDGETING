package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FsAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val kind: String = "KAS",
    val openingBalance: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "",
    val txType: String = "EXPENSE",
    val amount: Long = 0L,
    val category: String = "Lainnya",
    val note: String = "",
    val accountId: String = "",
    val toAccountId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsGoal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val target: Long = 0L,
    val saved: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsDebt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val balance: Long = 0L,
    val monthlyDue: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

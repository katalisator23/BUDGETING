package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.AccountEntity
import com.example.data.model.AppSettingsEntity
import com.example.data.model.AssetEntity
import com.example.data.model.AttachmentEntity
import com.example.data.model.AuditEventEntity
import com.example.data.model.BeneficiaryVaultEntity
import com.example.data.model.BudgetAllocationEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryRuleEntity
import com.example.data.model.DebtEntity
import com.example.data.model.DebtScheduleEntity
import com.example.data.model.FxRateEntity
import com.example.data.model.GoalEntity
import com.example.data.model.JournalEntryEntity
import com.example.data.model.JournalLineEntity
import com.example.data.model.NetWorthSnapshotEntity
import com.example.data.model.PriceSnapshotEntity
import com.example.data.model.RecurringRuleEntity

@Database(
    entities = [
        AccountEntity::class,
        CategoryEntity::class,
        JournalEntryEntity::class,
        JournalLineEntity::class,
        DebtEntity::class,
        DebtScheduleEntity::class,
        AssetEntity::class,
        PriceSnapshotEntity::class,
        GoalEntity::class,
        RecurringRuleEntity::class,
        AttachmentEntity::class,
        NetWorthSnapshotEntity::class,
        FxRateEntity::class,
        BudgetAllocationEntity::class,
        CategoryRuleEntity::class,
        BeneficiaryVaultEntity::class,
        AppSettingsEntity::class,
        AuditEventEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun ledgerDao(): LedgerDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "neracaku_ledger.db"
                ).fallbackToDestructiveMigration(true).build().also { instance = it }
            }
        }
    }
}

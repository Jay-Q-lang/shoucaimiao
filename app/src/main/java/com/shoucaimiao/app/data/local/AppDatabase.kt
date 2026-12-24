package com.shoucaimiao.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [SubscriptionEntity::class, PaymentRecordEntity::class],
    version = 3,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun subscriptionDao(): SubscriptionDao
    abstract fun paymentRecordDao(): PaymentRecordDao

    companion object {
        private const val DB_NAME = "shoucaimiao.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE subscriptions ADD COLUMN startDate TEXT")
                db.execSQL("UPDATE subscriptions SET category = '影视娱乐' WHERE category = '影音娱乐'")
            }
        }

        internal val MIGRATION_2_3_STATEMENTS: List<String> = listOf(
            "ALTER TABLE subscriptions ADD COLUMN pendingConfirmDueDate TEXT",
            "CREATE TABLE IF NOT EXISTS `payment_records` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `subscriptionId` INTEGER, `subscriptionName` TEXT NOT NULL, `category` TEXT NOT NULL, `currency` TEXT NOT NULL, `paidAmountCents` INTEGER NOT NULL, `exchangeRateToCny` TEXT NOT NULL, `paidCnyCents` INTEGER NOT NULL, `billingDueDate` TEXT, `paidDate` TEXT NOT NULL, `source` TEXT NOT NULL, `note` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)",
            "CREATE INDEX IF NOT EXISTS `index_payment_records_paidDate` ON `payment_records` (`paidDate`)",
            "CREATE INDEX IF NOT EXISTS `index_payment_records_subscriptionId` ON `payment_records` (`subscriptionId`)"
        )

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                MIGRATION_2_3_STATEMENTS.forEach(db::execSQL)
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

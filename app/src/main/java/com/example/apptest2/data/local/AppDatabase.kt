package com.example.apptest2.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.apptest2.data.local.dao.ShoppingItemDao
import com.example.apptest2.data.model.ShoppingItem

/**
 * Room database definition for local shopping item storage (`apptest2_db`).
 * Schema migrations (`MIGRATION_2_3`, `MIGRATION_3_4`, `MIGRATION_4_5`) are registered in
 * `di/NetworkModule.kt` so upgrades preserve existing user items.
 */
@Database(
    entities = [ShoppingItem::class],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun shoppingItemDao(): ShoppingItemDao
}

package com.example.apptest2.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.apptest2.data.local.dao.ShoppingItemDao
import com.example.apptest2.data.model.ShoppingItem

@Database(
    entities = [ShoppingItem::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun shoppingItemDao(): ShoppingItemDao
}

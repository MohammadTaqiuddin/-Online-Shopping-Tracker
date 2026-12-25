package com.example.apptest2.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "shopping_items")
data class ShoppingItem(
    @PrimaryKey val id: String,
    val name: String,
    val price: Double?,
    val source: String?,       // e.g. "Amazon", "Flipkart"
    val description: String? = null,
    val storeLocationLat: Double? = null,
    val storeLocationLng: Double? = null,
    val storeAddress: String? = null,
    val thumbnailUrl: String? = null,
    val productUrl: String? = null
)
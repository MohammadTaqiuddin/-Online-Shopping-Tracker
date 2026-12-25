package com.example.apptest2.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Core shopping item model shared across Room persistence, [ShoppingRepository], ViewModels, and UI.
 *
 * Fields such as [immersivePageToken] and [serpProductId] are persisted so items added from
 * Google Shopping can still lazily resolve direct retailer URLs from the List tab.
 */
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
    val productUrl: String? = null,
    val immersivePageToken: String? = null,
    val serpProductId: String? = null
)
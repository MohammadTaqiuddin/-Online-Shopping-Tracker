package com.example.apptest2.data.remote.dto

import com.google.gson.annotations.SerializedName

data class SerpSearchResponse(
    @SerializedName("shopping_results")
    val shoppingResults: List<SerpProductDto> = emptyList()
)

data class SerpProductDto(
    @SerializedName("product_id") val productId: String? = null,
    @SerializedName("position") val position: Int? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("price") val price: String? = null,
    @SerializedName("link") val link: String? = null,
    @SerializedName("product_link") val productLink: String? = null,
    @SerializedName("source") val source: String? = null,
    @SerializedName("thumbnail") val thumbnail: String? = null,
    @SerializedName("product_rating") val rating: Double? = null,
    @SerializedName("product_rating_total") val ratingCount: Int? = null,
    @SerializedName("store_name") val storeName: String? = null
)
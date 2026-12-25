package com.example.apptest2.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * DTOs for SerpAPI JSON responses (`google_shopping`, `google_immersive_product`,
 * `google_product`, `amazon`, and `flipkart`). Mapped into `ShoppingItem` by `ShoppingRepository`.
 */
data class SerpSearchResponse(
    @SerializedName("shopping_results")
    val shoppingResults: List<SerpProductDto> = emptyList()
)

data class SerpProductDto(
    @SerializedName("product_id") val productId: String? = null,
    @SerializedName("position") val position: Int? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("price") val price: String? = null,
    @SerializedName("direct_link") val directLink: String? = null,
    @SerializedName("link") val link: String? = null,
    @SerializedName("tracking_link") val trackingLink: String? = null,
    @SerializedName("product_link") val productLink: String? = null,
    @SerializedName("immersive_product_page_token") val immersiveProductPageToken: String? = null,
    @SerializedName("serpapi_immersive_product_api") val serpapiImmersiveProductApi: String? = null,
    @SerializedName("source") val source: String? = null,
    @SerializedName("thumbnail") val thumbnail: String? = null,
    @SerializedName("product_rating") val rating: Double? = null,
    @SerializedName("product_rating_total") val ratingCount: Int? = null,
    @SerializedName("store_name") val storeName: String? = null
)

data class SerpImmersiveProductResponse(
    @SerializedName("product_results") val productResults: SerpImmersiveProductResults? = null
)

data class SerpImmersiveProductResults(
    @SerializedName("title") val title: String? = null,
    @SerializedName("stores") val stores: List<SerpImmersiveStoreDto> = emptyList()
)

data class SerpImmersiveStoreDto(
    @SerializedName("name") val name: String? = null,
    @SerializedName("direct_link") val directLink: String? = null,
    @SerializedName("link") val link: String? = null,
    @SerializedName("price") val price: String? = null,
    @SerializedName("extracted_price") val extractedPrice: Double? = null
)

data class SerpGoogleProductResponse(
    @SerializedName("sellers_results") val sellersResults: SerpSellersResults? = null
)

data class SerpSellersResults(
    @SerializedName("online_sellers") val onlineSellers: List<SerpOnlineSellerDto> = emptyList()
)

data class SerpOnlineSellerDto(
    @SerializedName("name") val name: String? = null,
    @SerializedName("direct_link") val directLink: String? = null,
    @SerializedName("link") val link: String? = null,
    @SerializedName("base_price") val basePrice: String? = null,
    @SerializedName("total_price") val totalPrice: String? = null
)

data class SerpAmazonResponse(
    @SerializedName("organic_results") val organicResults: List<SerpAmazonProductDto> = emptyList()
)

data class SerpAmazonProductDto(
    @SerializedName("position") val position: Int? = null,
    @SerializedName("asin") val asin: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("link_clean") val linkClean: String? = null,
    @SerializedName("link") val link: String? = null,
    @SerializedName("thumbnail") val thumbnail: String? = null,
    @SerializedName("price") val price: String? = null,
    @SerializedName("extracted_price") val extractedPrice: Double? = null,
    @SerializedName("rating") val rating: Double? = null,
    @SerializedName("reviews") val reviews: Int? = null
)

data class SerpFlipkartResponse(
    @SerializedName("organic_results") val organicResults: List<SerpFlipkartProductDto> = emptyList()
)

data class SerpFlipkartProductDto(
    @SerializedName("position") val position: Int? = null,
    @SerializedName("product_id") val productId: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("link") val link: String? = null,
    @SerializedName("thumbnail") val thumbnail: String? = null,
    @SerializedName("price") val price: String? = null,
    @SerializedName("extracted_price") val extractedPrice: Double? = null,
    @SerializedName("rating") val rating: Double? = null,
    @SerializedName("reviews_count") val reviewsCount: Int? = null,
    @SerializedName("reviews") val reviews: Int? = null
)
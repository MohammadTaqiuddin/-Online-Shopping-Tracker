package com.example.apptest2.data.remote


import com.example.apptest2.data.remote.dto.SerpAmazonResponse
import com.example.apptest2.data.remote.dto.SerpFlipkartResponse
import com.example.apptest2.data.remote.dto.SerpGoogleProductResponse
import com.example.apptest2.data.remote.dto.SerpImmersiveProductResponse
import com.example.apptest2.data.remote.dto.SerpSearchResponse
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Retrofit interface for SerpAPI product searches and direct merchant link lookups.
 * Uses native Flipkart and Amazon.in engines alongside Google Shopping for direct product URLs.
 */
interface PriceApiService {

    @GET("search.json")
    suspend fun searchProducts(
        @Query("engine") engine: String = "google_shopping",
        @Query("q") query: String,
        @Query("api_key") apiKey: String,
        @Query("gl") gl: String = "in",  // Country code for India
        @Query("hl") hl: String = "en",  // Language preference
        @Query("google_domain") googleDomain: String = "google.co.in",
        @Query("direct_link") directLink: Boolean = true
    ): SerpSearchResponse

    @GET("search.json")
    suspend fun searchAmazon(
        @Query("engine") engine: String = "amazon",
        @Query("amazon_domain") amazonDomain: String = "amazon.in",
        @Query("k") query: String,
        @Query("api_key") apiKey: String
    ): SerpAmazonResponse

    @GET("search.json")
    suspend fun searchFlipkart(
        @Query("engine") engine: String = "flipkart",
        @Query("q") query: String,
        @Query("api_key") apiKey: String
    ): SerpFlipkartResponse

    @GET("search.json")
    suspend fun getImmersiveProduct(
        @Query("engine") engine: String = "google_immersive_product",
        @Query("page_token") pageToken: String,
        @Query("api_key") apiKey: String,
        @Query("gl") gl: String = "in",
        @Query("hl") hl: String = "en",
        @Query("more_stores") moreStores: Boolean = true
    ): SerpImmersiveProductResponse

    @GET("search.json")
    suspend fun getGoogleProduct(
        @Query("engine") engine: String = "google_product",
        @Query("product_id") productId: String,
        @Query("api_key") apiKey: String,
        @Query("gl") gl: String = "in",
        @Query("hl") hl: String = "en",
        @Query("offers") offers: Boolean = true,
        @Query("direct_link") directLink: Boolean = true
    ): SerpGoogleProductResponse
}

package com.example.apptest2.data.remote


import com.example.apptest2.data.remote.dto.SerpSearchResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface PriceApiService {

    @GET("search.json")
    suspend fun searchProducts(
        @Query("engine") engine: String = "google_shopping",
        @Query("q") query: String,
        @Query("api_key") apiKey: String,
        @Query("gl") gl: String = "in",  // 🌍 Country code for India
        @Query("hl") hl: String = "en",  // 🌐 Language preference
        @Query("google_domain") googleDomain: String = "google.co.in" // 🧭 Optional but recommended
    ): SerpSearchResponse
}

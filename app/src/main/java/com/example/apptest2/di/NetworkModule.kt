package com.example.apptest2.di

import android.content.Context
import androidx.room.Room
import com.example.apptest2.data.local.AppDatabase
import com.example.apptest2.data.local.dao.ShoppingItemDao
import com.example.apptest2.data.remote.PriceApiService
import com.example.apptest2.data.repository.ShoppingRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private const val BASE_URL = "https://serpapi.com/" // Replace with your real base url

    @Provides
    @Singleton
    fun provideRetrofit(): Retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(OkHttpClient.Builder().build())
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    @Provides
    @Singleton
    fun providePriceApiService(retrofit: Retrofit): PriceApiService =
        retrofit.create(PriceApiService::class.java)

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "apptest2_db")
            .fallbackToDestructiveMigration(false)
            .build()
    @Provides
    fun provideShoppingItemDao(db: AppDatabase): ShoppingItemDao = db.shoppingItemDao()

    @Provides
    @Singleton
    fun provideShoppingRepository(
        dao: ShoppingItemDao,
        apiService: PriceApiService
    ): ShoppingRepository = ShoppingRepository(dao, apiService)
}
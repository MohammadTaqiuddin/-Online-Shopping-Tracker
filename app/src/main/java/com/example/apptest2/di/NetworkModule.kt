package com.example.apptest2.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.apptest2.data.local.AppDatabase
import com.example.apptest2.data.local.BudgetStorage
import com.example.apptest2.data.local.SharedPreferencesBudgetStorage
import com.example.apptest2.data.local.dao.ShoppingItemDao
import com.example.apptest2.data.remote.GeocodingApiService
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

    private const val BASE_URL = "https://serpapi.com/"
    private const val GEOCODING_BASE_URL = "https://maps.googleapis.com/"

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder().build()

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient): Retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    @Provides
    @Singleton
    fun providePriceApiService(retrofit: Retrofit): PriceApiService =
        retrofit.create(PriceApiService::class.java)

    @Provides
    @Singleton
    fun provideGeocodingApiService(okHttpClient: OkHttpClient): GeocodingApiService =
        Retrofit.Builder()
            .baseUrl(GEOCODING_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GeocodingApiService::class.java)

    private val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE shopping_items ADD COLUMN thumbnailUrl TEXT")
            db.execSQL("ALTER TABLE shopping_items ADD COLUMN productUrl TEXT")
        }
    }

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "apptest2_db")
            .addMigrations(MIGRATION_2_3)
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

    @Provides
    @Singleton
    fun provideBudgetStorage(@ApplicationContext context: Context): BudgetStorage =
        SharedPreferencesBudgetStorage(context)
}
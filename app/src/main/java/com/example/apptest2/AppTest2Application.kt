package com.example.apptest2

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber

/**
 * Application entry point that initializes Hilt dependency injection before any Activity starts
 * and enables Timber debug logging in debug builds only.
 */
@HiltAndroidApp
class AppTest2Application : Application() {
    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }
    }
}
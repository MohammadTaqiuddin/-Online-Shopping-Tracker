# Online Shopping Tracker

An Android app built with Kotlin and Jetpack Compose to search products across online stores, manage a shopping list with pinned store locations, and track spending against an INR budget.

## Screenshots

<!-- Add 3 screenshots in docs/screenshots/ and uncomment -->
<!--
| List | Search | Budget |
| :---: | :---: | :---: |
| ![List](docs/screenshots/list.png) | ![Search](docs/screenshots/search.png) | ![Budget](docs/screenshots/budget.png) |
-->

## Features

- **Multi-Store Product Search:** Searches **Flipkart**, **Amazon.in**, and **Google Shopping** in parallel via SerpAPI, with filter chips (`All`, `Flipkart`, `Amazon`, `More Stores`) and product thumbnails.
- **Direct Store Links:** Opens the retailer's product page directly (routing into installed shopping apps like Flipkart or Amazon via Android App Links when available).
- **Shopping List Management:** Add items manually or from search, edit name/price/store/product URL, and remove items. Persisted locally with Room.
- **Store Location Tagging:** Pin a physical store location on Google Maps and convert coordinates into a street address via Google Geocoding API.
- **INR Budget Tracker:** Persistent budget with a dynamic progress bar (green `< 75%`, amber `75%–100%`, red `> 100%`), remaining/over-budget delta, and spending alerts.

## Tech Stack

- **UI:** Kotlin, Jetpack Compose, Material 3, Navigation Compose
- **Architecture:** MVVM + Repository
- **DI:** Hilt
- **Persistence:** Room (SQLite, version 5 with migrations) & SharedPreferences
- **Networking:** Retrofit, Gson, OkHttp
- **Async:** Kotlin Coroutines & Flow / StateFlow
- **Maps:** Google Maps Compose & Play Services Maps
- **Testing:** JUnit & `kotlinx-coroutines-test`

## Getting Started

### Prerequisites
- Android Studio (latest stable)
- JDK 21 (configured via Gradle toolchain)
- API keys from:
  - [Google Cloud Console](https://console.cloud.google.com/) (Maps SDK for Android + Geocoding API)
  - [SerpAPI](https://serpapi.com/)

### Configuration
Add your keys to `local.properties` in the project root (this file is git-ignored):

```properties
MAPS_API_KEY=your_maps_sdk_key
GEOCODING_API_KEY=your_geocoding_api_key
SERP_API_KEY=your_serpapi_key
```

### Build & Run
- Open the project in Android Studio, let Gradle sync, and run on an emulator or physical device (`minSdk 24`).
- Or from the terminal:
  ```bash
  ./gradlew assembleDebug
  ./gradlew testDebugUnitTest
  ./gradlew lintDebug
  ```

> **Note:** Searching with the **All** filter chip sends 3 SerpAPI requests (`flipkart`, `amazon`, `google_shopping`). Choosing a specific store chip sends 1 request.

## Documentation

- [Architecture Guide](docs/architecture.md)
- [Learning Guide](docs/LEARNING_GUIDE.md)
- [Glossary](docs/GLOSSARY.md)

## About

Built by Mohammad Taqiuddin as a Diploma in Computer Science project to learn Kotlin, Jetpack Compose, and modern Android architecture.

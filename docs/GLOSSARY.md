# Project Glossary

Plain-English meanings for the Android and project terms you will see in this codebase.

---

### App & Project Terms

- **`AppTest2`** — The original Gradle project and package name (`com.example.apptest2`) used by Online Shopping Tracker.
- **`BudgetStorage`** — An interface that hides how the INR budget is saved. Right now, `SharedPreferencesBudgetStorage` is the implementation that stores it on the device.
- **`SearchStoreFilter`** — The enum (`ALL`, `FLIPKART`, `AMAZON`, `OTHER_STORES`) powering the filter chips on the Search screen.
- **Interleaving** — Alternating native Flipkart and Amazon results (`Flipkart #1, Amazon #1, Flipkart #2, Amazon #2...`) at the top of search results when **All** is selected.
- **SerpAPI** — The online search API (`https://serpapi.com/`) this app calls to fetch Flipkart, Amazon.in, and Google Shopping results.
- **Google Immersive Product API** — A SerpAPI endpoint (`google_immersive_product`) used as a follow-up lookup when Google Shopping doesn't include a direct store link.
- **Google Product API** — A second SerpAPI fallback (`google_product`) that fetches online sellers for a product ID when needed.

### Android & Kotlin Terms Used Here

- **Android App Links** — Normal `https://` links that Android automatically opens inside an installed app (like Flipkart or Amazon) instead of the browser.
- **`BuildConfig`** — A class generated at build time containing flags and values like `DEBUG`, `SERP_API_KEY`, and `GEOCODING_API_KEY`.
- **Composable (`@Composable`)** — A Kotlin function that draws part of the screen using Jetpack Compose.
- **Coroutine / `suspend`** — Kotlin's way of running slow work (API calls, database queries) in the background without freezing the screen.
- **DAO (Data Access Object)** — `ShoppingItemDao`, the interface where Room SQL queries live.
- **Dependency Injection (Hilt)** — A setup where Hilt creates shared objects once (`NetworkModule`) and passes them automatically to ViewModels and classes that ask for them (`@Inject`).
- **DTO (Data Transfer Object)** — Simple data classes matching raw JSON returned by an API before being converted into `ShoppingItem`.
- **`Flow` & `StateFlow`** — Streams of data that push updates automatically. Room emits `Flow`; ViewModels expose `StateFlow` for Compose screens to watch.
- **`kapt`** — A build tool that lets Hilt and Room generate boilerplate code behind the scenes when you compile.
- **`local.properties`** — A private, git-ignored file on your computer that stores your API keys so they never get pushed to Git.
- **Migration (`MIGRATION_X_Y`)** — A short SQL step telling Room how to upgrade an old database table without erasing saved items.
- **MVVM** — Model–View–ViewModel: a pattern that keeps screens focused on display, ViewModels focused on state, and repositories focused on data.
- **Recomposition** — Compose automatically redrawing the parts of the screen whose watched state changed.
- **Repository** — `ShoppingRepository`, the middleman that coordinates Room and SerpAPI so ViewModels stay simple.
- **Retrofit** — A library that turns Kotlin interfaces (`PriceApiService`, `GeocodingApiService`) into real HTTP requests and parses JSON with Gson.
- **Reverse Geocoding** — Turning a map pin's latitude and longitude into a readable street address.
- **Timber** — A lightweight logging helper enabled in debug builds so logs show up cleanly in Logcat.
- **`viewModelScope`** — A coroutine scope tied to a ViewModel; pending work cancels automatically when that ViewModel goes away.

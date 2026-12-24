# Architecture

## Overview

**Online Shopping Tracker** (root Gradle project `AppTest2`, display name `Expense Tracker`) is a single-module Android application (`:app`, package `com.example.apptest2`) built with **Kotlin** and **Jetpack Compose (Material 3)**. It follows an **MVVM + Repository** architecture using **Hilt** for dependency injection, **Room** for local persistence, **Retrofit + Gson** for network calls, and **Navigation Compose** for top-level routing.

### Build Configuration
| Setting | Value |
| --- | --- |
| Gradle module | `:app` (single module) |
| AGP / Kotlin | `8.13.2` / `2.2.0` |
| `minSdk` / `targetSdk` / `compileSdk` | `24` / `36` / `36` |
| Java / JVM target | `11` (`kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_11) } }`) |
| Gradle daemon JVM | Toolchain `JETBRAINS` version `21` (`gradle/gradle-daemon-jvm.properties`, Foojay resolver `0.10.0` in `settings.gradle.kts`) |
| Annotation processing | `kapt` (used by Hilt and Room) |
| Build features | `buildConfig = true` |
| API key config | `MAPS_API_KEY` (`manifestPlaceholders`), `GEOCODING_API_KEY` & `SERP_API_KEY` (`BuildConfig`), loaded from `local.properties` |
| Repositories | Google, Maven Central, JitPack (`settings.gradle.kts`) |

---

## Architecture Layers & Patterns

- **UI Framework:** Jetpack Compose with Material 3 (`composeBom = 2025.07.00`).
  - `MainActivity` (`@AndroidEntryPoint`) wraps content in `AppTest2Theme` and hosts a Material 3 `Scaffold` with a `BottomBar` and `NavGraph`.
- **Architecture Pattern:** MVVM with a single Repository for shopping data.
  - No separate domain/use-case layer exists; the Room entity `ShoppingItem` is used directly across data, ViewModel, and UI layers.
- **Dependency Injection:** Hilt (`2.57`)
  - `AppTest2Application` is annotated with `@HiltAndroidApp` and plants `Timber.DebugTree()` on debug builds.
  - `NetworkModule` (`@InstallIn(SingletonComponent::class)`) provides a shared `OkHttpClient`, SerpAPI `Retrofit`, `PriceApiService`, `GeocodingApiService`, `AppDatabase`, `ShoppingItemDao`, and `ShoppingRepository`.
  - Both `ShoppingViewModel` and `LocationViewModel` are annotated with `@HiltViewModel`.
- **Navigation:** Single-activity Navigation Compose (`navigation-compose`).
  - Sealed class `Screen` defines 3 destinations:
    - `Screen.ShoppingList` (`"shopping_list"`, label `"List"`, `Icons.AutoMirrored.Filled.List`) — start destination
    - `Screen.Search` (`"search"`, label `"Search"`)
    - `Screen.Budget` (`"budget"`, label `"Budget"`)
  - `BottomBar` navigates between tabs with `popUpTo(startDestinationId) { saveState = true }`, `launchSingleTop = true`, and `restoreState = true`.
  - `LocationSelectionScreen` is **not** registered in `NavGraph`; it is rendered conditionally inside `ShoppingListScreen` when `selectedItemForAddress != null`.
- **State Management:** Kotlin `MutableStateFlow` / `StateFlow` in ViewModels, collected in Compose via `collectAsState()`.
  - `ShoppingViewModel` holds `shoppingItems`, `searchResults`, `isLoading`, `errorMessage`, and `budget` (default `50_000.0` INR), and derives `totalPrice` and `budgetAlertMessage` (thresholds at 40%, 60%, 75%, and >100%) using `map` / `combine` with `stateIn(viewModelScope, SharingStarted.Eagerly, ...)`.
  - `LocationViewModel` holds `currentLocation`, `address`, `isLoading`, and `errorMessage`, clearing stale address/error state on new requests and via `clearAddressState()`.
  - Local ephemeral UI state (dialogs, text inputs, `hasSearched`, `selectedItemForAddress`, map marker position, `confirmClicked`) uses `remember { mutableStateOf(...) }`.
  - Each screen obtains `ShoppingViewModel` via `hiltViewModel()`, scoping it to that screen's `NavBackStackEntry`. Database-backed `shoppingItems` stay synchronized across screens via Room's reactive `Flow`, whereas in-memory `budget` state is local to each ViewModel instance and is not persisted.

---

## Package & Directory Responsibilities

Source root: `app/src/main/java/com/example/apptest2/`

| Package / File | Responsibility |
| --- | --- |
| `AppTest2Application.kt` | Hilt application entry point (`@HiltAndroidApp`); plants `Timber.DebugTree()` in debug builds. |
| `MainActivity.kt` | Single launcher activity (`@AndroidEntryPoint`); applies `AppTest2Theme`, `Scaffold`, `BottomBar`, and `NavGraph`. |
| `di/NetworkModule.kt` | Hilt singleton module providing `OkHttpClient`, SerpAPI `Retrofit`, `PriceApiService`, `GeocodingApiService`, Room `AppDatabase`, `ShoppingItemDao`, and `ShoppingRepository`. |
| `di/RetrofitClient.kt` | Legacy standalone Retrofit factory object for Google Geocoding API (no longer used by `LocationViewModel`). |
| `data/model/ShoppingItem.kt` | Room `@Entity(tableName = "shopping_items")` used as both persistence and UI model (optional `price`, `source`, `description`, `storeLocationLat`, `storeLocationLng`, `storeAddress`). |
| `data/local/AppDatabase.kt` | Room database definition (`version = 2`, `exportSchema = false`, DB name `"apptest2_db"`, `fallbackToDestructiveMigration(false)`). |
| `data/local/dao/ShoppingItemDao.kt` | DAO providing `getAllItems(): Flow<List<ShoppingItem>>` (ordered by `name ASC`), `insert` (`REPLACE`), `update`, and `delete`. |
| `data/remote/PriceApiService.kt` | Retrofit interface for SerpAPI Google Shopping search (`GET search.json`, defaulting to `gl=in`, `hl=en`, `google_domain=google.co.in`). |
| `data/remote/GeoCodingApiService.kt` | Retrofit interface (`GeocodingApiService`) for Google Geocoding API (`GET maps/api/geocode/json`). |
| `data/remote/dto/` | Network DTOs: `SerpSearchResponse` / `SerpProductDto` (includes `product_id`, `link`, `product_link`, `price`, `rating`, `store_name`), `GeocodingResponse` / `GeocodingResult`, `LocationData`, and `ProductDto` (unused). |
| `data/repository/ShoppingRepository.kt` | Mediates between `ShoppingItemDao` and `PriceApiService`; reads `BuildConfig.SERP_API_KEY`; maps `SerpProductDto` via `mapSerpResults()` (unique ID deduplication preferring `productId` → `link` → `productLink` → composite fallback) and `parsePrice()`. |
| `viewmodel/ShoppingViewModel.kt` | Manages shopping list observation, product search, CRUD operations with error handling, in-memory budget, total price, and budget alert messages. |
| `viewmodel/LocationViewModel.kt` | `@HiltViewModel` injecting `GeocodingApiService`; reads `BuildConfig.GEOCODING_API_KEY`, validates `result.status == "OK"`, manages geocoding state, and provides `clearAddressState()`. |
| `ui/navigation/` | `Screen.kt` (routes/labels/icons), `BottomBar.kt` (Material 3 navigation bar), `NavGraph.kt` (`NavHost` mapping routes to screens). |
| `ui/components/ShoppingItemRow.kt` | Reusable card composable displaying item name, formatted price, source, optional address, and action callbacks (add, remove, pick address). |
| `ui/screens/shoppinglist/` | `ShoppingListScreen.kt` (saved items list, manual add dialog with decimal keyboard, triggers location picker) and `LocationSelectionScreen.kt` (Google Map picker with reverse geocoding). |
| `ui/screens/search/SearchScreen.kt` | Product search input, loading/error/empty-result display, results list, and add-to-list action. |
| `ui/screens/budget/BudgetScreen.kt` | INR budget input (synced via `LaunchedEffect`), progress indicator, itemized list with shortened names, total spending card, and threshold alert banner. |
| `ui/theme/` | `Color.kt`, `Type.kt`, and `Theme.kt` (`AppTest2Theme`, applied in `MainActivity`). |
| `app/src/test/.../ShoppingRepositoryTest.kt` | JUnit unit tests covering `ShoppingRepository.mapSerpResults` ID deduplication/precedence and `parsePrice`. |

---

## Application Data Flow

### 1. Saved Shopping List (Room → UI)
```mermaid
flowchart LR
    Room["AppDatabase / ShoppingItemDao"] -->|Flow&lt;List&lt;ShoppingItem&gt;&gt;| Repo["ShoppingRepository"]
    Repo --> VM["ShoppingViewModel"]
    VM -->|StateFlow| SL["ShoppingListScreen"]
    VM -->|StateFlow + totalPrice/alerts| BS["BudgetScreen"]
```
- `ShoppingViewModel.init` collects `repository.getShoppingItems()` and updates `_shoppingItems`.
- Manual additions (`ShoppingListScreen`), search additions (`SearchScreen`), removals, and address updates write to Room via `ShoppingRepository` (with `try`/`catch` error reporting) and automatically re-emit to all collectors.

### 2. Product Search (SerpAPI → UI → Room)
```mermaid
flowchart LR
    SS["SearchScreen"] -->|searchProducts(query)| VM["ShoppingViewModel"]
    VM --> Repo["ShoppingRepository"]
    Repo -->|GET search.json| API["PriceApiService (SerpAPI)"]
    API -->|SerpSearchResponse| Repo
    Repo -->|mapSerpResults -> List&lt;ShoppingItem&gt;| VM
    VM -->|searchResults StateFlow| SS
    SS -->|onAddClick -> addItem| Repo
    Repo -->|insert| Room["Room (shopping_items)"]
```

### 3. Store Location Selection (Google Maps & Geocoding → Room)
```mermaid
flowchart LR
    SL["ShoppingListScreen"] -->|selectedItemForAddress != null| LS["LocationSelectionScreen"]
    LS -->|fetchAddress(lat,lng)| LVM["LocationViewModel"]
    LVM -->|GeocodingApiService (Hilt)| GEO["Google Geocoding API"]
    GEO -->|status == OK, formatted_address| LVM
    LVM -->|address StateFlow| LS
    LS -->|onLocationConfirmed| SL
    SL -->|updateItemAddress| SVM["ShoppingViewModel"]
    SVM --> Repo["ShoppingRepository"]
    Repo -->|update| Room["Room (shopping_items)"]
```

---

## Key Dependencies (`gradle/libs.versions.toml` & `app/build.gradle.kts`)

| Category | Library | Version | Status in inspected code |
| --- | --- | --- | --- |
| UI & Navigation | Compose BOM (`ui`, `material3`, `foundation`) | `2025.07.00` | Active |
| UI & Navigation | `navigation-compose` | `2.9.3` | Active |
| DI | `hilt-android` / `hilt-android-compiler` | `2.57` | Active |
| DI | `hilt-navigation-compose` | `1.2.0` | Active |
| Persistence | `room-runtime`, `room-ktx`, `room-compiler` | `2.7.2` | Active |
| Networking | `retrofit`, `converter-gson` | `3.0.0` | Active |
| Async | `kotlinx-coroutines-android` | `1.10.2` | Active |
| Maps | `maps-compose` / `play-services-maps` | `4.1.1` / `19.2.0` | Active |
| Logging | `timber` | `5.0.1` | Planted in `AppTest2Application` (debug) |
| Testing | `junit` | `4.13.2` | Active (`ShoppingRepositoryTest`, `ExampleUnitTest`) |
| Permissions | `accompanist-permissions` | `0.37.3` | Declared; unused in inspected Kotlin files |
| Location | `play-services-location` | `21.3.0` | Declared; unused in inspected Kotlin files |
| Background | `work-runtime-ktx` | `2.10.3` | Declared; unused in inspected Kotlin files |
| Charts | `MPAndroidChart` (JitPack) | `v3.1.0` | Declared; unused in inspected Kotlin files |

---

## Notes & Known Gaps for Future Tasks

- **Wrong `BuildConfig` import in `AppTest2Application.kt`:** Imports `androidx.viewbinding.BuildConfig` instead of `com.example.apptest2.BuildConfig`.
- **API keys required in `local.properties`:** `MAPS_API_KEY`, `GEOCODING_API_KEY`, and `SERP_API_KEY` (all default to `""` when absent).
- **Manifest permissions:** `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `INTERNET`, `ACCESS_NETWORK_STATE`.
- **Budget persistence & sharing:** `budget` is stored only in an in-memory `MutableStateFlow` inside `ShoppingViewModel` and is not saved to Room or shared across screen-scoped ViewModel instances.
- **Database migrations:** `AppDatabase` is at `version = 2` with `fallbackToDestructiveMigration(false)` and no `Migration` objects registered.
- **Unused legacy code:** `di/RetrofitClient.kt` and `data/remote/dto/ProductDto.kt` are no longer referenced by the inspected files.
- **Annotation processor:** Both Hilt and Room still use `kapt` on Kotlin `2.2.0`.

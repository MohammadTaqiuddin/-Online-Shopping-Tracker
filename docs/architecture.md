# How Online Shopping Tracker Works

> A plain-English guide to the **Online Shopping Tracker** Android app.
> If you know basic Kotlin and Android and want to understand how the pieces fit together, start here.
>
> - Want a step-by-step reading order and debugging tips? Read [`LEARNING_GUIDE.md`](LEARNING_GUIDE.md).
> - Unsure what a word means? Check [`GLOSSARY.md`](GLOSSARY.md).

---

## 1. What This App Does

**Online Shopping Tracker** (project name `AppTest2`, package `com.example.apptest2`) helps you find products online, plan what to buy, pin physical store locations on a map, and stay within a budget in Indian Rupees (`₹`).

It has **3 tabs** at the bottom of the screen:

1. **List** — Your saved shopping list. Add items yourself or from search results, edit their details (name, price, store, or product link), remove items, pin a store location on a map, or tap **Visit Store** to open the retailer's app or website.
2. **Search** — Find products online across **Flipkart**, **Amazon.in**, and **Google Shopping**. Filter chips let you search all stores together or pick just one store.
3. **Budget** — Set your monthly or shopping budget in `₹`. A progress bar changes color as you spend (green under 75%, amber from 75% to 100%, red over 100%) and shows how much you have left or went over.

---

## 2. Tools & Libraries Used

Here is the tech stack in plain language:

- **Kotlin + Jetpack Compose (Material 3):** Builds the screens. Whenever your data changes, Compose redraws only the parts of the screen that need updating.
- **Navigation Compose:** Switches between the 3 bottom tabs inside a single `MainActivity`.
- **Hilt:** Handles dependency injection. Instead of every screen creating its own database or API client, Hilt creates them once and hands them over automatically.
- **Room:** Stores your shopping list locally in a SQLite database (`apptest2_db`) so your items stay saved after you close the app.
- **SharedPreferences (`BudgetStorage`):** Saves your budget amount (`₹50,000` by default) so it stays the same across tabs and app restarts.
- **Retrofit + Gson + OkHttp:** Talks to SerpAPI (for product search) and Google Geocoding API (for converting map pins into street addresses), turning JSON responses into Kotlin objects.
- **Coroutines + Flow:** Runs slow work (like network calls and database writes) in the background so the screen never freezes.
- **Google Maps Compose:** Shows the interactive map when you pin a store address for an item.
- **Timber:** Prints helpful debug logs in Logcat while you develop.
- **JUnit + `kotlinx-coroutines-test`:** Runs fast unit tests on your computer without needing an emulator.

### Quick Build Facts
- Single module: `:app`
- AGP `9.5.3`, Kotlin `2.2.10`, Java `11`
- Minimum Android version: API `24` (Target/Compile API `36`)
- Annotation processor: `kapt` (used by Hilt and Room)
- API keys come from `local.properties` (never hardcoded in Kotlin files):
  - `MAPS_API_KEY` → injected into `AndroidManifest.xml`
  - `GEOCODING_API_KEY` → exposed as `BuildConfig.GEOCODING_API_KEY`
  - `SERP_API_KEY` → exposed as `BuildConfig.SERP_API_KEY`

---

## 3. How the App Is Organized (MVVM)

The app uses the **MVVM + Repository** pattern. Think of it like a restaurant:

- **UI / View (`ui/` screens)** is the **dining table**. It shows information to the user and passes button taps back.
- **ViewModel (`viewmodel/`)** is the **waiter**. It holds what the screen needs to display (`StateFlow`), runs background tasks, and catches errors.
- **Repository (`ShoppingRepository`)** is the **kitchen manager**. It decides whether to talk to the local database (`Room`) or the internet (`SerpAPI`), cleans up the data, and sends back simple `ShoppingItem` objects.
- **Data Sources (`data/local/`, `data/remote/`)** are the **fridge and suppliers** (SQLite database, `SharedPreferences`, SerpAPI, and Google Geocoding).
- **Hilt (`di/NetworkModule.kt`)** is the **setup crew** that builds all the shared tools once when the app starts.

```mermaid
flowchart TD
    UI["Screens (Compose UI)"] -->|User taps / types| VM["ViewModels (ShoppingViewModel, LocationViewModel)"]
    VM -->|StateFlow updates| UI
    VM --> Repo["ShoppingRepository"]
    VM --> BS["BudgetStorage (SharedPreferences)"]
    VM --> Geo["GeocodingApiService"]
    Repo --> DAO["ShoppingItemDao (Room / SQLite)"]
    Repo --> Price["PriceApiService (SerpAPI)"]
```

**Why split things up like this?**
Each part has one clear job. You can test `ShoppingRepository`, `ShoppingViewModel`, and `LocationViewModel` on your computer using fake data—no emulator required.

---

## 4. What Happens When the App Starts

Here is the exact sequence from tapping the app icon to seeing the first screen:

```mermaid
flowchart LR
    App["AppTest2Application"] --> Hilt["Hilt starts"]
    App --> Log["Timber debug logs"]
    Hilt --> Act["MainActivity"]
    Act --> Theme["AppTest2Theme"]
    Theme --> Shell["Scaffold + BottomBar"]
    Shell --> Graph["NavGraph"]
    Graph --> First["ShoppingListScreen (List tab)"]
```

1. **`AppTest2Application.onCreate()`** runs first. It starts Hilt and turns on `Timber` debug logging (only in debug builds).
2. **`MainActivity.onCreate()`** takes over and sets up the Compose UI.
3. **`AppTest2Theme`** applies the app's dark or light colors and fonts.
4. **`Scaffold`** places the **`BottomBar`** at the bottom and leaves safe padding for the main screen area.
5. **`NavGraph`** opens the start screen, which is **`ShoppingListScreen`** (`"shopping_list"`).

---

## 5. Main Folders & Files (In Plain English)

All source code lives inside `app/src/main/java/com/example/apptest2/`.

### App Entry & Setup
- **`AppTest2Application.kt`** — Starts Hilt and Timber.
- **`MainActivity.kt`** — The single screen container for the whole app.
- **`di/NetworkModule.kt`** — Creates and shares `OkHttpClient`, Retrofit API clients, the Room database (plus migrations), `ShoppingItemDao`, `ShoppingRepository`, and `BudgetStorage`.
- **`di/RetrofitClient.kt`** — Old unused Retrofit helper from before Hilt was added.

### Data Layer (`data/`)
- **`data/model/ShoppingItem.kt`** — The main item blueprint used everywhere (database, repository, ViewModel, UI). Holds name, price, store name, description, optional map coordinates/address, thumbnail URL, product URL, and Google Shopping tokens.
- **`data/local/AppDatabase.kt`** — Defines the Room database (`apptest2_db`, currently **version 5**).
- **`data/local/dao/ShoppingItemDao.kt`** — Contains the SQL operations to read, add, update, and delete items. `getAllItems()` returns a `Flow`, so changes show up on screen automatically.
- **`data/local/BudgetStorage.kt`** — Saves and loads the user's INR budget using `SharedPreferences`.
- **`data/remote/PriceApiService.kt`** — Lists the SerpAPI endpoints for Flipkart, Amazon.in, Google Shopping, Google Immersive Product, and Google Product.
- **`data/remote/GeoCodingApiService.kt`** — Calls Google Geocoding API to turn map coordinates into a street address.
- **`data/remote/dto/`** — Raw data classes matching the JSON sent back by the APIs (`SerpSearchResponse.kt`, `GeoCodingResponse.kt`, `LocationData.kt`, and unused `ProductDto.kt`).
- **`data/repository/ShoppingRepository.kt`** — The busiest file in the data layer. It:
  - Runs Flipkart, Amazon.in, and Google Shopping searches in parallel.
  - Ranks Flipkart and Amazon first, followed by other reputed Indian retailers.
  - Cleans up duplicate IDs and unwraps Google redirect links.
  - Lazily finds direct store links so tapping **Visit Store** opens the actual store app or site instead of `google.co.in`.

### State & Logic (`viewmodel/`)
- **`ShoppingViewModel.kt`** — Manages the saved list, search results, loading spinners, error messages, store filter chips, budget alerts, and store link resolution.
- **`LocationViewModel.kt`** — Manages the selected map pin and reverse-geocoding requests.

### User Interface (`ui/`)
- **`ui/navigation/`** — `Screen.kt` (names/routes/icons of the 3 tabs), `BottomBar.kt` (the bottom bar itself), and `NavGraph.kt` (maps each route to its screen).
- **`ui/components/ShoppingItemRow.kt`** — The shared item card used on both **Search** and **List**. Also downloads/caches product thumbnails and opens store links with Android's `ACTION_VIEW` intent.
- **`ui/screens/shoppinglist/ShoppingListScreen.kt`** — Displays your saved list, the Add/Edit dialog (with optional store and product URL fields), and switches to the map picker when you tap the pin icon.
- **`ui/screens/shoppinglist/LocationSelectionScreen.kt`** — Interactive Google Map picker.
- **`ui/screens/search/SearchScreen.kt`** — Search box (works with keyboard search button or search icon), store filter chips, results list, and snackbars.
- **`ui/screens/budget/BudgetScreen.kt`** — Budget editor, color-changing progress bar with remaining/over-budget amount, item list, total card, and alert banner.
- **`ui/theme/`** — Colors (`Color.kt`), typography (`Type.kt`), and theme setup (`Theme.kt`).

### Unit Tests (`app/src/test/java/com/example/apptest2/`)
- **`ShoppingRepositoryTest.kt`** — Tests mapping, ID deduplication, seller ranking, URL unwrapping, multi-store interleaving, and partial failure handling.
- **`ShoppingViewModelTest.kt`** — Tests adding/editing/deleting items, budget alert thresholds, search errors, and blocking `google.co.in` redirects.
- **`LocationViewModelTest.kt`** — Tests location updates, missing API key handling, valid/invalid geocoding responses, and network errors.

---

## 6. How Key Features Flow Through the App

### Searching & Opening a Store Link
1. You type a product on **`SearchScreen`** and press Search.
2. **`ShoppingViewModel.searchProducts()`** turns on the loading spinner and asks **`ShoppingRepository`** to search.
3. Under the **All** chip, `ShoppingRepository` calls **Flipkart**, **Amazon.in**, and **Google Shopping** at the same time:
   - Native Flipkart and Amazon items are mixed at the top so both appear immediately.
   - Duplicate Flipkart/Amazon entries from Google Shopping are dropped.
   - If one store fails, the others still show up.
4. When you tap **Open Store** (or **Visit Store** on the List tab), **`ShoppingViewModel.resolveAndOpenStore()`**:
   - Uses the direct store URL right away if the item already has one.
   - Otherwise checks `google_immersive_product`, then `google_product`, then HTTP redirects, and finally falls back to that retailer's own search page (`flipkart.com/search?q=...`, `amazon.in/s?k=...`, etc.).
   - Never opens `google.co.in`.
   - Saves any newly discovered direct link to Room if the item is on your list.
5. **`openStoreUrl()`** fires an Android `ACTION_VIEW` intent, so installed apps like Flipkart or Amazon open directly.

### Saving, Editing & Deleting Items
1. Any change on **`ShoppingListScreen`** or **`SearchScreen`** calls `ShoppingViewModel` → `ShoppingRepository` → `ShoppingItemDao`.
2. When re-adding an item that already exists by ID, `ShoppingRepository` keeps its saved address pin, thumbnail, and store links if the new version doesn't have them.
3. Room automatically sends the updated list back to both **`ShoppingListScreen`** and **`BudgetScreen`**.

### Tracking Your Budget
1. **`BudgetStorage`** saves your budget in `SharedPreferences` (`budget_prefs`).
2. **`ShoppingViewModel.totalPrice`** adds up all item prices automatically whenever the list changes.
3. **`ShoppingViewModel.budgetAlertMessage`** updates warnings at `40%`, `60%`, `75%`, and over `100%`.
4. **`BudgetScreen`** colors the progress bar green (`< 75%`), amber (`75%–100%`), or red (`> 100%`).

### Pinning a Store Address
1. Tapping the location pin icon on a list item sets `selectedItemForAddress` in **`ShoppingListScreen`**.
2. **`ShoppingListScreen`** shows **`LocationSelectionScreen`** inline (it is not a separate navigation route).
3. Tapping the map moves the pin and clears old address results.
4. Tapping **Confirm Location** asks **`LocationViewModel.fetchAddress()`** to call Google Geocoding API.
5. Once the address arrives, `LaunchedEffect` calls `onLocationConfirmed`, saving the coordinates and address into Room.

### Database Upgrades (Room Migrations)
`AppDatabase` is at **version 5**. All migrations live in `di/NetworkModule.kt` so existing users never lose their saved items:
- `MIGRATION_2_3` — Added `thumbnailUrl` and `productUrl`.
- `MIGRATION_3_4` — Added `immersivePageToken`.
- `MIGRATION_4_5` — Added `serpProductId`.

---

## 7. Good-to-Know Details & Quirks

- **API credits on Search:** Selecting **All** runs 3 SerpAPI calls (`flipkart`, `amazon`, `google_shopping`). Picking **Flipkart**, **Amazon**, or **More Stores** runs just 1 call.
- **No navigation arguments:** All 3 bottom tabs take no route arguments. `LocationSelectionScreen` receives its initial coordinates directly from `ShoppingListScreen`.
- **Error separation:** `ShoppingViewModel` keeps `searchErrorMessage` (shown right on the Search screen) separate from `errorMessage` (shown as a snackbar or dismissible banner).
- **Leftover/unused code:** `di/RetrofitClient.kt`, `data/remote/dto/ProductDto.kt`, and Gradle dependencies `accompanist-permissions`, `play-services-location`, `work-runtime-ktx`, and `MPAndroidChart` are still in the project but unused.
- **Outdated `README.md`:** `README.md` still talks about hardcoding API keys in source files; ignore that and put keys in `local.properties`.

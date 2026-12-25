# Learning Guide — How to Read & Change This App

> This guide shows you the easiest way to explore, understand, modify, and debug **Online Shopping Tracker**.
> For the full architecture overview, read [`architecture.md`](architecture.md). For quick definitions, check [`GLOSSARY.md`](GLOSSARY.md).

---

## 1. The Best Order to Read the Code

If you want to understand the whole app without getting lost, read the files in this order:

1. **`AppTest2Application.kt`** — Very short. Shows how Hilt and debug logging start.
2. **`MainActivity.kt`** — Shows how the theme, bottom bar, and screens are put together.
3. **`ui/navigation/`** (`Screen.kt`, `BottomBar.kt`, `NavGraph.kt`) — Shows the 3 tabs and how switching works.
4. **`data/model/ShoppingItem.kt`** — The single data model that represents an item everywhere in the app.
5. **`data/local/`** (`AppDatabase.kt`, `dao/ShoppingItemDao.kt`, `BudgetStorage.kt`) — How items and your budget are saved on the phone.
6. **`data/remote/`** (`PriceApiService.kt`, `dto/SerpSearchResponse.kt`) — What API endpoints are called and what the JSON looks like.
7. **`data/repository/ShoppingRepository.kt`** — The main logic file (multi-store search, seller ranking, URL cleanup, and database merging).
8. **`di/NetworkModule.kt`** — Connects the database, APIs, repository, and budget storage together.
9. **`viewmodel/`** (`ShoppingViewModel.kt`, `LocationViewModel.kt`) — Holds the state that the screens display.
10. **`ui/screens/` & `ui/components/`** — `SearchScreen.kt`, `ShoppingListScreen.kt`, `LocationSelectionScreen.kt`, `BudgetScreen.kt`, and `ShoppingItemRow.kt`.
11. **`app/src/test/...`** — `ShoppingRepositoryTest.kt`, `ShoppingViewModelTest.kt`, and `LocationViewModelTest.kt` show clear examples of how each class is expected to behave.

---

## 2. Walkthrough: Following One Search From Tap to Screen

Let's trace what happens when you type `"laptop"` on the **Search** tab and hit Search:

1. **You type & press Search (`SearchScreen.kt`)**
   - Typing updates `searchTerm`.
   - Pressing Search on the keyboard (or tapping the search icon) calls `performSearch()`.
   - `performSearch()` hides the keyboard and calls `shoppingViewModel.searchProducts("laptop")`.

2. **The ViewModel starts the work (`ShoppingViewModel.kt`)**
   - `searchProducts()` starts a coroutine inside `viewModelScope`.
   - It sets `_isLoading.value = true` (showing the spinner) and clears old search errors.
   - It asks `repository.searchProducts()` for results.

3. **The Repository calls the APIs (`ShoppingRepository.kt` + `PriceApiService.kt`)**
   - It checks that `SERP_API_KEY` is configured.
   - If the **All** chip is selected, it runs **Flipkart**, **Amazon.in**, and **Google Shopping** in parallel using `async`.
   - It turns the raw JSON responses into `ShoppingItem` lists, puts Flipkart and Amazon results first (interleaved), and removes Google Shopping duplicates for those two stores.

4. **The UI updates automatically (`SearchScreen.kt`)**
   - The ViewModel puts the new list into `_searchResults.value` and turns off `_isLoading.value`.
   - Because `SearchScreen` watches those flows with `collectAsState()`, Compose redraws the list on its own.

5. **You tap Add (`SearchScreen.kt` → Room)**
   - `onAddClick` calls `shoppingViewModel.addItem(selected)`.
   - `ShoppingRepository.insertShoppingItem()` merges any existing location pin or store URL and saves it via `ShoppingItemDao`.
   - Room automatically notifies both **`ShoppingListScreen`** and **`BudgetScreen`**, so the item and total price update everywhere.

---

## 3. How to Trace Any Action in Android Studio

- **Button tap:** Find `onClick = { ... }` in the screen or `ShoppingItemRow.kt`.
- **Jump to logic:** Hold `Ctrl` (or `Cmd` on Mac) and click the ViewModel function name.
- **Find the data call:** Look inside `viewModelScope.launch { ... }` for `repository.<name>()` or `apiService.<name>()`.
- **See the SQL:** `Ctrl`+Click `dao.<name>()` to open `ShoppingItemDao.kt`.
- **Follow screen updates:** Look for `_something.value = ...` in the ViewModel, then find where `val something` is collected with `collectAsState()` in the screen.

---

## 4. Kotlin Concepts Used Here (With Real Examples)

- **Data classes** (`ShoppingItem`, `LocationData`, `SerpProductDto`): Store data and give you `.copy(...)` for free — super handy when editing an item without losing its ID or address pin.
- **Sealed classes** (`Screen`): Lock the list of bottom tabs to a fixed set (`ShoppingList`, `Search`, `Budget`) so you can't accidentally type a wrong route.
- **Enum classes** (`SearchStoreFilter`): Fixed options (`ALL`, `FLIPKART`, `AMAZON`, `OTHER_STORES`) with display labels for the filter chips.
- **Interfaces** (`BudgetStorage`, `ShoppingItemDao`, `PriceApiService`, `GeocodingApiService`): Let tests swap real APIs/databases with simple fake versions.
- **Lambdas / callbacks** (`onLocationConfirmed: (LocationData, String?) -> Unit`): Let a child screen report results back to its parent screen.
- **Coroutines & `suspend`** (`viewModelScope.launch`, `async`): Run slow work in the background so the app stays smooth.
- **`Flow` & `StateFlow`:** Live streams of data. When the database or ViewModel updates a value, the screen reacts automatically.
- **Null safety (`?`, `?:`, `let`):** Safely handles optional fields like `price`, `source`, or `productUrl` (for example, showing `"Price N/A"` instead of crashing).

---

## 5. Jetpack Compose Concepts Used Here

- **`@Composable`:** Functions that describe what the UI looks like right now.
- **`remember` + `mutableStateOf`:** Remembers local screen values (like text inputs, whether a dialog is open, or the selected map pin) across redraws. *(Note: this app uses `remember`, not `rememberSaveable`, so local dialog text resets if Android recreates the screen.)*
- **`collectAsState()` & recomposition:** Listens to a ViewModel `StateFlow` and redraws the UI whenever a new value arrives.
- **`LaunchedEffect`:** Runs side effects safely when a value changes — for example, showing a snackbar on error (`SearchScreen`), syncing the budget box (`BudgetScreen`), or moving the map marker and returning the geocoded address (`LocationSelectionScreen`).
- **`produceState`:** Loads product thumbnail images in the background inside `ShoppingItemRow.kt`.
- **`hiltViewModel()`:** Gives each screen its ViewModel automatically from Hilt.

---

## 6. How to Make Common Changes Safely

### Add a new tab or screen
1. Add a new entry to `Screen` in `ui/navigation/Screen.kt`.
2. Create your Composable under `ui/screens/<name>/`.
3. Register it inside `NavGraph.kt`.
4. Add it to `items` in `BottomBar.kt` if it should appear in the bottom bar.

### Add a new API call
1. Add DTO data classes under `data/remote/dto/` matching the JSON fields.
2. Add a `@GET` (or `@POST`) `suspend` method to `PriceApiService.kt` or `GeoCodingApiService.kt`.
3. Call it from `ShoppingRepository` (or a ViewModel), map it into app data, and wrap it in error handling.
4. Add a matching fake method and test in `app/src/test/`.

### Add a new column to the Room database
1. Add the new property (nullable or with a default) to `ShoppingItem.kt`.
2. Bump `version` by 1 in `AppDatabase.kt`.
3. Write a `Migration(old, new)` with `ALTER TABLE shopping_items ADD COLUMN ...` in `di/NetworkModule.kt` and pass it to `.addMigrations(...)`.
4. Update any code that maps or edits the field (`ShoppingRepository`, `ShoppingListScreen`).

### Add a new ViewModel action
1. Add any needed `_state` (`MutableStateFlow`) and public `state` (`StateFlow`).
2. Write a public function that runs work inside `viewModelScope.launch` with `try`/`catch`.
3. Wire it to the screen and add a unit test in `ShoppingViewModelTest.kt` or `LocationViewModelTest.kt`.

---

## 7. Quick Debugging Checklist

- **Screen is blank:** Check `MainActivity.kt`, `NavGraph.kt` (`startDestination`), and Logcat for `FATAL EXCEPTION`.
- **Search or geocoding fails:** Check `SERP_API_KEY` and `GEOCODING_API_KEY` in `local.properties`, then filter Logcat by `ShoppingViewModel`, `ShoppingRepository`, or `LocationViewModel`.
- **UI doesn't update:** Check that the ViewModel updates `_x.value`, the screen reads it with `collectAsState()`, and Room queries return `Flow`.
- **Wrong tab or dead button:** Check route names in `Screen.kt`, `NavGraph.kt`, and `BottomBar.kt`.
- **Crash on launch mentioning Room / schema:** Make sure `AppDatabase`'s `version` matches the migrations registered in `NetworkModule.kt`. (Because `fallbackToDestructiveMigration(false)` is set, Room will fail loudly instead of wiping user data.)
- **Store link won't open the app:** Check `ShoppingRepository.resolveDirectStoreUrl()`, `extractDirectUrl()`, and the phone's App Links setting for Flipkart/Amazon.

### Helpful Android Studio Tools
- **Logcat:** Filter by `package:com.example.apptest2` to see Timber logs and errors.
- **Database Inspector:** Open **App Inspection → Database Inspector** to view live rows in `apptest2_db`.
- **Command line check:** Run `./gradlew assembleDebug testDebugUnitTest lintDebug` to verify compilation, tests, and lint together.

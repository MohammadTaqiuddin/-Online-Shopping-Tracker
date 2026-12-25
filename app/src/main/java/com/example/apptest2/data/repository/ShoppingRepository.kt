package com.example.apptest2.data.repository

import com.example.apptest2.BuildConfig
import com.example.apptest2.data.local.dao.ShoppingItemDao
import com.example.apptest2.data.model.ShoppingItem
import com.example.apptest2.data.remote.PriceApiService
import com.example.apptest2.data.remote.dto.SerpAmazonProductDto
import com.example.apptest2.data.remote.dto.SerpFlipkartProductDto
import com.example.apptest2.data.remote.dto.SerpProductDto
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import timber.log.Timber

/** Store scope selected by the filter chips on `SearchScreen`. */
enum class SearchStoreFilter(val label: String) {
    ALL("All"),
    FLIPKART("Flipkart"),
    AMAZON("Amazon"),
    OTHER_STORES("More Stores")
}

/**
 * Single source of truth coordinating Room persistence ([ShoppingItemDao]) and SerpAPI
 * searches ([PriceApiService]).
 *
 * Handles multi-store parallel search, seller priority ranking, ID deduplication,
 * Google redirect unwrapping, and lazy resolution of direct merchant URLs.
 */
@Singleton
class ShoppingRepository private constructor(
    private val dao: ShoppingItemDao,
    private val apiService: PriceApiService,
    private val serpApiKeyProvider: () -> String
) {
    @Inject
    constructor(
        dao: ShoppingItemDao,
        apiService: PriceApiService
    ) : this(dao, apiService, { BuildConfig.SERP_API_KEY })

    internal constructor(
        dao: ShoppingItemDao,
        apiService: PriceApiService,
        serpApiKeyOverride: String
    ) : this(dao, apiService, { serpApiKeyOverride })

    private val serpApiKey: String
        get() = serpApiKeyProvider()

    fun getShoppingItems(): Flow<List<ShoppingItem>> = dao.getAllItems()

    /**
     * Inserts or replaces an item while preserving previously saved location pins and
     * store URL/token metadata when the incoming item omits them.
     */
    suspend fun insertShoppingItem(item: ShoppingItem) {
        val existing = dao.getItemById(item.id)
        val merged = if (existing != null) {
            item.copy(
                storeLocationLat = item.storeLocationLat ?: existing.storeLocationLat,
                storeLocationLng = item.storeLocationLng ?: existing.storeLocationLng,
                storeAddress = item.storeAddress ?: existing.storeAddress,
                thumbnailUrl = item.thumbnailUrl ?: existing.thumbnailUrl,
                productUrl = pickBestProductUrl(item.productUrl, existing.productUrl),
                immersivePageToken = item.immersivePageToken ?: existing.immersivePageToken,
                serpProductId = item.serpProductId ?: existing.serpProductId
            )
        } else {
            item
        }
        dao.insert(merged)
    }

    suspend fun updateShoppingItem(item: ShoppingItem) {
        dao.update(item)
    }

    suspend fun deleteShoppingItem(item: ShoppingItem) {
        dao.delete(item)
    }

    /**
     * Searches products according to [storeFilter].
     * Under [SearchStoreFilter.ALL], Flipkart, Amazon.in, and Google Shopping run concurrently
     * so native direct links are interleaved at the top and partial engine failures degrade gracefully.
     */
    suspend fun searchProducts(
        query: String,
        storeFilter: SearchStoreFilter = SearchStoreFilter.ALL
    ): List<ShoppingItem> {
        if (serpApiKey.isBlank()) {
            throw IllegalStateException("SERP_API_KEY is not configured in local.properties.")
        }

        return coroutineScope {
            when (storeFilter) {
                SearchStoreFilter.FLIPKART -> {
                    val response = apiService.searchFlipkart(query = query, apiKey = serpApiKey)
                    mapFlipkartResults(response.organicResults)
                }
                SearchStoreFilter.AMAZON -> {
                    val response = apiService.searchAmazon(query = query, apiKey = serpApiKey)
                    mapAmazonResults(response.organicResults)
                }
                SearchStoreFilter.OTHER_STORES -> {
                    val response = apiService.searchProducts(
                        query = query,
                        apiKey = serpApiKey,
                        directLink = true
                    )
                    mapSerpResults(response.shoppingResults)
                }
                SearchStoreFilter.ALL -> {
                    val flipkartDeferred = async {
                        runCatching {
                            mapFlipkartResults(
                                apiService.searchFlipkart(query = query, apiKey = serpApiKey).organicResults
                            )
                        }
                    }
                    val amazonDeferred = async {
                        runCatching {
                            mapAmazonResults(
                                apiService.searchAmazon(query = query, apiKey = serpApiKey).organicResults
                            )
                        }
                    }
                    val googleDeferred = async {
                        runCatching {
                            mapSerpResults(
                                apiService.searchProducts(
                                    query = query,
                                    apiKey = serpApiKey,
                                    directLink = true
                                ).shoppingResults
                            )
                        }
                    }

                    val flipkartResult = flipkartDeferred.await()
                    val amazonResult = amazonDeferred.await()
                    val googleResult = googleDeferred.await()

                    val errors = listOfNotNull(
                        flipkartResult.exceptionOrNull(),
                        amazonResult.exceptionOrNull(),
                        googleResult.exceptionOrNull()
                    )
                    if (errors.size == 3) {
                        throw errors.first()
                    }

                    flipkartResult.exceptionOrNull()?.let {
                        Timber.tag("ShoppingRepository").w(it, "Flipkart search failed")
                    }
                    amazonResult.exceptionOrNull()?.let {
                        Timber.tag("ShoppingRepository").w(it, "Amazon search failed")
                    }
                    googleResult.exceptionOrNull()?.let {
                        Timber.tag("ShoppingRepository").w(it, "Google Shopping search failed")
                    }

                    combineStoreSearchResults(
                        flipkartItems = flipkartResult.getOrDefault(emptyList()),
                        amazonItems = amazonResult.getOrDefault(emptyList()),
                        googleShoppingItems = googleResult.getOrDefault(emptyList())
                    )
                }
            }
        }
    }

    /**
     * Resolves a non-Google direct store URL for [item].
     * Order: existing direct URL -> `google_immersive_product` -> `google_product` ->
     * HTTP 30x redirect -> known-store search URL fallback. Persists newly resolved URLs in Room.
     */
    suspend fun resolveDirectStoreUrl(item: ShoppingItem): String? {
        val currentUrl = extractDirectUrl(item.productUrl)
        if (!currentUrl.isNullOrBlank() && !isGoogleHost(currentUrl)) {
            return currentUrl
        }

        if (serpApiKey.isNotBlank()) {
            val token = item.immersivePageToken?.takeIf { it.isNotBlank() }
            if (token != null) {
                val immersiveStores = runCatching {
                    apiService.getImmersiveProduct(
                        pageToken = token,
                        apiKey = serpApiKey,
                        gl = "in",
                        hl = "en",
                        moreStores = true
                    ).productResults?.stores.orEmpty()
                }.onFailure {
                    Timber.tag("ShoppingRepository").w(it, "google_immersive_product lookup failed")
                }.getOrDefault(emptyList())

                val resolvedImmersive = pickBestStoreOffer(
                    offers = immersiveStores.map { StoreOffer(it.name, listOf(it.directLink, it.link)) },
                    preferredSource = item.source
                )
                if (resolvedImmersive != null) {
                    val finalUrl = resolveNonGoogleUrl(resolvedImmersive.second)
                    if (finalUrl != null) {
                        persistResolvedUrl(item, finalUrl, resolvedImmersive.first.name)
                        return finalUrl
                    }
                }
            }

            val productId = item.serpProductId?.takeIf { it.isNotBlank() }
                ?: extractProductIdFromUrl(item.productUrl)
            if (productId != null) {
                val onlineSellers = runCatching {
                    apiService.getGoogleProduct(
                        productId = productId,
                        apiKey = serpApiKey,
                        gl = "in",
                        hl = "en",
                        offers = true,
                        directLink = true
                    ).sellersResults?.onlineSellers.orEmpty()
                }.onFailure {
                    Timber.tag("ShoppingRepository").w(it, "google_product lookup failed")
                }.getOrDefault(emptyList())

                val resolvedSeller = pickBestStoreOffer(
                    offers = onlineSellers.map { StoreOffer(it.name, listOf(it.directLink, it.link)) },
                    preferredSource = item.source
                )
                if (resolvedSeller != null) {
                    val finalUrl = resolveNonGoogleUrl(resolvedSeller.second)
                    if (finalUrl != null) {
                        persistResolvedUrl(item, finalUrl, resolvedSeller.first.name)
                        return finalUrl
                    }
                }
            }
        }

        if (!currentUrl.isNullOrBlank() && isGoogleRedirectUrl(currentUrl)) {
            val redirected = followRedirectIfGoogleRedirect(currentUrl)
            if (!redirected.isNullOrBlank() && !isGoogleHost(redirected)) {
                persistResolvedUrl(item, redirected, item.source)
                return redirected
            }
        }

        return buildKnownStoreUrl(item.source, item.name)
    }

    private suspend fun persistResolvedUrl(
        item: ShoppingItem,
        resolvedUrl: String,
        resolvedSource: String?
    ) {
        val existing = dao.getItemById(item.id) ?: return
        dao.update(
            existing.copy(
                productUrl = resolvedUrl,
                source = existing.source?.takeIf { it.isNotBlank() } ?: resolvedSource
            )
        )
    }

    private suspend fun resolveNonGoogleUrl(candidateUrl: String): String? {
        val unwrapped = extractDirectUrl(candidateUrl) ?: return null
        if (!isGoogleHost(unwrapped)) return unwrapped
        if (isGoogleRedirectUrl(unwrapped)) {
            val redirected = followRedirectIfGoogleRedirect(unwrapped)
            if (!redirected.isNullOrBlank() && !isGoogleHost(redirected)) {
                return redirected
            }
        }
        return null
    }

    private suspend fun followRedirectIfGoogleRedirect(rawUrl: String): String? = withContext(Dispatchers.IO) {
        var current = rawUrl
        repeat(3) {
            if (!isGoogleHost(current)) return@withContext current
            val next = runCatching {
                val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    requestMethod = "GET"
                    connectTimeout = 4000
                    readTimeout = 4000
                    setRequestProperty("User-Agent", "Mozilla/5.0")
                }
                try {
                    val code = conn.responseCode
                    if (code in 300..399) {
                        conn.getHeaderField("Location")
                    } else {
                        null
                    }
                } finally {
                    conn.disconnect()
                }
            }.getOrNull() ?: return@withContext null

            val resolved = runCatching { URI(current).resolve(next).toString() }.getOrDefault(next)
            current = extractDirectUrl(resolved) ?: resolved
        }
        current.takeIf { !isGoogleHost(it) }
    }

    internal data class StoreOffer(
        val name: String?,
        val candidateUrls: List<String?>
    )

    companion object {
        private val PRICE_REGEX = Regex("""\d[\d,]*(?:\.\d+)?""")
        private val GOOGLE_HOST_REGEX = Regex("""(^|\.)(google\.[a-z.]+|googleadservices\.com)$""")
        private val SHOPPING_PRODUCT_ID_REGEX = Regex("""/shopping/product/(\d+)""")
        private val HOST_FALLBACK_REGEX = Regex("""^https?://([^/?#:]+)(?::\d+)?""", RegexOption.IGNORE_CASE)
        private val PATH_FALLBACK_REGEX = Regex("""^https?://[^/?#]+(/[^?#]*)""", RegexOption.IGNORE_CASE)
        private val QUERY_FALLBACK_REGEX = Regex("""\?([^#]+)""")

        private val TOP_PRIORITY_SELLERS = listOf(
            "amazon",
            "flipkart"
        )

        private val REPUTED_SELLERS = listOf(
            "croma",
            "reliance digital",
            "reliancedigital",
            "tata cliq",
            "tatacliq",
            "vijay sales",
            "vijaysales",
            "jiomart",
            "myntra",
            "ajio",
            "nykaa",
            "apple",
            "samsung",
            "oneplus",
            "xiaomi",
            "mi.com",
            "dell",
            "hp",
            "lenovo",
            "asus",
            "boat",
            "decathlon",
            "ikea",
            "snapdeal",
            "shoppers stop",
            "shoppersstop",
            "firstcry",
            "lenskart",
            "pepperfry",
            "urban ladder",
            "bigbasket",
            "blinkit",
            "zepto",
            "cashify"
        )

        internal fun mapAmazonResults(results: List<SerpAmazonProductDto>): List<ShoppingItem> {
            val usedIds = mutableSetOf<String>()
            return results.mapIndexedNotNull { index, product ->
                val title = product.title?.takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
                val rawLink = product.linkClean?.takeIf { it.isNotBlank() }
                    ?: product.link?.takeIf { it.isNotBlank() }
                val directUrl = normalizeStoreRelativeUrl(rawLink, "https://www.amazon.in")
                val baseId = product.asin?.takeIf { it.isNotBlank() }?.let { "amazon_$it" }
                    ?: directUrl?.let { "amazon_$it" }
                    ?: "amazon_${title}_${product.position ?: index}"

                ShoppingItem(
                    id = ensureUniqueId(baseId, usedIds),
                    name = title,
                    price = product.extractedPrice ?: parsePrice(product.price),
                    source = "Amazon.in",
                    description = "Rating: ${product.rating ?: "N/A"} (${product.reviews ?: 0} reviews)",
                    thumbnailUrl = product.thumbnail?.takeIf { it.isNotBlank() },
                    productUrl = directUrl
                )
            }
        }

        internal fun mapFlipkartResults(results: List<SerpFlipkartProductDto>): List<ShoppingItem> {
            val usedIds = mutableSetOf<String>()
            return results.mapIndexedNotNull { index, product ->
                val title = product.title?.takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
                val directUrl = normalizeStoreRelativeUrl(product.link, "https://www.flipkart.com")
                val baseId = product.productId?.takeIf { it.isNotBlank() }?.let { "flipkart_$it" }
                    ?: directUrl?.let { "flipkart_$it" }
                    ?: "flipkart_${title}_${product.position ?: index}"

                val reviews = product.reviewsCount ?: product.reviews ?: 0
                ShoppingItem(
                    id = ensureUniqueId(baseId, usedIds),
                    name = title,
                    price = product.extractedPrice ?: parsePrice(product.price),
                    source = "Flipkart",
                    description = "Rating: ${product.rating ?: "N/A"} ($reviews reviews)",
                    thumbnailUrl = product.thumbnail?.takeIf { it.isNotBlank() },
                    productUrl = directUrl
                )
            }
        }

        internal fun combineStoreSearchResults(
            flipkartItems: List<ShoppingItem>,
            amazonItems: List<ShoppingItem>,
            googleShoppingItems: List<ShoppingItem>
        ): List<ShoppingItem> {
            val primary = mutableListOf<ShoppingItem>()
            val maxSize = maxOf(flipkartItems.size, amazonItems.size)
            for (i in 0 until maxSize) {
                if (i < flipkartItems.size) primary.add(flipkartItems[i])
                if (i < amazonItems.size) primary.add(amazonItems[i])
            }

            // Exclude Amazon/Flipkart duplicates from Google Shopping when native store results exist
            val hasNativeFlipkart = flipkartItems.isNotEmpty()
            val hasNativeAmazon = amazonItems.isNotEmpty()
            val otherStores = googleShoppingItems.filter { item ->
                val rank = sellerPriorityRank(item.source, item.productUrl)
                if (rank != 0) return@filter true
                val sourceLower = item.source.orEmpty().lowercase()
                val hostLower = extractHost(item.productUrl).orEmpty()
                val isFlipkart = sourceLower.contains("flipkart") || hostLower.contains("flipkart")
                val isAmazon = sourceLower.contains("amazon") || hostLower.contains("amazon")
                !(isFlipkart && hasNativeFlipkart) && !(isAmazon && hasNativeAmazon)
            }

            val seenIds = mutableSetOf<String>()
            return (primary + otherStores).map { item ->
                if (seenIds.add(item.id)) item else item.copy(id = ensureUniqueId(item.id, seenIds))
            }
        }

        private fun normalizeStoreRelativeUrl(url: String?, baseOrigin: String): String? {
            val trimmed = url?.trim()?.takeIf { it.isNotBlank() } ?: return null
            return if (trimmed.startsWith("/")) "$baseOrigin$trimmed" else trimmed
        }

        private fun ensureUniqueId(baseId: String, usedIds: MutableSet<String>): String {
            var uniqueId = baseId
            var suffix = 2
            while (!usedIds.add(uniqueId)) {
                uniqueId = "${baseId}_$suffix"
                suffix++
            }
            return uniqueId
        }

        internal fun mapSerpResults(serpResults: List<SerpProductDto>): List<ShoppingItem> {
            val usedIds = mutableSetOf<String>()

            val mapped = serpResults.mapIndexedNotNull { index, product ->
                val title = product.title?.takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
                val store = product.storeName ?: product.source

                val baseId = product.productId?.takeIf { it.isNotBlank() }
                    ?: product.link?.takeIf { it.isNotBlank() }
                    ?: product.productLink?.takeIf { it.isNotBlank() }
                    ?: "${title}_${store.orEmpty()}_${product.price.orEmpty()}_${product.position ?: index}"

                val uniqueId = ensureUniqueId(baseId, usedIds)

                val bestUrl = pickBestProductUrl(
                    product.directLink,
                    product.link,
                    product.trackingLink,
                    product.productLink
                )

                val token = product.immersiveProductPageToken?.takeIf { it.isNotBlank() }
                    ?: product.serpapiImmersiveProductApi?.let { apiUrl ->
                        runCatching { URI(apiUrl).rawQuery }.getOrNull()
                            ?.let { extractQueryParam(it, setOf("page_token")) }
                    }

                val serpProductId = product.productId?.takeIf { it.isNotBlank() }
                    ?: extractProductIdFromUrl(product.productLink)

                ShoppingItem(
                    id = uniqueId,
                    name = title,
                    price = parsePrice(product.price),
                    source = store,
                    description = "Rating: ${product.rating ?: "N/A"} (${product.ratingCount ?: 0} reviews)",
                    thumbnailUrl = product.thumbnail?.takeIf { it.isNotBlank() },
                    productUrl = bestUrl,
                    immersivePageToken = token,
                    serpProductId = serpProductId
                )
            }

            return mapped
                .withIndex()
                .sortedWith(
                    compareBy<IndexedValue<ShoppingItem>>(
                        { sellerPriorityRank(it.value.source, it.value.productUrl) },
                        { it.index }
                    )
                )
                .map { it.value }
        }

        internal fun sellerPriorityRank(storeName: String?, productUrl: String?): Int {
            val storeLower = storeName.orEmpty().lowercase()
            val hostLower = extractHost(productUrl).orEmpty()

            if (TOP_PRIORITY_SELLERS.any { matchesSeller(storeLower, hostLower, it) }) {
                return 0
            }
            if (REPUTED_SELLERS.any { matchesSeller(storeLower, hostLower, it) }) {
                return 1
            }
            return 2
        }

        private fun matchesSeller(storeLower: String, hostLower: String, keyword: String): Boolean =
            storeLower.contains(keyword) || hostLower.contains(keyword.replace(" ", ""))

        internal fun pickBestProductUrl(vararg candidates: String?): String? {
            val unwrapped = candidates.mapNotNull { extractDirectUrl(it) }
            return unwrapped.firstOrNull { !isGoogleHost(it) } ?: unwrapped.firstOrNull()
        }

        internal fun extractDirectUrl(rawUrl: String?, depth: Int = 0): String? {
            val trimmed = rawUrl?.trim()?.takeIf { it.isNotBlank() } ?: return null
            val host = extractHost(trimmed).orEmpty()
            val path = extractPath(trimmed).orEmpty()
            if (depth < 2 && GOOGLE_HOST_REGEX.containsMatchIn(host) &&
                (path.startsWith("/url") || path.contains("/aclk") || path.startsWith("/goto"))
            ) {
                val query = extractRawQuery(trimmed)
                val target = extractQueryParam(query, setOf("url", "q", "adurl", "u", "dest", "redir"))
                if (!target.isNullOrBlank() && (target.startsWith("http://", true) || target.startsWith("https://", true))) {
                    return extractDirectUrl(target, depth + 1)
                }
            }
            return trimmed
        }

        internal fun isGoogleHost(url: String?): Boolean {
            val host = extractHost(url) ?: return false
            return GOOGLE_HOST_REGEX.containsMatchIn(host)
        }

        private fun isGoogleRedirectUrl(url: String?): Boolean {
            val host = extractHost(url).orEmpty()
            val path = extractPath(url).orEmpty()
            return GOOGLE_HOST_REGEX.containsMatchIn(host) &&
                (path.startsWith("/url") || path.contains("/aclk") || path.startsWith("/goto"))
        }

        private fun extractHost(url: String?): String? {
            val trimmed = url?.trim()?.takeIf { it.isNotBlank() } ?: return null
            val uriHost = runCatching { URI(trimmed).host?.lowercase() }.getOrNull()
            if (!uriHost.isNullOrBlank()) return uriHost
            return HOST_FALLBACK_REGEX.find(trimmed)?.groupValues?.getOrNull(1)?.lowercase()
        }

        private fun extractPath(url: String?): String? {
            val trimmed = url?.trim()?.takeIf { it.isNotBlank() } ?: return null
            val uriPath = runCatching { URI(trimmed).rawPath }.getOrNull()
            if (uriPath != null) return uriPath
            return PATH_FALLBACK_REGEX.find(trimmed)?.groupValues?.getOrNull(1)
        }

        private fun extractRawQuery(url: String?): String? {
            val trimmed = url?.trim()?.takeIf { it.isNotBlank() } ?: return null
            val uriQuery = runCatching { URI(trimmed).rawQuery }.getOrNull()
            if (uriQuery != null) return uriQuery
            return QUERY_FALLBACK_REGEX.find(trimmed)?.groupValues?.getOrNull(1)
        }

        private fun extractProductIdFromUrl(url: String?): String? {
            if (url.isNullOrBlank()) return null
            return SHOPPING_PRODUCT_ID_REGEX.find(url)?.groupValues?.getOrNull(1)
        }

        private fun extractQueryParam(rawQuery: String?, keys: Set<String>): String? {
            if (rawQuery.isNullOrBlank()) return null
            for (pair in rawQuery.split("&")) {
                val idx = pair.indexOf('=')
                if (idx <= 0) continue
                val key = pair.substring(0, idx)
                if (key in keys) {
                    val rawValue = pair.substring(idx + 1)
                    val decoded = runCatching { URLDecoder.decode(rawValue, "UTF-8") }.getOrNull()
                    if (!decoded.isNullOrBlank()) return decoded
                }
            }
            return null
        }

        internal fun pickBestStoreOffer(
            offers: List<StoreOffer>,
            preferredSource: String?
        ): Pair<StoreOffer, String>? {
            val candidates = offers.mapNotNull { offer ->
                val unwrapped = offer.candidateUrls.mapNotNull { extractDirectUrl(it) }
                val best = unwrapped.firstOrNull { !isGoogleHost(it) }
                    ?: unwrapped.firstOrNull { isGoogleRedirectUrl(it) }
                    ?: return@mapNotNull null
                offer to best
            }
            if (candidates.isEmpty()) return null

            val sourceLower = preferredSource?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
            if (sourceLower != null) {
                val exactMatch = candidates.firstOrNull { (offer, _) ->
                    val nameLower = offer.name.orEmpty().lowercase()
                    nameLower.isNotBlank() &&
                        (nameLower.contains(sourceLower) || sourceLower.contains(nameLower))
                }
                if (exactMatch != null) return exactMatch
            }

            return candidates
                .withIndex()
                .minWithOrNull(
                    compareBy<IndexedValue<Pair<StoreOffer, String>>>(
                        { if (isGoogleHost(it.value.second)) 1 else 0 },
                        { sellerPriorityRank(it.value.first.name, it.value.second) },
                        { it.index }
                    )
                )
                ?.value
        }

        internal fun buildKnownStoreUrl(source: String?, itemName: String): String? {
            val store = source?.trim()?.lowercase()?.takeIf { it.isNotBlank() } ?: return null
            val cleanQuery = itemName.trim().takeIf { it.isNotBlank() } ?: return null
            val encoded = URLEncoder.encode(cleanQuery, "UTF-8")

            return when {
                store.contains("flipkart") -> "https://www.flipkart.com/search?q=$encoded"
                store.contains("amazon") -> "https://www.amazon.in/s?k=$encoded"
                store.contains("croma") -> "https://www.croma.com/searchB?q=$encoded%3Arelevance"
                store.contains("reliance") -> "https://www.reliancedigital.in/search?q=$encoded"
                store.contains("tata cliq") || store.contains("tatacliq") ->
                    "https://www.tatacliq.com/search/?searchCategory=all&text=$encoded"
                store.contains("vijay sales") || store.contains("vijaysales") ->
                    "https://www.vijaysales.com/search/$encoded"
                store.contains("jiomart") -> "https://www.jiomart.com/search/$encoded"
                store.contains("myntra") -> "https://www.myntra.com/${cleanQuery.replace(" ", "-")}"
                store.contains("ajio") -> "https://www.ajio.com/search/?text=$encoded"
                store.contains("nykaa") -> "https://www.nykaa.com/search/result/?q=$encoded"
                store.contains("snapdeal") -> "https://www.snapdeal.com/search?keyword=$encoded"
                store.contains("cashify") -> "https://www.cashify.in/search?q=$encoded"
                store.contains("bigbasket") -> "https://www.bigbasket.com/ps/?q=$encoded"
                store.contains("lenskart") -> "https://www.lenskart.com/search?q=$encoded"
                store.contains("pepperfry") -> "https://www.pepperfry.com/site_product/search?q=$encoded"
                store.contains("decathlon") -> "https://www.decathlon.in/search?query=$encoded"
                store.contains("ikea") -> "https://www.ikea.com/in/en/search/?q=$encoded"
                else -> null
            }
        }

        internal fun parsePrice(priceStr: String?): Double? {
            if (priceStr.isNullOrBlank()) return null
            val match = PRICE_REGEX.find(priceStr)?.value ?: return null
            return match.replace(",", "").toDoubleOrNull()
        }
    }
}

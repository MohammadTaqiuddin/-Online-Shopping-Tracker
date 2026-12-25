package com.example.apptest2.ui.components

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.apptest2.data.model.ShoppingItem
import com.example.apptest2.data.repository.ShoppingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.text.NumberFormat

private object ThumbnailCache {
    private val cache = object : LruCache<String, ImageBitmap>(40) {}

    fun get(url: String): ImageBitmap? = cache.get(url)

    fun put(url: String, bitmap: ImageBitmap) {
        cache.put(url, bitmap)
    }
}

/**
 * Reusable card rendering a [ShoppingItem] on both Search (`onAddClick`) and List (`onRemoveClick`).
 * Lazily loads product thumbnails and routes store taps through [openStoreUrl] or [onOpenStoreClick].
 */
@Composable
fun ShoppingItemRow(
    item: ShoppingItem,
    currencyFormatter: NumberFormat,
    onAddClick: ((ShoppingItem) -> Unit)? = null,
    onEditClick: (() -> Unit)? = null,
    onRemoveClick: (() -> Unit)? = null,
    onAddressClick: (() -> Unit)? = null,
    onOpenStoreClick: (() -> Unit)? = null,
    isResolvingStore: Boolean = false,
) {
    val context = LocalContext.current
    val hasStoreLink = !item.productUrl.isNullOrBlank() ||
        !item.immersivePageToken.isNullOrBlank() ||
        !item.serpProductId.isNullOrBlank() ||
        ShoppingRepository.buildKnownStoreUrl(item.source, item.name) != null
    val triggerOpenStore = {
        when {
            onOpenStoreClick != null -> onOpenStoreClick()
            !item.productUrl.isNullOrBlank() -> openStoreUrl(context, item.productUrl)
        }
    }
    val cardModifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 4.dp)
        .let { base ->
            if (onEditClick != null) base.clickable(onClick = onEditClick) else base
        }

    Card(
        modifier = cardModifier,
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (!item.thumbnailUrl.isNullOrBlank()) {
                    ProductThumbnail(
                        url = item.thumbnailUrl,
                        contentDescription = item.name
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(text = item.name, style = MaterialTheme.typography.titleMedium)
                    val priceText = item.price?.let { currencyFormatter.format(it) } ?: "Price N/A"
                    val sourceText = item.source?.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""
                    Text(
                        text = "$priceText$sourceText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onAddClick != null) {
                        if (hasStoreLink) {
                            IconButton(
                                onClick = triggerOpenStore,
                                enabled = !isResolvingStore
                            ) {
                                if (isResolvingStore) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = "Open Store Page"
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Button(onClick = { onAddClick(item) }) {
                            Text("Add")
                        }
                    }
                }
            }

            item.storeAddress?.let { address ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Address: $address",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (onRemoveClick != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasStoreLink) {
                        TextButton(
                            onClick = triggerOpenStore,
                            enabled = !isResolvingStore,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            if (isResolvingStore) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Visit Store")
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onEditClick != null) {
                            IconButton(onClick = onEditClick) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit Item")
                            }
                        }
                        if (onAddressClick != null) {
                            IconButton(onClick = onAddressClick) {
                                Icon(Icons.Default.Place, contentDescription = "Add Address")
                            }
                        }
                        IconButton(onClick = onRemoveClick) {
                            Icon(Icons.Filled.Delete, contentDescription = "Remove Item")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Launches [rawUrl] with `ACTION_VIEW` so Android App Links open installed shopping apps
 * (such as Flipkart or Amazon) directly, falling back to the browser if not installed.
 */
fun openStoreUrl(context: Context, rawUrl: String) {
    val normalized = normalizeUrl(rawUrl)
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(intent)
    }
}

private fun normalizeUrl(url: String): String {
    val trimmed = url.trim()
    return if (trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true)
    ) {
        trimmed
    } else {
        "https://$trimmed"
    }
}

@Composable
private fun ProductThumbnail(
    url: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val imageBitmap by produceState<ImageBitmap?>(initialValue = ThumbnailCache.get(url), key1 = url) {
        if (value != null) return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching {
                val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                    instanceFollowRedirects = true
                }
                connection.inputStream.use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }?.also { decoded ->
                    ThumbnailCache.put(url, decoded)
                }
            }.getOrNull()
        }
    }

    Surface(
        modifier = modifier
            .size(56.dp)
            .clip(RoundedCornerShape(8.dp)),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap!!,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = Icons.Default.ShoppingBag,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

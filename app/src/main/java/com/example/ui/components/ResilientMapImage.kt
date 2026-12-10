package com.example.ui.components

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.Coil
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.ImageRequest
import com.example.network.SharedHttpClient
import java.io.File

object VeriScopeImageLoader {
  @Volatile
  private var installed = false

  fun install(appContext: Context) {
    if (installed) return
    synchronized(this) {
      if (installed) return
      SharedHttpClient.configureDiskCache(appContext.cacheDir)
      val loader = ImageLoader.Builder(appContext)
        .okHttpClient { SharedHttpClient.instance }
        .memoryCache {
          MemoryCache.Builder(appContext)
            .maxSizePercent(0.25)
            .build()
        }
        .diskCache {
          DiskCache.Builder()
            .directory(File(appContext.cacheDir, "veriscope_coil_map_cache"))
            .maxSizeBytes(48L * 1024L * 1024L)
            .build()
        }
        .respectCacheHeaders(false)
        .crossfade(true)
        .build()
      Coil.setImageLoader(loader)
      installed = true
    }
  }
}

sealed interface MapFeedLoadStatus {
  data object Loading : MapFeedLoadStatus
  data class Loaded(val fallbackTier: Int) : MapFeedLoadStatus
  data class Failed(val message: String) : MapFeedLoadStatus
}

/**
 * Resilient Coil image loader for live NASA GIBS, NOAA GOES-18, and NOAA Doppler WMS feeds.
 * Automatically steps through [urls] on HTTP/WMS decode errors (such as clock skew, swath gaps,
 * or transient GeoServer workspace faults) while keeping [onStatusChanged] synchronized.
 */
@Composable
fun ResilientMapAsyncImage(
  urls: List<String>,
  contentDescription: String,
  contentScale: ContentScale,
  modifier: Modifier = Modifier,
  alpha: Float = 1f,
  retryNonce: Int = 0,
  onStatusChanged: (MapFeedLoadStatus) -> Unit = {},
) {
  if (urls.isEmpty()) {
    LaunchedEffect(Unit) {
      onStatusChanged(MapFeedLoadStatus.Failed("No feed URL configured"))
    }
    return
  }

  val context = LocalContext.current
  var activeIndex by remember(urls, retryNonce) { mutableIntStateOf(0) }
  val currentUrl = urls[activeIndex.coerceIn(0, urls.lastIndex)]

  LaunchedEffect(currentUrl, retryNonce) {
    onStatusChanged(MapFeedLoadStatus.Loading)
  }

  val imageRequest = remember(context, currentUrl, retryNonce) {
    ImageRequest.Builder(context)
      .data(currentUrl)
      .crossfade(220)
      .build()
  }

  AsyncImage(
    model = imageRequest,
    contentDescription = contentDescription,
    contentScale = contentScale,
    alpha = alpha,
    modifier = modifier,
    onLoading = {
      onStatusChanged(MapFeedLoadStatus.Loading)
    },
    onSuccess = {
      onStatusChanged(MapFeedLoadStatus.Loaded(fallbackTier = activeIndex))
    },
    onError = { err ->
      if (activeIndex < urls.lastIndex) {
        activeIndex += 1
      } else {
        val reason = err.result.throwable.localizedMessage?.take(80) ?: "Imagery temporarily unavailable"
        onStatusChanged(MapFeedLoadStatus.Failed(reason))
      }
    },
  )
}

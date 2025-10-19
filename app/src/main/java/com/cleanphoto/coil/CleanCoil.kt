package com.cleanphoto.coil

import android.content.Context
import android.graphics.Bitmap
import coil.ImageLoader
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.decode.SvgDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Size
import coil.size.pxOrElse
import coil.util.DebugLogger
import java.io.File

object CleanCoil {

    fun newImageLoader(context: Context): ImageLoader {
        return ImageLoader.Builder(context)
            .memoryCache {
                MemoryCache.Builder(context)
                    .maxSizePercent(0.25)
                    .strongReferencesEnabled(true)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(context.cacheDir, "image_cache"))
                    .maxSizePercent(0.02)
                    .build()
            }
            .components {
                add(SvgDecoder.Factory())
                if (android.os.Build.VERSION.SDK_INT >= 28) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .allowHardware(true)
            .respectCacheHeaders(true)
            .logger(DebugLogger())
            .build()
    }

    fun request(
        context: Context,
        data: Any,
        size: Size? = null,
        placeholderResId: Int? = null,
        errorResId: Int? = null,
        crossfade: Boolean = false,
        cachePolicy: CachePolicy = CachePolicy.ENABLED,
        bitmapConfig: Bitmap.Config = Bitmap.Config.ARGB_8888,
    ): ImageRequest {
        val builder = ImageRequest.Builder(context)
            .data(data)
            .memoryCachePolicy(cachePolicy)
            .diskCachePolicy(cachePolicy)
            .networkCachePolicy(CachePolicy.ENABLED)
            .allowHardware(true)
            .bitmapConfig(bitmapConfig)
            .precision(coil.size.Precision.AUTOMATIC)
            .scale(coil.size.Scale.FIT)

        if (size != null) builder.size(size)
        if (placeholderResId != null) builder.placeholder(placeholderResId)
        if (errorResId != null) builder.error(errorResId)
        if (crossfade) builder.crossfade(true)

        return builder.build()
    }

    fun prefetchRequest(
        context: Context,
        data: Any,
        size: Size? = null,
    ): ImageRequest {
        // Prefetch to both memory and disk cache without UI transitions
        return ImageRequest.Builder(context)
            .data(data)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .networkCachePolicy(CachePolicy.ENABLED)
            .allowHardware(true)
            .precision(coil.size.Precision.AUTOMATIC)
            .apply { if (size != null) size(size) }
            .build()
    }
}

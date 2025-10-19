package com.cleanphoto.coil

import android.content.Context
import coil.ImageLoader
import coil.request.Disposable
import coil.request.ImageRequest
import coil.size.Size

class ImagePrefetcher(
    private val context: Context,
    private val imageLoader: ImageLoader,
    private val data: List<Any>,
) {
    private val active = mutableMapOf<Int, Disposable>()

    fun prefetchAround(index: Int, targetSize: Size? = null) {
        val targets = buildSet {
            if (index - 1 >= 0) add(index - 1)
            if (index + 1 < data.size) add(index + 1)
        }
        // Cancel prefetches that are no longer needed
        val iterator = active.iterator()
        while (iterator.hasNext()) {
            val (key, disposable) = iterator.next()
            if (key !in targets) {
                disposable.dispose()
                iterator.remove()
            }
        }
        // Start new prefetch jobs
        for (i in targets) {
            if (i !in active) {
                val request: ImageRequest = CleanCoil.prefetchRequest(
                    context = context,
                    data = data[i],
                    size = targetSize,
                )
                active[i] = imageLoader.enqueue(request)
            }
        }
    }

    fun clear() {
        active.values.forEach { it.dispose() }
        active.clear()
    }
}

package com.cleanphoto.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.size.Size
import com.cleanphoto.coil.CleanCoil
import com.cleanphoto.coil.ImagePrefetcher

@Composable
fun FullscreenImagePager(
    images: List<Any>,
    startIndex: Int = 0,
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color.Black,
    placeholderColor: Color = Color(0xFF1E1E1E),
    errorColor: Color = Color(0xFF3A3A3A),
    imageLoader: ImageLoader = remember(LocalContext.current) { CleanCoil.newImageLoader(LocalContext.current) },
) {
    val context = LocalContext.current
    val pagerState = rememberPagerState(initialPage = startIndex, pageCount = { images.size })

    val targetSize = rememberViewportSize(context)

    val prefetcher = remember(images) { ImagePrefetcher(context, imageLoader, images) }

    LaunchedEffect(pagerState.currentPage, targetSize) {
        prefetcher.prefetchAround(pagerState.currentPage, targetSize)
    }

    DisposableEffect(Unit) {
        onDispose { prefetcher.clear() }
    }

    HorizontalPager(
        state = pagerState,
        modifier = modifier.fillMaxSize().background(backgroundColor),
        beyondBoundsPageCount = 1,
    ) { page ->
        val data = images[page]
        Box(Modifier.fillMaxSize()) {
            AsyncImage(
                model = CleanCoil.request(
                    context = context,
                    data = data,
                    size = targetSize,
                    crossfade = false,
                ),
                imageLoader = imageLoader,
                placeholder = ColorPainter(placeholderColor),
                error = ColorPainter(errorColor),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
            )
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = Color.White.copy(alpha = 0.4f),
                strokeWidth = 2.dp,
            )
        }
    }
}

@Composable
private fun rememberViewportSize(context: Context): Size {
    val dm = context.resources.displayMetrics
    return remember(dm) { Size(dm.widthPixels, dm.heightPixels) }
}

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.example.breader.ui.screens

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.consumePositionChange
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PdfReaderScreen(
    uri: Uri,
    initialPage: Int,
    onExit: (page: Int) -> Unit,
    snackbar: SnackbarHostState
) {
    val context = LocalContext.current
    val pages = remember { mutableStateListOf<Bitmap>() }
    // Toggle between vertical scroll and horizontal swipe paging (default horizontal)
    val horizontalPaging = remember { mutableStateOf(true) }
    // Current page index for horizontal paging
    val pageIndex = remember { mutableStateOf(initialPage) }
    // Scroll state for vertical modes (single and double page scroll)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialPage)
    // Sync page index when scrolling vertically
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { idx -> pageIndex.value = idx }
    }
    // When switching from horizontal to vertical, scroll to the current page
    LaunchedEffect(horizontalPaging.value) {
        if (!horizontalPaging.value) {
            listState.scrollToItem(pageIndex.value)
        }
    }
    // Light/Dark mode toggle for document
    val darkMode = remember { mutableStateOf(false) }
    // Color matrix to invert page colors
    val invertMatrix = ColorMatrix(floatArrayOf(
        -1f, 0f, 0f, 0f, 255f,
         0f,-1f, 0f, 0f, 255f,
         0f, 0f,-1f, 0f, 255f,
         0f, 0f, 0f, 1f,   0f
    ))

    LaunchedEffect(uri) {
        try {
            withContext(Dispatchers.IO) {
                context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                    val renderer = PdfRenderer(pfd)
                    for (i in 0 until renderer.pageCount) {
                        val page = renderer.openPage(i)
                        val width = page.width
                        val height = page.height
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        page.close()
                        pages.add(bitmap)
                    }
                    renderer.close()
                }
            }
        } catch (e: Exception) {
            snackbar.showSnackbar("Error abriendo PDF: ${e.message}")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("PDF") },
                navigationIcon = {
                    IconButton(onClick = { onExit(pageIndex.value) }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    // Toggle light/dark mode
                    IconButton(onClick = { darkMode.value = !darkMode.value }) {
                        Icon(
                            imageVector = if (darkMode.value) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = if (darkMode.value) "Modo claro" else "Modo oscuro"
                        )
                    }
                    // Toggle horizontal paging mode
                    IconButton(onClick = { horizontalPaging.value = !horizontalPaging.value }) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = if (horizontalPaging.value) "Desplazamiento vertical" else "Desplazamiento horizontal"
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbar) }
    ) { padding ->
        // Horizontal swipe paging mode
        if (horizontalPaging.value) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (darkMode.value) Color.Black else Color.Transparent)
            ) {
                val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        // Drag gesture for paging (accumulate drag to detect swipe)
                        .pointerInput(widthPx) {
                            var totalDrag = 0f
                            val thresholdDrag = widthPx * 0.2f
                            detectHorizontalDragGestures(
                                onDragStart = { totalDrag = 0f },
                                onHorizontalDrag = { change, dragAmount ->
                                    totalDrag += dragAmount
                                    if (totalDrag > thresholdDrag && pageIndex.value > 0) {
                                        pageIndex.value--
                                        totalDrag = 0f
                                        change.consumePositionChange()
                                    } else if (totalDrag < -thresholdDrag && pageIndex.value < pages.size - 1) {
                                        pageIndex.value++
                                        totalDrag = 0f
                                        change.consumePositionChange()
                                    }
                                },
                                onDragEnd = { /* no-op */ },
                                onDragCancel = { /* no-op */ }
                            )
                        }
                        // Tap gesture for paging (30% zones)
                        .pointerInput(widthPx) {
                            val thresholdTap = 0.3f
                            val leftLimitTap = widthPx * thresholdTap
                            val rightLimitTap = widthPx * (1 - thresholdTap)
                            detectTapGestures { offset ->
                                when {
                                    offset.x > rightLimitTap && pageIndex.value > 0 -> pageIndex.value++
                                    offset.x < leftLimitTap && pageIndex.value < pages.size - 1 -> pageIndex.value--
                                }
                            }
                        }
                ) {
                        pages.getOrNull(pageIndex.value)?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                colorFilter = if (darkMode.value) ColorFilter.colorMatrix(invertMatrix) else null
                            )
                        }
                    }
                Icon(
                    imageVector = Icons.Default.ChevronLeft,
                    contentDescription = null,
                    tint = Color.Gray.copy(alpha = 0.5f),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 16.dp)
                        .size(48.dp)
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = Color.Gray.copy(alpha = 0.5f),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 16.dp)
                        .size(48.dp)
                )
                }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (darkMode.value) Color.Black else Color.Transparent)
                    .padding(padding)
            ) {
                items(pages) { bmp ->
                    val ratio = bmp.width.toFloat() / bmp.height
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(ratio)
                            .padding(4.dp),
                        contentScale = ContentScale.FillWidth,
                        colorFilter = if (darkMode.value) ColorFilter.colorMatrix(invertMatrix) else null
                    )
                }
            }
        }
    }
}

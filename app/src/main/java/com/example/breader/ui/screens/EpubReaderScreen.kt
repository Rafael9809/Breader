@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.example.breader.ui.screens

import android.net.Uri
import android.webkit.WebView
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import nl.siegmann.epublib.epub.EpubReader

@Composable
fun EpubReaderScreen(
    uri: Uri,
    initialChapter: Int,
    onExit: (chapter: Int) -> Unit,
    snackbar: SnackbarHostState
) {
    val context = LocalContext.current
    val htmlState = remember { mutableStateOf<String?>(null) }
    val chaptersState = remember { mutableStateOf<List<String>>(emptyList()) }
    // Toggle between vertical scroll and horizontal paging (default horizontal)
    val horizontalPaging = remember { mutableStateOf(true) }
    val chapterIndex = remember { mutableStateOf(initialChapter) }
    LaunchedEffect(uri) {
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val epubReader = EpubReader()
                val book = epubReader.readEpub(input)
                // Extract raw chapter HTML fragments
                val rawChapters = mutableListOf<String>()
                book.spine.spineReferences.forEach { ref ->
                    ref.resource.inputStream.use { resStream ->
                        rawChapters.add(resStream.readBytes().toString(Charsets.UTF_8))
                    }
                }
                // Wrap each chapter in full HTML for horizontal paging
                val fullChapters = rawChapters.map { frag ->
                    """<html><head><meta charset='utf-8'/></head><body>$frag</body></html>"""
                }
                chaptersState.value = fullChapters
                // Combine all chapters into one HTML for vertical scroll mode
                htmlState.value = """<html><head><meta charset='utf-8'/><style>body{padding:16px;}</style></head><body>${rawChapters.joinToString(separator = "")}</body></html>"""
            }
        } catch (e: Exception) {
            snackbar.showSnackbar("Error abriendo EPUB: ${e.message}")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("EPUB") },
                navigationIcon = {
                    IconButton(onClick = { onExit(chapterIndex.value) }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(onClick = { horizontalPaging.value = !horizontalPaging.value }) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = if (horizontalPaging.value) "Desplazamiento vertical" else "Desplazamiento horizontal"
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        if (horizontalPaging.value) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White)
                    .padding(padding)
            ) {
                val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
                Box(modifier = Modifier.fillMaxSize()) {
                    AndroidView(
                        factory = { ctx -> WebView(ctx).apply { settings.javaScriptEnabled = true } },
                        update = { webView ->
                            val content = chaptersState.value.getOrNull(chapterIndex.value) ?: ""
                            webView.loadDataWithBaseURL(null, content, "text/html", "UTF-8", null)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                    // Overlay for detecting taps in corners
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures { offset: Offset ->
                                    when {
                                        offset.x > widthPx * 0.8f && chapterIndex.value < chaptersState.value.size - 1 -> chapterIndex.value++
                                        offset.x < widthPx * 0.2f && chapterIndex.value > 0 -> chapterIndex.value--
                                    }
                                }
                            }
                    )
                }
            }
        } else {
            htmlState.value?.let { html ->
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply { settings.javaScriptEnabled = true }
                    },
                    update = { webView -> webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null) },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                )
            }
        }
    }
}
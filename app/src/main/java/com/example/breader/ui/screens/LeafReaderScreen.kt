@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.example.breader.ui.screens

import android.net.Uri
import android.webkit.WebView
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import android.util.Log
import java.io.BufferedInputStream
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import nl.siegmann.epublib.epub.EpubReader

/**
 * EPUB reader using epublib and WebView with tap-to-page controls.
 */
@Composable
fun LeafReaderScreen(
    uri: Uri,
    initialChapter: Int,
    onExit: (chapter: Int) -> Unit,
    snackbar: SnackbarHostState
) {
    val context = LocalContext.current
    // List of HTML pages extracted from EPUB spine
    val pages = remember { mutableStateListOf<String>() }
    // Current page index
    val pageIndex = remember { mutableStateOf(initialChapter) }
    // Load EPUB and extract chapters as HTML
    LaunchedEffect(uri) {
        try {
            context.contentResolver.openInputStream(uri)?.use { rawInput ->
                BufferedInputStream(rawInput).use { input ->
                    val reader = EpubReader()
                    val book = reader.readEpub(input)
                    for (ref in book.spine.spineReferences) {
                        ref.resource.inputStream.use { stream ->
                            val fragment = stream.readBytes().toString(Charsets.UTF_8)
                            val html = """
                                <html>
                                  <head>
                                    <meta charset='utf-8'/>
                                    <meta name='viewport' content='width=device-width,initial-scale=1.0'/>
                                    <style>
                                      body { padding:16px; color:#000; background:#fff; line-height:1.5; }
                                    </style>
                                  </head>
                                  <body>$fragment</body>
                                </html>
                            """.trimIndent()
                            pages.add(html)
                        }
                    }
                    Log.d("LeafReader", "Loaded EPUB with ${pages.size} pages")
                }
            }
        } catch (e: Exception) {
            Log.e("LeafReader", "Failed to load EPUB", e)
            snackbar.showSnackbar("Error abriendo EPUB: ${'$'}{e.message}")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("EPUB") },
                navigationIcon = {
                    IconButton(onClick = { onExit(pageIndex.value) }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = null)
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                if (pages.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = "Cargando EPUB... páginas: ${pages.size}")
                    }
                } else {
                    // Page display
                    Box(modifier = Modifier.fillMaxSize()) {
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    WebView.setWebContentsDebuggingEnabled(true)
                                    settings.javaScriptEnabled = true
                                    settings.allowFileAccess = true
                                    settings.allowContentAccess = true
                                    settings.domStorageEnabled = true
                                    setBackgroundColor(android.graphics.Color.WHITE)
                                }
                            },
                            update = { webView ->
                                val content = pages.getOrNull(pageIndex.value) ?: ""
                                webView.loadDataWithBaseURL("file:///", content, "text/html", "UTF-8", null)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        // Tap-to-page
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(widthPx) {
                                    detectTapGestures { offset: Offset ->
                                        when {
                                            offset.x > widthPx * 0.8f && pageIndex.value < pages.size - 1 -> pageIndex.value++
                                            offset.x < widthPx * 0.2f && pageIndex.value > 0 -> pageIndex.value--
                                        }
                                        Log.d("LeafReader", "Page changed to ${pageIndex.value}")
                                    }
                                }
                        )
                    }
                }
            }
        }
    }
}
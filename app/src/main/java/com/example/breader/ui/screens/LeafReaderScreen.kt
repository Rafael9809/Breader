@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.example.breader.ui.screens

import android.net.Uri
import android.util.Log
import android.webkit.WebView
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import java.io.BufferedInputStream
import nl.siegmann.epublib.epub.EpubReader

/**
 * EPUB reader con paginación por pantalla:
 * - Toca a la derecha → página siguiente
 * - Toca a la izquierda → página anterior
 */
@Composable
fun LeafReaderScreen(
    uri: Uri,
    initialScroll: Int,
    onExit: (position: Int) -> Unit,
    snackbar: SnackbarHostState
) {
    val context = LocalContext.current
    val htmlContent = remember { mutableStateOf<String?>(null) }
    val scrollPosition = remember { mutableStateOf(initialScroll) }

    LaunchedEffect(uri) {
        try {
            context.contentResolver.openInputStream(uri)?.use { rawInput ->
                BufferedInputStream(rawInput).use { input ->
                    val reader = EpubReader()
                    val book = reader.readEpub(input)
                    val sb = StringBuilder()
                    for (ref in book.spine.spineReferences) {
                        ref.resource.inputStream.use { stream ->
                            sb.append(stream.readBytes().toString(Charsets.UTF_8))
                        }
                    }
                    val html = """
                        <html>
                          <head>
                            <meta charset='utf-8'/>
                            <meta name='viewport' content='width=device-width,initial-scale=1.0'/>
                            <style>
                              body { padding:16px; color:#000; background:#fff; line-height:1.5; }
                            </style>
                          </head>
                          <body>${sb}</body>
                        </html>
                    """.trimIndent()
                    htmlContent.value = html
                }
            }
        } catch (e: Exception) {
            Log.e("LeafReader", "Failed to load EPUB", e)
            snackbar.showSnackbar("Error abriendo EPUB: ${e.message ?: ""}")
        }
    }

    val webView = remember {
        WebView(context).apply {
            WebView.setWebContentsDebuggingEnabled(true)
            settings.javaScriptEnabled = true
            settings.allowFileAccess = true
            settings.allowContentAccess = true
            settings.domStorageEnabled = true
            setBackgroundColor(android.graphics.Color.WHITE)
        }
    }

    LaunchedEffect(htmlContent.value) {
        htmlContent.value?.let { html ->
            webView.loadDataWithBaseURL("file:///", html, "text/html", "UTF-8", null)
            webView.post { webView.scrollTo(0, scrollPosition.value) }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("EPUB") },
                navigationIcon = {
                    IconButton(onClick = { onExit(scrollPosition.value) }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = null)
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { paddingValues ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
            val heightPx = with(LocalDensity.current) { maxHeight.toPx() }
            if (htmlContent.value == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = "Cargando EPUB...")
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    AndroidView(
                        factory = { webView },
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(widthPx) {
                                detectTapGestures { offset: Offset ->
                                    when {
                                        offset.x > widthPx * 0.8f -> webView.pageDown(false)
                                        offset.x < widthPx * 0.2f -> webView.pageUp(false)
                                    }
                                    scrollPosition.value = webView.scrollY
                                }
                            }
                            .pointerInput(heightPx) {
                                var dragAccum = 0f
                                detectVerticalDragGestures(
                                    onVerticalDrag = { _, dragAmount ->
                                        dragAccum += dragAmount
                                    },
                                    onDragEnd = {
                                        when {
                                            dragAccum < -heightPx * 0.25f -> webView.pageDown(false)
                                            dragAccum > heightPx * 0.25f -> webView.pageUp(false)
                                        }
                                        scrollPosition.value = webView.scrollY
                                        dragAccum = 0f
                                    },
                                    onDragCancel = {
                                        dragAccum = 0f
                                    }
                                )
                            }
                    )
                }
            }
        }
    }
}

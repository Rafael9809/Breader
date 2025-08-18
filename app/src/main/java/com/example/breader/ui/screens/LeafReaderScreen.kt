@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.example.breader.ui.screens

import android.net.Uri
import android.util.Log
import android.webkit.WebView
import android.view.MotionEvent
import androidx.compose.foundation.gestures.detectTapGestures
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
import android.content.Context
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import java.io.BufferedInputStream
import nl.siegmann.epublib.epub.EpubReader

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
    // Persistir estado de selección entre sesiones
    val prefs = remember { context.getSharedPreferences("breader_prefs", Context.MODE_PRIVATE) }
    val selectionEnabled = remember { mutableStateOf(prefs.getBoolean("epub_selection_enabled", false)) }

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
            // Solo consumir taps en bordes para paginar
            setOnTouchListener { v, event ->
                if (event.action == MotionEvent.ACTION_UP) {
                    val w = v.width
                    val h = v.height
                    val wv = v as WebView
                    when {
                        event.x > w * 0.8f -> {
                            wv.scrollBy(0, h)
                            scrollPosition.value = wv.scrollY
                            return@setOnTouchListener true
                        }
                        event.x < w * 0.2f -> {
                            wv.scrollBy(0, -h)
                            scrollPosition.value = wv.scrollY
                            return@setOnTouchListener true
                        }
                    }
                }
                false
            }
        }
    }

    LaunchedEffect(htmlContent.value) {
        htmlContent.value?.let { html ->
            webView.loadDataWithBaseURL("file:///", html, "text/html", "UTF-8", null)
            webView.post { webView.scrollTo(0, scrollPosition.value) }
        }
    }

    // Control de selección de texto
    LaunchedEffect(selectionEnabled.value) {
        if (selectionEnabled.value) {
            webView.setOnLongClickListener(null)
            webView.isLongClickable = true
            webView.evaluateJavascript(
                "document.documentElement.style.userSelect='text';" +
                "document.documentElement.style.webkitUserSelect='text';" +
                "document.body.style.webkitTouchCallout='default';",
                null
            )
        } else {
            webView.setOnLongClickListener { true }
            webView.isLongClickable = false
            webView.evaluateJavascript(
                "document.documentElement.style.userSelect='none';" +
                "document.documentElement.style.webkitUserSelect='none';" +
                "document.body.style.webkitTouchCallout='none';",
                null
            )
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
                },
                actions = {
                    IconButton(onClick = {
                        val newValue = !selectionEnabled.value
                        selectionEnabled.value = newValue
                        prefs.edit().putBoolean("epub_selection_enabled", newValue).apply()
                    }) {
                        Icon(
                            imageVector = if (selectionEnabled.value) Icons.Default.LockOpen else Icons.Default.Lock,
                            contentDescription = if (selectionEnabled.value) "Desactivar selección" else "Activar selección"
                        )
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
            if (htmlContent.value == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Cargando EPUB...")
                }
            } else {
                AndroidView(
                    factory = { webView },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

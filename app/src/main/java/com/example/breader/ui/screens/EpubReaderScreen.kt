@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.example.breader.ui.screens

import android.net.Uri
import android.webkit.WebView
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import nl.siegmann.epublib.epub.EpubReader

@Composable
fun EpubReaderScreen(
    uri: Uri,
    onBack: () -> Unit,
    snackbar: SnackbarHostState
) {
    val context = LocalContext.current
    val htmlState = remember { mutableStateOf<String?>(null) }
    LaunchedEffect(uri) {
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val epubReader = EpubReader()
                val book = epubReader.readEpub(input)
                val fullHtml = StringBuilder()
                book.spine.spineReferences.forEach { ref ->
                    ref.resource.inputStream.use { resStream ->
                        val chapter = resStream.readBytes().toString(Charsets.UTF_8)
                        fullHtml.append(chapter)
                    }
                }
                htmlState.value = fullHtml.toString()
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
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = null)
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        htmlState.value?.let { html ->
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            )
        }
    }
}
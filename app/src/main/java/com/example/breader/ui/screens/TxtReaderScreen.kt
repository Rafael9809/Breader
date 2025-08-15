@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.example.breader.ui.screens

import android.net.Uri
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Locale
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color

@Composable
fun TxtReaderScreen(
    uri: Uri,
    initialLine: Int,
    onExit: (line: Int) -> Unit,
    snackbar: SnackbarHostState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val linesState = remember { mutableStateOf<List<String>>(emptyList()) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = initialLine)
    val fontSizeSp = remember { mutableFloatStateOf(18f) }
    val ttsEnabled = remember { mutableStateOf(false) }

    val tts = remember {
        TextToSpeech(context) { status ->
            ttsEnabled.value = (status == TextToSpeech.SUCCESS)
        }
    }

    DisposableEffect(Unit) {
        onDispose { tts.stop(); tts.shutdown() }
    }

    // Light/Dark mode toggle for document
    val darkMode = remember { mutableStateOf(false) }

    LaunchedEffect(uri) {
        scope.launch(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val br = BufferedReader(InputStreamReader(input))
                    val lines = br.readLines()
                    linesState.value = lines
                }
            } catch (e: Exception) {
                scope.launch { snackbar.showSnackbar("Error abriendo TXT: ${e.message}") }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("TXT") },
                navigationIcon = {
                    IconButton(onClick = { onExit(listState.firstVisibleItemIndex) }) { Icon(Icons.Default.ArrowBack, contentDescription = null) }
                },
                actions = {
                    // Toggle light/dark mode
                    IconButton(onClick = { darkMode.value = !darkMode.value }) {
                        Icon(
                            imageVector = if (darkMode.value) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = if (darkMode.value) "Modo claro" else "Modo oscuro"
                        )
                    }
                    // Read aloud
                    IconButton(onClick = {
                        val text = linesState.value.joinToString("\n")
                        if (text.isNotBlank() && ttsEnabled.value) {
                            @Suppress("DEPRECATION") tts.setLanguage(Locale.getDefault())
                            @Suppress("DEPRECATION") tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "txt")
                        }
                    }) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Leer en voz alta")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbar) }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(if (darkMode.value) Color.Black else Color.White)
                .padding(padding)
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, dragAmount ->
                        val x = change.position.x
                        when {
                            x < 24.dp.toPx() -> {
                                val activity = context as? android.app.Activity
                                val lp = activity?.window?.attributes
                                if (lp != null) {
                                    val screenHeightPx = context.resources.displayMetrics.heightPixels.toFloat().coerceAtLeast(1f)
                                    val delta = -dragAmount / screenHeightPx
                                    val current = if (lp.screenBrightness >= 0f) lp.screenBrightness else 0.5f
                                    val next = (current + delta).coerceIn(0.05f, 1f)
                                    lp.screenBrightness = next
                                    activity.window.attributes = lp
                                }
                            }
                            x > size.width - 24.dp.toPx() -> {
                                val delta = -dragAmount / 300f
                                fontSizeSp.floatValue = (fontSizeSp.floatValue + delta).coerceIn(12f, 32f)
                            }
                        }
                    }
                },
        ) {
            items(linesState.value) { line ->
                Text(
                    text = line,
                    color = if (darkMode.value) Color.White else MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = fontSizeSp.floatValue.sp),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
        }
    }
}

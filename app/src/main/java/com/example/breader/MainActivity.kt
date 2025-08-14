@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.example.breader

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
// Removed bottom navigation bar per prompt6: only top bar icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.breader.repo.LibraryRepository
import com.example.breader.ui.screens.LibraryScreen
import com.example.breader.ui.screens.PdfReaderScreen
import com.example.breader.ui.screens.SettingsScreen
import com.example.breader.ui.screens.EpubReaderScreen
import com.example.breader.ui.screens.TxtReaderScreen
import com.example.breader.ui.theme.BreaderTheme
import kotlinx.coroutines.launch

sealed interface Screen {
    data object Library: Screen
    data class Reader(val uri: Uri, val mime: String?): Screen
    data object Settings: Screen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // Read theme preference and keep in state
            val context = LocalContext.current
            val settingsPrefs = context.getSharedPreferences("settings", android.content.Context.MODE_PRIVATE)
            val darkThemeState = remember { mutableStateOf(settingsPrefs.getBoolean("dark_mode", false)) }
            BreaderTheme(darkTheme = darkThemeState.value) {
                val snackbar = remember { SnackbarHostState() }
                val repo = remember { LibraryRepository(applicationContext) }
                // Biblioteca: lista observable de libros
                val books = remember { mutableStateOf(repo.getBooks()) }
                var currentScreen: Screen by remember { mutableStateOf(Screen.Library) }
                // Selection mode y elementos seleccionados para Biblioteca
                val selectionMode = remember { mutableStateOf(false) }
                val selectedIds: SnapshotStateList<String> = remember { mutableStateListOf() }
                val scope = rememberCoroutineScope()

                val openDoc = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                        val mime = contentResolver.getType(uri)
                        repo.addOrUpdateFromUri(uri, mime)
                        // Refrescar lista tras importar
                        books.value = repo.getBooks()
                        currentScreen = Screen.Reader(uri, mime)
                    }
                }

                val startData = intent?.data
                LaunchedEffect(startData) {
                    if (startData != null) {
                        val mime = contentResolver.getType(startData)
                        repo.addOrUpdateFromUri(startData, mime)
                        currentScreen = Screen.Reader(startData, mime)
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        // Hide main TopAppBar on Reader screens to let reader adapt to full screen
                        if (currentScreen !is Screen.Reader) {
                            TopAppBar(
                                title = { Text(text = "Breader") },
                                actions = {
                                    // Library selection mode actions
                                    if (currentScreen is Screen.Library && selectionMode.value) {
                                        IconButton(onClick = {
                                            // Exit selection mode
                                            selectedIds.clear()
                                            selectionMode.value = false
                                        }) {
                                            Icon(Icons.Filled.Close, contentDescription = "Salir selección")
                                        }
                                        IconButton(onClick = {
                                            // Delete selected books
                                            selectedIds.toList().forEach { repo.remove(it) }
                                            selectedIds.clear()
                                            selectionMode.value = false
                                            // Refrescar lista tras eliminación
                                            books.value = repo.getBooks()
                                        }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Eliminar seleccionados")
                                        }
                                    }
                                    IconButton(onClick = { currentScreen = Screen.Library }) {
                                        Icon(Icons.Filled.Home, contentDescription = "Biblioteca")
                                    }
                                    IconButton(onClick = { currentScreen = Screen.Settings }) {
                                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                                    }
                                }
                            )
                        }
                    },
                    snackbarHost = { SnackbarHost(hostState = snackbar) }
                ) { padding ->
                    when (val s = currentScreen) {
                        is Screen.Library -> LibraryScreen(
                            padding = padding,
                            items = books.value,
                            onImport = {
                                openDoc.launch(arrayOf(
                                    "application/pdf",
                                    "text/plain",
                                    "application/epub+zip"
                                ))
                            },
                            onOpen = { book ->
                                currentScreen = Screen.Reader(book.uri, book.mime)
                            },
                            selectionMode = selectionMode,
                            selectedIds = selectedIds
                        )
                        is Screen.Reader -> ReaderRouter(
                            uri = s.uri,
                            mime = s.mime,
                            onBack = { currentScreen = Screen.Library },
                            snackbar = snackbar
                        )
                        is Screen.Settings -> SettingsScreen(
                            padding = padding,
                            onBack = { currentScreen = Screen.Library },
                            repo = repo,
                            darkMode = darkThemeState.value,
                            onDarkModeChange = { newValue ->
                                settingsPrefs.edit().putBoolean("dark_mode", newValue).apply()
                                darkThemeState.value = newValue
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderRouter(uri: Uri, mime: String?, onBack: () -> Unit, snackbar: SnackbarHostState) {
    val m = (mime ?: "").lowercase()
    when {
        m.contains("pdf") -> PdfReaderScreen(uri = uri, onBack = onBack, snackbar = snackbar)
        m.contains("epub") || uri.toString().lowercase().endsWith(".epub") ->
            EpubReaderScreen(uri = uri, onBack = onBack, snackbar = snackbar)
        m.contains("text") || m.contains("plain") || uri.toString().endsWith(".txt") ->
            TxtReaderScreen(uri = uri, onBack = onBack, snackbar = snackbar)
        else -> TxtReaderScreen(uri = uri, onBack = onBack, snackbar = snackbar)
    }
}
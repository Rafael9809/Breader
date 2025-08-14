@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.example.breader.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Switch
import androidx.compose.ui.Alignment
import com.example.breader.repo.LibraryRepository

@Composable
fun SettingsScreen(
    padding: PaddingValues,
    onBack: () -> Unit,
    repo: LibraryRepository,
    darkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("settings", android.content.Context.MODE_PRIVATE) }
    val apiKey = remember { mutableStateOf(prefs.getString("llm_api_key", "") ?: "") }
    val endpoint = remember { mutableStateOf(prefs.getString("llm_endpoint", "https://api.openai.com/v1/chat/completions") ?: "") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ajustes") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = null) } }
            )
        }
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
            Text("LLM (resumen/preguntas)")
            OutlinedTextField(value = apiKey.value, onValueChange = { apiKey.value = it }, label = { Text("API Key") }, modifier = Modifier.padding(vertical = 8.dp))
            OutlinedTextField(value = endpoint.value, onValueChange = { endpoint.value = it }, label = { Text("Endpoint") }, modifier = Modifier.padding(bottom = 8.dp))
            Button(onClick = {
                prefs.edit().putString("llm_api_key", apiKey.value).putString("llm_endpoint", endpoint.value).apply()
            }) { Text("Guardar") }

            // Toggle app-wide light/dark theme
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Tema oscuro")
                Switch(
                    checked = darkMode,
                    onCheckedChange = { newValue ->
                        onDarkModeChange(newValue)
                    }
                )
            }

            Text("\nSincronización (pendiente): Dropbox/Drive/Calibre")
        }
    }
}

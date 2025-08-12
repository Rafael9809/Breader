@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package com.example.breader.ui.screens

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Checkbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.breader.model.Book

@Composable
fun LibraryScreen(
    padding: PaddingValues,
    items: List<Book>,
    onImport: () -> Unit,
    onOpen: (Book) -> Unit,
    selectionMode: MutableState<Boolean>,
    selectedIds: androidx.compose.runtime.snapshots.SnapshotStateList<String>
) {
    Box(Modifier.fillMaxSize().padding(padding)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Top,
            contentPadding = PaddingValues(bottom = 88.dp)
        ) {
            if (items.isEmpty()) {
                item {
                    Text(
                        text = "Tu biblioteca está vacía. Pulsa + para importar.",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                items(items) { book ->
                    val isSelected = book.id in selectedIds
                    ListItem(
                        headlineContent = { Text(book.title) },
                        supportingContent = { Text(book.author ?: (book.mime ?: "")) },
                        modifier = Modifier
                            .fillMaxSize()
                            .combinedClickable(
                                onClick = {
                                    if (selectionMode.value) {
                                        if (isSelected) selectedIds.remove(book.id) else selectedIds.add(book.id)
                                    } else {
                                        onOpen(book)
                                    }
                                },
                                onLongClick = {
                                    if (!selectionMode.value) {
                                        selectionMode.value = true
                                        selectedIds.clear()
                                        selectedIds.add(book.id)
                                    }
                                }
                            ),
                        trailingContent = if (selectionMode.value) {
                            {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { checked ->
                                        if (checked) selectedIds.add(book.id) else selectedIds.remove(book.id)
                                    }
                                )
                            }
                        } else null
                    )
                }
            }
        }
        FloatingActionButton(
            onClick = onImport,
            modifier = Modifier
                .padding(16.dp)
                .align(androidx.compose.ui.Alignment.BottomEnd)
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Importar")
        }
    }
}

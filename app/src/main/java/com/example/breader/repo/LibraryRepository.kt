package com.example.breader.repo

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.breader.model.Book
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class LibraryRepository(private val context: Context) {
    private val prefs = context.getSharedPreferences("library", Context.MODE_PRIVATE)

    fun getBooks(): List<Book> {
        val json = prefs.getString(KEY_BOOKS, null) ?: return emptyList()
        val arr = JSONArray(json)
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    Book(
                        id = o.getString("id"),
                        title = o.getString("title"),
                        author = o.optString("author").ifBlank { null },
                        uri = Uri.parse(o.getString("uri")),
                        mime = o.optString("mime").ifBlank { null },
                        lastPosition = o.optLong("lastPosition", 0L)
                    )
                )
            }
        }
    }

    fun addOrUpdateFromUri(uri: Uri, mime: String?): Book {
        val existing = getBooks().find { it.uri == uri }
        if (existing != null) return existing
        val title = resolveDisplayName(uri) ?: uri.lastPathSegment ?: "Documento"
        val b = Book(id = UUID.randomUUID().toString(), title = title, uri = uri, mime = mime)
        saveBooks(getBooks() + b)
        return b
    }

    fun updatePosition(bookId: String, position: Long) {
        val updated = getBooks().map {
            if (it.id == bookId) it.copy(lastPosition = position) else it
        }
        saveBooks(updated)
    }

    fun remove(bookId: String) {
        saveBooks(getBooks().filterNot { it.id == bookId })
    }

    private fun saveBooks(list: List<Book>) {
        val arr = JSONArray()
        list.forEach { b ->
            val o = JSONObject()
            o.put("id", b.id)
            o.put("title", b.title)
            o.put("author", b.author)
            o.put("uri", b.uri.toString())
            o.put("mime", b.mime)
            o.put("lastPosition", b.lastPosition)
            arr.put(o)
        }
        prefs.edit().putString(KEY_BOOKS, arr.toString()).apply()
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return try {
            val c = context.contentResolver.query(uri, null, null, null, null)
            c?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && nameIndex != -1) cursor.getString(nameIndex) else null
            }
        } catch (_: Throwable) {
            null
        }
    }

    companion object { private const val KEY_BOOKS = "books_json" }
}

package com.example.breader.model

import android.net.Uri

data class Book(
    val id: String,
    val title: String,
    val author: String? = null,
    val uri: Uri,
    val mime: String?,
    val lastPosition: Long = 0L,
)

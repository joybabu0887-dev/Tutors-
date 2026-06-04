package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val category: String, // "গণিত" (Math) or "বিজ্ঞান" (Science) or "এআই সহায়িকা" (AI Tutor)
    val classLevel: String, // "Class 6", "Class 7", etc.
    val content: String, // The actual formula text or explanation
    val timestamp: Long = System.currentTimeMillis()
)

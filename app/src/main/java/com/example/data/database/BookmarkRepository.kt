package com.example.data.database

import kotlinx.coroutines.flow.Flow

class BookmarkRepository(private val bookmarkDao: BookmarkDao) {
    val allBookmarks: Flow<List<BookmarkEntity>> = bookmarkDao.getAllBookmarks()

    suspend fun addBookmark(bookmark: BookmarkEntity) {
        bookmarkDao.insertBookmark(bookmark)
    }

    suspend fun removeBookmarkById(id: Int) {
        bookmarkDao.deleteBookmarkById(id)
    }

    suspend fun removeBookmarkByTitleAndContent(title: String, content: String): Boolean {
        return bookmarkDao.deleteBookmarkByTitleAndContent(title, content) > 0
    }

    fun isBookmarked(title: String, content: String): Flow<Boolean> {
        return bookmarkDao.isBookmarked(title, content)
    }
}

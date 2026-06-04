package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks ORDER BY timestamp DESC")
    fun getAllBookmarks(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmarkById(id: Int)

    @Query("DELETE FROM bookmarks WHERE title = :title AND content = :content")
    suspend fun deleteBookmarkByTitleAndContent(title: String, content: String): Int

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE title = :title AND content = :content)")
    fun isBookmarked(title: String, content: String): Flow<Boolean>
}

package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Delete
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Transaction
    @Query("SELECT * FROM notes ORDER BY isPinned DESC, updatedAt DESC")
    fun getAllNotes(): Flow<List<NoteWithBlocks>>

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :id")
    fun getNoteWithBlocksById(id: Int): Flow<NoteWithBlocks?>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getNoteById(id: Int): NoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    @Update
    suspend fun updateNote(note: NoteEntity)

    @Delete
    suspend fun deleteNote(note: NoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlocks(blocks: List<BlockEntity>)

    @Query("DELETE FROM blocks WHERE noteId = :noteId")
    suspend fun deleteBlocksForNote(noteId: Int)

    @Transaction
    suspend fun saveNoteWithBlocks(note: NoteEntity, blocks: List<BlockEntity>): Int {
        val noteId = if (note.id == 0) {
            insertNote(note).toInt()
        } else {
            updateNote(note)
            note.id
        }
        deleteBlocksForNote(noteId)
        val sortedBlocks = blocks.mapIndexed { index, block ->
            block.copy(noteId = noteId, sortOrder = index)
        }
        if (sortedBlocks.isNotEmpty()) {
            insertBlocks(sortedBlocks)
        }
        return noteId
    }
}

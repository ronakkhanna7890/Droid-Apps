package com.example.data

import kotlinx.coroutines.flow.Flow

class NoteRepository(private val noteDao: NoteDao) {
    val allNotes: Flow<List<NoteWithBlocks>> = noteDao.getAllNotes()

    fun getNoteWithBlocksById(id: Int): Flow<NoteWithBlocks?> {
        return noteDao.getNoteWithBlocksById(id)
    }

    suspend fun getNoteById(id: Int): NoteEntity? {
        return noteDao.getNoteById(id)
    }

    suspend fun saveNoteWithBlocks(note: NoteEntity, blocks: List<BlockEntity>): Int {
        return noteDao.saveNoteWithBlocks(note, blocks)
    }

    suspend fun deleteNote(note: NoteEntity) {
        noteDao.deleteNote(note)
    }
}

package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.ForeignKey.Companion.CASCADE
import androidx.room.PrimaryKey
import androidx.room.Embedded
import androidx.room.Relation

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String = "",
    val emoji: String = "📝",
    val bannerColorHex: String = "#6C5CE7",
    val category: String = "Ideas",
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    // CSS Styling Engine integration
    val customCss: String = "",
    val customClasses: String = "",
    val isTemplate: Boolean = false,
    val templateName: String = "",
    val bannerImageUrl: String = ""
)

@Entity(
    tableName = "blocks",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["noteId"],
            onDelete = CASCADE
        )
    ]
)
data class BlockEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val noteId: Int = 0,
    val type: String = "paragraph", // paragraph, h1, h2, todo, bullet, quote, code, table, toggle, image, video, contact, email, divider
    val content: String = "",
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0,
    // Style and rich media payload fields
    val cssClass: String = "",
    val additionalData: String = "" // For tables, contacts, email drafting, or image/video URLs
)

data class NoteWithBlocks(
    @Embedded val note: NoteEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "noteId"
    )
    val blocks: List<BlockEntity>
)

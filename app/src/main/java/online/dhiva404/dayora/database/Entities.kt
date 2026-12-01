package online.dhiva404.dayora.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.util.UUID

@Entity(tableName = "diary_entries")
@Serializable
data class DiaryEntry(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val content: String = "",
    val entryDate: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val moodId: String? = null,
    val isFavourite: Boolean = false,
    val isDraft: Boolean = false
)

@Entity(tableName = "moods")
data class Mood(
    @PrimaryKey val id: String,
    val name: String,
    val emoji: String,
    val colorHex: String
)

@Entity(
    tableName = "media_attachments",
    foreignKeys = [ForeignKey(
        entity = DiaryEntry::class,
        parentColumns = ["id"],
        childColumns = ["entryId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("entryId")]
)
@Serializable
data class MediaAttachment(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val entryId: String,
    val type: String,
    val filePath: String,
    val mimeType: String,
    val durationMs: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "diary_tags", indices = [Index(value = ["name"], unique = true)])
@Serializable
data class DiaryTag(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String
)

@Entity(
    tableName = "entry_tag_cross_ref",
    primaryKeys = ["entryId", "tagId"],
    foreignKeys = [
        ForeignKey(DiaryEntry::class, ["id"], ["entryId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(DiaryTag::class, ["id"], ["tagId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("tagId")]
)
data class EntryTagCrossRef(val entryId: String, val tagId: String)

@Entity(tableName = "favourites")
data class FavouriteEntity(
    @PrimaryKey val entryId: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "backup_metadata")
data class BackupMetadataEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val fileName: String,
    val createdAt: Long,
    val entryCount: Int,
    val encrypted: Boolean
)

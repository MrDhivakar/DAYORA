package online.dhiva404.dayora.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface DiaryDao {
    @Query("SELECT * FROM diary_entries WHERE isDraft = 0 ORDER BY entryDate DESC, createdAt DESC")
    fun observeAll(): Flow<List<DiaryEntry>>

    @Query("SELECT * FROM diary_entries WHERE id = :id")
    suspend fun getById(id: String): DiaryEntry?

    @Query("SELECT * FROM diary_entries WHERE entryDate = :date AND isDraft = 0 ORDER BY createdAt DESC")
    fun observeByDate(date: String): Flow<List<DiaryEntry>>

    @Query("""
        SELECT * FROM diary_entries
        WHERE isDraft = 0 AND (
            title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%'
        )
        ORDER BY entryDate DESC
    """)
    fun search(query: String): Flow<List<DiaryEntry>>

    @Query("SELECT * FROM diary_entries WHERE isFavourite = 1 AND isDraft = 0 ORDER BY entryDate DESC")
    fun observeFavourites(): Flow<List<DiaryEntry>>

    @Query("SELECT * FROM diary_entries WHERE isDraft = 1 ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getDraft(): DiaryEntry?

    @Query("SELECT DISTINCT entryDate FROM diary_entries WHERE isDraft = 0")
    fun observeEntryDates(): Flow<List<String>>

    @Query("SELECT * FROM diary_entries WHERE isDraft = 0 AND entryDate LIKE :monthPrefix ORDER BY entryDate DESC")
    fun observeByMonth(monthPrefix: String): Flow<List<DiaryEntry>>

    @Query("SELECT * FROM diary_entries WHERE isDraft = 0 AND substr(entryDate, 6, 5) = :monthDay ORDER BY entryDate DESC")
    fun observeOnThisDay(monthDay: String): Flow<List<DiaryEntry>>

    @Upsert
    suspend fun upsert(entry: DiaryEntry)

    @Query("SELECT * FROM diary_entries WHERE id = :id")
    fun observeById(id: String): Flow<DiaryEntry?>

    @Query("SELECT * FROM diary_entries WHERE entryDate = :date AND isDraft = 0 ORDER BY createdAt DESC")
    suspend fun getByDate(date: String): List<DiaryEntry>

    @Delete
    suspend fun delete(entry: DiaryEntry)

    @Query("DELETE FROM diary_entries WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(DISTINCT entryDate) FROM diary_entries WHERE isDraft = 0")
    suspend fun totalEntryDays(): Int

    @Query("SELECT * FROM diary_entries WHERE isDraft = 0")
    suspend fun getAllOnce(): List<DiaryEntry>
}

@Dao
interface MoodDao {
    @Query("SELECT * FROM moods")
    fun observeAll(): Flow<List<Mood>>

    @Query("SELECT * FROM moods")
    suspend fun getAll(): List<Mood>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(moods: List<Mood>)
}

@Dao
interface MediaDao {
    @Query("SELECT * FROM media_attachments WHERE entryId = :entryId")
    fun observeForEntry(entryId: String): Flow<List<MediaAttachment>>

    @Query("SELECT * FROM media_attachments")
    suspend fun getAllOnce(): List<MediaAttachment>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(attachment: MediaAttachment)

    @Delete
    suspend fun delete(attachment: MediaAttachment)
}

@Dao
interface TagDao {
    @Query("SELECT * FROM diary_tags ORDER BY name")
    fun observeAll(): Flow<List<DiaryTag>>

    @Query("SELECT * FROM diary_tags ORDER BY name")
    suspend fun getAllOnce(): List<DiaryTag>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(tag: DiaryTag): Long

    @Query("SELECT * FROM diary_tags WHERE name = :name LIMIT 1")
    suspend fun findByName(name: String): DiaryTag?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun crossRef(ref: EntryTagCrossRef)

    @Query("DELETE FROM entry_tag_cross_ref WHERE entryId = :entryId")
    suspend fun clearRefsForEntry(entryId: String)

    @Query("""
        SELECT t.* FROM diary_tags t
        INNER JOIN entry_tag_cross_ref r ON t.id = r.tagId
        WHERE r.entryId = :entryId
    """)
    suspend fun tagsForEntry(entryId: String): List<DiaryTag>
}

@Dao
interface BackupDao {
    @Query("SELECT * FROM backup_metadata ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BackupMetadataEntity>>

    @Insert
    suspend fun insert(meta: BackupMetadataEntity)
}

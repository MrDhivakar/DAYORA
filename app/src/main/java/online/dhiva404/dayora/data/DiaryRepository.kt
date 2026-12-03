package online.dhiva404.dayora.data

import kotlinx.coroutines.flow.Flow
import online.dhiva404.dayora.database.*
import java.util.UUID

class DiaryRepository(
    private val diaryDao: DiaryDao,
    private val tagDao: TagDao,
    private val mediaDao: MediaDao
) {
    fun observeAllEntries(): Flow<List<DiaryEntry>> = diaryDao.observeAll()
    fun observeEntriesByDate(date: String): Flow<List<DiaryEntry>> = diaryDao.observeByDate(date)
    fun search(query: String): Flow<List<DiaryEntry>> = diaryDao.search(query)
    fun observeFavourites(): Flow<List<DiaryEntry>> = diaryDao.observeFavourites()
    fun observeEntryDates(): Flow<List<String>> = diaryDao.observeEntryDates()
    /** [month] is a "yyyy-MM" string, e.g. "2026-11". */
    fun observeByMonth(month: String): Flow<List<DiaryEntry>> = diaryDao.observeByMonth("$month%")
    fun observeOnThisDay(monthDay: String): Flow<List<DiaryEntry>> = diaryDao.observeOnThisDay(monthDay)
    fun observeMedia(entryId: String): Flow<List<MediaAttachment>> = mediaDao.observeForEntry(entryId)

    fun observeEntry(id: String): Flow<DiaryEntry?> = diaryDao.observeById(id)

    suspend fun getEntry(id: String): DiaryEntry? = diaryDao.getById(id)
    suspend fun getAllOnce(): List<DiaryEntry> = diaryDao.getAllOnce()
    suspend fun getDraft(): DiaryEntry? = diaryDao.getDraft()
    suspend fun getMediaOnce(): List<MediaAttachment> = mediaDao.getAllOnce()

    suspend fun saveEntry(entry: DiaryEntry, tags: List<String>) {
        diaryDao.upsert(entry.copy(updatedAt = System.currentTimeMillis()))
        tagDao.clearRefsForEntry(entry.id)
        tags.forEach { name ->
            val existing = tagDao.findByName(name)
            val tag = existing ?: DiaryTag(id = UUID.randomUUID().toString(), name = name).also {
                tagDao.insert(it)
            }
            tagDao.crossRef(EntryTagCrossRef(entry.id, tag.id))
        }
    }

    suspend fun deleteEntry(entry: DiaryEntry) { diaryDao.delete(entry) }

    suspend fun toggleFavourite(entry: DiaryEntry) {
        diaryDao.upsert(entry.copy(isFavourite = !entry.isFavourite, updatedAt = System.currentTimeMillis()))
    }

    /** Sets today's (or any day's) mood on the latest entry of that day, or creates a quick check-in entry. */
    suspend fun setMoodForDate(date: String, mood: Mood) {
        val target = diaryDao.getByDate(date).firstOrNull()
        if (target != null) {
            diaryDao.upsert(target.copy(moodId = mood.id, updatedAt = System.currentTimeMillis()))
        } else {
            diaryDao.upsert(
                DiaryEntry(
                    title = "Feeling ${mood.name.lowercase()}",
                    content = "",
                    entryDate = date,
                    moodId = mood.id
                )
            )
        }
    }

    suspend fun saveDraft(entry: DiaryEntry) {
        diaryDao.upsert(entry.copy(isDraft = true, updatedAt = System.currentTimeMillis()))
    }

    suspend fun attachMedia(attachment: MediaAttachment) = mediaDao.insert(attachment)
    suspend fun removeMedia(attachment: MediaAttachment) = mediaDao.delete(attachment)
    suspend fun tagsForEntry(entryId: String): List<DiaryTag> = tagDao.tagsForEntry(entryId)
    fun observeAllTags(): Flow<List<DiaryTag>> = tagDao.observeAll()
    suspend fun allTagsOnce(): List<DiaryTag> = tagDao.getAllOnce()
}

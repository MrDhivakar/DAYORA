package online.dhiva404.dayora.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import online.dhiva404.dayora.database.DiaryDao
import online.dhiva404.dayora.database.Mood
import online.dhiva404.dayora.database.MoodDao

class MoodRepository(private val moodDao: MoodDao, private val diaryDao: DiaryDao) {

    val defaultMoods = listOf(
        Mood("happy", "Happy", "😊", "#F6C453"),
        Mood("sad", "Sad", "😢", "#6C8EBF"),
        Mood("angry", "Angry", "😠", "#D9534F"),
        Mood("excited", "Excited", "🤩", "#F0AD4E"),
        Mood("calm", "Calm", "😌", "#5CB85C"),
        Mood("stressed", "Stressed", "😰", "#9B59B6"),
        Mood("grateful", "Grateful", "🙏", "#E67E22"),
        Mood("neutral", "Neutral", "😐", "#95A5A6")
    )

    suspend fun seedIfNeeded() {
        if (moodDao.getAll().isEmpty()) moodDao.upsertAll(defaultMoods)
    }

    fun observeMoods(): Flow<List<Mood>> = moodDao.observeAll()

    fun monthlyMoodCounts(monthPrefix: String): Flow<Map<String, Int>> =
        diaryDao.observeByMonth(monthPrefix).map { entries ->
            entries.mapNotNull { it.moodId }.groupingBy { it }.eachCount()
        }
}
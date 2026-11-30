package online.dhiva404.dayora.core

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import online.dhiva404.dayora.data.DiaryRepository
import online.dhiva404.dayora.data.MediaRepository
import online.dhiva404.dayora.data.MoodRepository
import online.dhiva404.dayora.data.SecurityPreferences
import online.dhiva404.dayora.database.DayoraDatabase
import online.dhiva404.dayora.media.MediaManager
import online.dhiva404.dayora.security.KeystoreManager
import online.dhiva404.dayora.security.LockManager

private val Context.dataStore by preferencesDataStore(name = "dayora_prefs")

class AppContainer(private val context: Context) {

    val keystoreManager = KeystoreManager(context)
    val securityPreferences = SecurityPreferences(context.dataStore)
    val lockManager = LockManager(securityPreferences, keystoreManager)
    val mediaManager = MediaManager(context)

    val database: DayoraDatabase by lazy {
        val passphrase = keystoreManager.getOrCreateDbPassphrase()
        DayoraDatabase.build(context, passphrase)
    }

    val diaryRepository by lazy { DiaryRepository(database.diaryDao(), database.tagDao(), database.mediaDao()) }
    val moodRepository by lazy { MoodRepository(database.moodDao(), database.diaryDao()) }
    val mediaRepository by lazy { MediaRepository(context, database.mediaDao(), mediaManager) }
}

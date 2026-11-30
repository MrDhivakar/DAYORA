package online.dhiva404.dayora.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Database(
    entities = [
        DiaryEntry::class,
        Mood::class,
        MediaAttachment::class,
        DiaryTag::class,
        EntryTagCrossRef::class,
        FavouriteEntity::class,
        BackupMetadataEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class DayoraDatabase : RoomDatabase() {
    abstract fun diaryDao(): DiaryDao
    abstract fun moodDao(): MoodDao
    abstract fun mediaDao(): MediaDao
    abstract fun tagDao(): TagDao
    abstract fun backupDao(): BackupDao

    companion object {
        fun build(context: Context, passphrase: ByteArray): DayoraDatabase {
            val factory = SupportOpenHelperFactory(passphrase)
            return Room.databaseBuilder(context, DayoraDatabase::class.java, "dayora.db")
                .openHelperFactory(factory)
                .fallbackToDestructiveMigration()
                .build()
        }
    }
}
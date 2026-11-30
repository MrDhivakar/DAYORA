package online.dhiva404.dayora.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import online.dhiva404.dayora.database.MediaAttachment
import online.dhiva404.dayora.database.MediaDao
import online.dhiva404.dayora.media.MediaManager

class MediaRepository(
    private val context: Context,
    private val mediaDao: MediaDao,
    private val mediaManager: MediaManager
) {
    fun observeForEntry(entryId: String): Flow<List<MediaAttachment>> = mediaDao.observeForEntry(entryId)

    suspend fun importImage(uri: android.net.Uri, entryId: String): MediaAttachment {
        val file = mediaManager.copyToAppStorage(uri, "images")
        val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
        val attachment = MediaAttachment(
            entryId = entryId,
            type = "IMAGE",
            filePath = file.absolutePath,
            mimeType = mime
        )
        mediaDao.insert(attachment)
        return attachment
    }

    suspend fun importVideo(uri: android.net.Uri, entryId: String): MediaAttachment {
        val file = mediaManager.copyToAppStorage(uri, "videos")
        val mime = context.contentResolver.getType(uri) ?: "video/mp4"
        val attachment = MediaAttachment(
            entryId = entryId,
            type = "VIDEO",
            filePath = file.absolutePath,
            mimeType = mime
        )
        mediaDao.insert(attachment)
        return attachment
    }

    suspend fun addAudio(filePath: String, entryId: String, durationMs: Long): MediaAttachment {
        val attachment = MediaAttachment(
            entryId = entryId,
            type = "AUDIO",
            filePath = filePath,
            mimeType = "audio/mp4",
            durationMs = durationMs
        )
        mediaDao.insert(attachment)
        return attachment
    }

    suspend fun delete(attachment: MediaAttachment) {
        mediaManager.deleteFile(attachment.filePath)
        mediaDao.delete(attachment)
    }
}
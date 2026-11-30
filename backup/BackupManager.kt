package online.dhiva404.dayora.backup

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.AesKeyStrength
import net.lingala.zip4j.model.enums.EncryptionMethod
import online.dhiva404.dayora.database.DiaryEntry
import online.dhiva404.dayora.database.DiaryTag
import online.dhiva404.dayora.database.MediaAttachment
import java.io.File
import java.util.UUID

@Serializable
data class BackupManifest(
    val format: String = "DAYORA_BACKUP",
    val version: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val entryCount: Int,
    val mediaCount: Int,
    val encrypted: Boolean
)

@Serializable
data class BackupData(
    val entries: List<DiaryEntry>,
    val media: List<MediaAttachment>,
    val tags: List<DiaryTag>,
    val entryTags: Map<String, List<String>>
)

data class RestorePreview(
    val manifest: BackupManifest,
    val newEntries: Int,
    val duplicateEntries: Int
)

object BackupManager {

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    suspend fun createBackup(
        context: Context,
        uri: Uri,
        entries: List<DiaryEntry>,
        media: List<MediaAttachment>,
        tags: List<DiaryTag>,
        entryTagNames: Map<String, List<String>>,
        password: String?
    ) = withContext(Dispatchers.IO) {
        val tempDir = File(context.cacheDir, "backup_${UUID.randomUUID()}").apply { mkdirs() }
        try {
            val data = BackupData(entries, media, tags, entryTagNames)
            File(tempDir, "data.json").writeText(json.encodeToString(data))
            val manifest = BackupManifest(
                entryCount = entries.size,
                mediaCount = media.size,
                encrypted = !password.isNullOrBlank()
            )
            File(tempDir, "manifest.json").writeText(json.encodeToString(manifest))

            val mediaDir = File(tempDir, "media").apply { mkdirs() }
            media.forEach { attachment ->
                val source = File(attachment.filePath)
                if (source.exists()) source.copyTo(File(mediaDir, source.name), overwrite = true)
            }

            val targetFile = File(context.cacheDir, "dayora_backup.zip")
            if (targetFile.exists()) targetFile.delete()

            val zipFile = ZipFile(targetFile)
            val params = ZipParameters().apply {
                if (!password.isNullOrBlank()) {
                    isEncryptFiles = true
                    encryptionMethod = EncryptionMethod.AES
                    aesKeyStrength = AesKeyStrength.KEY_STRENGTH_256
                }
            }
            if (!password.isNullOrBlank()) zipFile.setPassword(password.toCharArray())
            tempDir.listFiles()?.forEach { file ->
                if (file.isDirectory) zipFile.addFolder(file, params) else zipFile.addFile(file, params)
            }

            context.contentResolver.openOutputStream(uri)?.use { output ->
                targetFile.inputStream().use { input -> input.copyTo(output) }
            }
        } finally {
            tempDir.deleteRecursively()
            File(context.cacheDir, "dayora_backup.zip").delete()
        }
    }

    suspend fun inspectBackup(context: Context, uri: Uri, password: String?): RestorePreview =
        withContext(Dispatchers.IO) {
            val tempDir = extractToCache(context, uri, password)
            try {
                val manifestFile = File(tempDir, "manifest.json")
                if (!manifestFile.exists()) error("Not a DAYORA backup: manifest missing")
                val manifest = json.decodeFromString<BackupManifest>(manifestFile.readText())
                if (manifest.format != "DAYORA_BACKUP") error("Unsupported backup format")
                val dataFile = File(tempDir, "data.json")
                if (!dataFile.exists()) error("Backup data missing")
                val data = json.decodeFromString<BackupData>(dataFile.readText())
                RestorePreview(manifest, data.entries.size, 0)
            } finally {
                tempDir.deleteRecursively()
            }
        }

    suspend fun restore(
        context: Context,
        uri: Uri,
        password: String?,
        onExistingEntry: (DiaryEntry) -> Boolean,
        saveEntry: suspend (DiaryEntry, List<String>) -> Unit,
        saveMedia: suspend (MediaAttachment) -> Unit
    ) = withContext(Dispatchers.IO) {
        val tempDir = extractToCache(context, uri, password)
        try {
            val data = json.decodeFromString<BackupData>(File(tempDir, "data.json").readText())
            data.entries.forEach { entry ->
                if (!onExistingEntry(entry)) {
                    saveEntry(entry, data.entryTags[entry.id] ?: emptyList())
                }
            }
            val mediaDir = File(tempDir, "media")
            data.media.forEach { attachment ->
                val source = File(mediaDir, File(attachment.filePath).name)
                if (source.exists()) {
                    val targetDir = File(context.filesDir, "media/restored").apply { mkdirs() }
                    val target = File(targetDir, source.name)
                    source.copyTo(target, overwrite = true)
                    saveMedia(attachment.copy(filePath = target.absolutePath))
                }
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }

    private fun extractToCache(context: Context, uri: Uri, password: String?): File {
        val zipFile = File(context.cacheDir, "restore_${UUID.randomUUID()}.zip")
        context.contentResolver.openInputStream(uri)?.use { input ->
            zipFile.outputStream().use { output -> input.copyTo(output) }
        } ?: error("Cannot read backup file")

        val targetDir = File(context.cacheDir, "restore_${UUID.randomUUID()}").apply { mkdirs() }
        val zip = ZipFile(zipFile)
        if (zip.isEncrypted) {
            if (password.isNullOrBlank()) {
                zipFile.delete()
                error("Backup is password protected")
            }
            zip.setPassword(password.toCharArray())
        }
        zip.extractAll(targetDir.absolutePath)
        zipFile.delete()
        return targetDir
    }
}
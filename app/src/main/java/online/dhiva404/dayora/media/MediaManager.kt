package online.dhiva404.dayora.media

import android.content.Context
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import java.io.File
import java.util.UUID

class MediaManager(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var currentAudioFile: File? = null

    fun copyToAppStorage(uri: Uri, folder: String): File {
        val dir = File(context.filesDir, "media/$folder").apply { mkdirs() }
        val ext = context.contentResolver.getType(uri)?.substringAfterLast('/') ?: "bin"
        val file = File(dir, "${UUID.randomUUID()}.$ext")
        context.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
        return file
    }

    fun startRecording(): File {
        val dir = File(context.filesDir, "media/audio").apply { mkdirs() }
        val file = File(dir, "${UUID.randomUUID()}.m4a")
        recorder = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }).apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
        currentAudioFile = file
        return file
    }

    fun stopRecording(): File? {
        val file = currentAudioFile
        recorder?.runCatching { stop() }
        recorder?.release()
        recorder = null
        currentAudioFile = null
        return file
    }

    fun deleteFile(path: String) { runCatching { File(path).delete() } }
}

package online.dhiva404.dayora.export

import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import online.dhiva404.dayora.database.DiaryEntry
import online.dhiva404.dayora.database.MediaAttachment
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@Serializable
data class ExportEntry(
    val id: String,
    val title: String,
    val content: String,
    val entryDate: String,
    val createdAt: Long,
    val updatedAt: Long,
    val moodId: String?,
    val isFavourite: Boolean
)

object ExportManager {

    private val json = Json { prettyPrint = true }

    suspend fun exportTxt(context: Context, uri: Uri, entries: List<DiaryEntry>) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { writer ->
            entries.forEach { entry ->
                writer.write("${entry.entryDate} — ${entry.title}\n")
                writer.write("Mood: ${entry.moodId ?: "none"}\n")
                writer.write(entry.content)
                writer.write("\n\n----------------------------------------\n\n")
            }
        }
    }

    suspend fun exportJson(context: Context, uri: Uri, entries: List<DiaryEntry>) = withContext(Dispatchers.IO) {
        val payload = entries.map {
            ExportEntry(it.id, it.title, it.content, it.entryDate, it.createdAt, it.updatedAt, it.moodId, it.isFavourite)
        }
        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
            it.write(json.encodeToString(payload))
        }
    }

    suspend fun exportCsv(context: Context, uri: Uri, entries: List<DiaryEntry>) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { writer ->
            writer.write("id,title,content,date,createdAt,mood,favourite\n")
            entries.forEach { e ->
                writer.write(
                    listOf(
                        e.id, csvEscape(e.title), csvEscape(e.content), e.entryDate,
                        e.createdAt.toString(), e.moodId ?: "", e.isFavourite.toString()
                    ).joinToString(",") + "\n"
                )
            }
        }
    }

    suspend fun exportPdf(context: Context, uri: Uri, entries: List<DiaryEntry>) = withContext(Dispatchers.IO) {
        val document = PdfDocument()
        val paint = Paint().apply { textSize = 12f }
        val titlePaint = TextPaint().apply { textSize = 18f; isFakeBoldText = true }
        val margin = 40
        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
        var canvas = page.canvas
        var y = 50f

        fun newPageIfNeeded(required: Float) {
            if (y + required > 800) {
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
                canvas = page.canvas
                y = 50f
            }
        }

        entries.forEach { entry ->
            newPageIfNeeded(40f)
            canvas.drawText("${entry.entryDate} — ${entry.title}", margin.toFloat(), y, titlePaint)
            y += 24f
            val layout = StaticLayout.Builder.obtain(
                entry.content, 0, entry.content.length, paint, 515
            ).setAlignment(Layout.Alignment.ALIGN_NORMAL).build()
            newPageIfNeeded(layout.height.toFloat())
            canvas.save()
            canvas.translate(margin.toFloat(), y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 30f
        }
        document.finishPage(page)
        context.contentResolver.openOutputStream(uri)?.use { document.writeTo(it) }
        document.close()
    }

    suspend fun exportDocx(context: Context, uri: Uri, entries: List<DiaryEntry>) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri)?.use { output ->
            ZipOutputStream(output).use { zip ->
                zip.putNextEntry(ZipEntry("[Content_Types].xml"))
                zip.write(
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                    <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                    <Default Extension="xml" ContentType="application/xml"/>
                    <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
                    </Types>""".trimIndent().toByteArray()
                )
                zip.closeEntry()

                zip.putNextEntry(ZipEntry("_rels/.rels"))
                zip.write(
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                    <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
                    </Relationships>""".trimIndent().toByteArray()
                )
                zip.closeEntry()

                val body = buildString {
                    append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>""")
                    entries.forEach { entry ->
                        append("""<w:p><w:r><w:rPr><w:b/><w:sz w:val="32"/></w:rPr><w:t>${escapeXml(entry.title)}</w:t></w:r></w:p>""")
                        append("""<w:p><w:r><w:rPr><w:i/></w:rPr><w:t>${escapeXml(entry.entryDate)}</w:t></w:r></w:p>""")
                        entry.content.split("\n").forEach { line ->
                            append("""<w:p><w:r><w:t>${escapeXml(line)}</w:t></w:r></w:p>""")
                        }
                        append("""<w:p/>""")
                    }
                    append("</w:body></w:document>")
                }
                zip.putNextEntry(ZipEntry("word/document.xml"))
                zip.write(body.toByteArray())
                zip.closeEntry()

                zip.putNextEntry(ZipEntry("word/_rels/document.xml.rels"))
                zip.write(
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"/>""".trimIndent().toByteArray()
                )
                zip.closeEntry()
            }
        }
    }

    private fun csvEscape(value: String): String =
        "\"${value.replace("\"", "\"\"")}\""

    private fun escapeXml(value: String): String =
        value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            .replace("\"", "&quot;").replace("'", "&apos;")
}
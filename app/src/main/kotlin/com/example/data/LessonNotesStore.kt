package com.example.data

import com.example.desktop.Context
import com.example.desktop.Uri
import com.example.desktop.graphics.Bitmap
import com.example.desktop.graphics.ImageUtil
import com.example.model.Appointment
import com.example.model.LessonNoteAttachment
import com.example.model.cleanSchoolText
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

/**
 * Local private store for quick per-lesson notes and whiteboard photos.
 * Desktop version stores everything inside %APPDATA%\AgendaPlus\lesson_notes.
 */
object LessonNotesStore {
    private const val DIR_NAME = "lesson_notes"
    private const val INDEX_FILENAME = "notes_index.json"
    private const val MAX_PHOTO_DIM_PX = 1920

    fun directory(context: Context): File = File(context.filesDir, DIR_NAME).apply { mkdirs() }

    private fun indexFile(context: Context): File = File(directory(context), INDEX_FILENAME)

    fun photoFile(context: Context, fileName: String): File = File(directory(context), fileName)

    fun loadNotes(context: Context): List<LessonNoteAttachment> {
        val file = indexFile(context)
        if (!file.exists() || file.length() == 0L) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                    add(
                        LessonNoteAttachment(
                            id = id,
                            subjectCode = o.optString("subjectCode", ""),
                            subjectName = o.optString("subjectName", ""),
                            dateIso = o.optString("dateIso", ""),
                            appointmentId = o.optLong("appointmentId", 0L),
                            lessonTitle = o.optString("lessonTitle", ""),
                            noteText = o.optString("noteText", ""),
                            photoFileName = o.optString("photoFileName", "").takeIf { it.isNotBlank() },
                            createdAtMs = o.optLong("createdAtMs", 0L)
                        )
                    )
                }
            }.sortedByDescending { it.createdAtMs }
        }.getOrDefault(emptyList())
    }

    private fun saveNotes(context: Context, notes: List<LessonNoteAttachment>) {
        val arr = JSONArray()
        notes.forEach { n ->
            arr.put(
                JSONObject().apply {
                    put("id", n.id)
                    put("subjectCode", n.subjectCode)
                    put("subjectName", n.subjectName)
                    put("dateIso", n.dateIso)
                    put("appointmentId", n.appointmentId)
                    put("lessonTitle", n.lessonTitle)
                    put("noteText", n.noteText)
                    put("photoFileName", n.photoFileName ?: "")
                    put("createdAtMs", n.createdAtMs)
                }
            )
        }
        indexFile(context).writeText(arr.toString(), Charsets.UTF_8)
    }

    fun addTextNote(
        context: Context,
        appointment: Appointment,
        noteText: String
    ): Result<LessonNoteAttachment> = runCatching {
        val trimmed = noteText.trim()
        require(trimmed.isNotEmpty()) { "Notitie mag niet leeg zijn." }
        val entry = LessonNoteAttachment(
            id = UUID.randomUUID().toString(),
            subjectCode = appointment.subjectCode.trim().lowercase(Locale.ROOT),
            subjectName = appointment.subjectName.cleanSchoolText()
                ?: appointment.title.cleanSchoolText()
                ?: "Les",
            dateIso = appointment.dateIso,
            appointmentId = appointment.id,
            lessonTitle = appointment.title.cleanSchoolText() ?: appointment.subjectName,
            noteText = trimmed,
            photoFileName = null,
            createdAtMs = System.currentTimeMillis()
        )
        val updated = listOf(entry) + loadNotes(context)
        saveNotes(context, updated)
        entry
    }

    fun addPhotoNote(
        context: Context,
        appointment: Appointment,
        uri: Uri,
        caption: String = ""
    ): Result<LessonNoteAttachment> = runCatching {
        val tempFile = File.createTempFile("lesson_wb_", ".tmp", context.cacheDir)
        try {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: error("Kan de geselecteerde bordfoto niet openen.")
            inputStream.use { input ->
                FileOutputStream(tempFile).use { output -> input.copyTo(output) }
            }
            if (!tempFile.exists() || tempFile.length() <= 0L) {
                error("Geselecteerde afbeelding is leeg.")
            }
            val bitmap = ImageUtil.decodeUpright(tempFile, MAX_PHOTO_DIM_PX, MAX_PHOTO_DIM_PX)
                ?: error("Kan foto niet decoderen.")
            val fileName = "note_${UUID.randomUUID()}.jpg"
            FileOutputStream(photoFile(context, fileName)).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
            val entry = LessonNoteAttachment(
                id = UUID.randomUUID().toString(),
                subjectCode = appointment.subjectCode.trim().lowercase(Locale.ROOT),
                subjectName = appointment.subjectName.cleanSchoolText()
                    ?: appointment.title.cleanSchoolText()
                    ?: "Les",
                dateIso = appointment.dateIso,
                appointmentId = appointment.id,
                lessonTitle = appointment.title.cleanSchoolText() ?: appointment.subjectName,
                noteText = caption.trim().ifBlank { "Bordfoto • ${appointment.dateIso.ifBlank { "Les" }}" },
                photoFileName = fileName,
                createdAtMs = System.currentTimeMillis()
            )
            val updated = listOf(entry) + loadNotes(context)
            saveNotes(context, updated)
            entry
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    fun addBitmapPhotoNote(
        context: Context,
        appointment: Appointment,
        bitmap: Bitmap,
        caption: String = ""
    ): Result<LessonNoteAttachment> = runCatching {
        val scaled = if (bitmap.width > MAX_PHOTO_DIM_PX || bitmap.height > MAX_PHOTO_DIM_PX) {
            val ratio = minOf(MAX_PHOTO_DIM_PX.toFloat() / bitmap.width, MAX_PHOTO_DIM_PX.toFloat() / bitmap.height)
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * ratio).toInt().coerceAtLeast(1),
                (bitmap.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else bitmap
        val fileName = "note_${UUID.randomUUID()}.jpg"
        FileOutputStream(photoFile(context, fileName)).use { fos ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 88, fos)
        }
        val entry = LessonNoteAttachment(
            id = UUID.randomUUID().toString(),
            subjectCode = appointment.subjectCode.trim().lowercase(Locale.ROOT),
            subjectName = appointment.subjectName.cleanSchoolText()
                ?: appointment.title.cleanSchoolText()
                ?: "Les",
            dateIso = appointment.dateIso,
            appointmentId = appointment.id,
            lessonTitle = appointment.title.cleanSchoolText() ?: appointment.subjectName,
            noteText = caption.trim().ifBlank { "Bordfoto" },
            photoFileName = fileName,
            createdAtMs = System.currentTimeMillis()
        )
        val updated = listOf(entry) + loadNotes(context)
        saveNotes(context, updated)
        entry
    }

    fun deleteNote(context: Context, noteId: String): List<LessonNoteAttachment> {
        val current = loadNotes(context)
        val target = current.firstOrNull { it.id == noteId }
        if (target?.photoFileName != null) {
            runCatching { photoFile(context, target.photoFileName).delete() }
        }
        val remaining = current.filterNot { it.id == noteId }
        saveNotes(context, remaining)
        return remaining
    }

    fun loadPhotoBitmap(
        context: Context,
        photoFileName: String?,
        maxWidth: Int = 1200,
        maxHeight: Int = 1200
    ): Bitmap? {
        if (photoFileName.isNullOrBlank()) return null
        val file = photoFile(context, photoFileName)
        if (!file.exists() || file.length() == 0L) return null
        return ImageUtil.decodeUpright(file, maxWidth, maxHeight)
    }

    fun matchesSubject(note: LessonNoteAttachment, subjectCode: String, subjectName: String): Boolean {
        val cleanCode = subjectCode.trim().lowercase(Locale.ROOT)
        val cleanName = subjectName.trim().lowercase(Locale.ROOT)
        val noteCode = note.subjectCode.trim().lowercase(Locale.ROOT)
        val noteName = note.subjectName.trim().lowercase(Locale.ROOT)
        return (cleanCode.isNotBlank() && noteCode == cleanCode) ||
            (cleanName.isNotBlank() && (noteName == cleanName || noteName.contains(cleanName) || cleanName.contains(noteName)))
    }
}

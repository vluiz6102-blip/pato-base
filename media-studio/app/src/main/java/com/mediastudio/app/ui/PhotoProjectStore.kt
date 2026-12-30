package com.mediastudio.app.ui

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SavedPhotoProject(
    val id: String,
    val name: String,
    val sourcePath: String,
    val brightness: Float,
    val contrast: Float,
    val saturation: Float,
    val temperature: Float,
    val tint: Float,
    val rotationDegrees: Int,
    val cropRatio: Float,
    val createdAt: Long
)

object PhotoProjectStore {
    private const val PREFS = "media_studio_photo_projects"
    private const val KEY_PROJECTS = "items"

    fun load(context: Context): List<SavedPhotoProject> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_PROJECTS, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val path = item.optString("sourcePath")
                    if (path.isBlank() || !File(path).exists()) continue
                    add(
                        SavedPhotoProject(
                            id = item.optString("id"),
                            name = item.optString("name", "Projeto de foto"),
                            sourcePath = path,
                            brightness = item.optDouble("brightness", 0.0).toFloat(),
                            contrast = item.optDouble("contrast", 1.0).toFloat(),
                            saturation = item.optDouble("saturation", 1.0).toFloat(),
                            temperature = item.optDouble("temperature", 0.0).toFloat(),
                            tint = item.optDouble("tint", 0.0).toFloat(),
                            rotationDegrees = item.optInt("rotationDegrees", 0),
                            cropRatio = item.optDouble("cropRatio", 0.0).toFloat(),
                            createdAt = item.optLong("createdAt", 0L)
                        )
                    )
                }
            }.sortedByDescending { it.createdAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun save(
        context: Context,
        sourceUri: Uri,
        existingId: String?,
        brightness: Float,
        contrast: Float,
        saturation: Float,
        temperature: Float,
        tint: Float,
        rotationDegrees: Int = 0,
        cropRatio: Float = 0f
    ): SavedPhotoProject {
        val now = System.currentTimeMillis()
        val id = existingId ?: now.toString()
        val directory = File(context.filesDir, "projects").apply { mkdirs() }
        val source = File(directory, "photo_$id.original")
        if (!source.exists() || source.length() == 0L) {
            val input = context.contentResolver.openInputStream(sourceUri)
                ?: throw IllegalStateException("Não foi possível ler a imagem original.")
            input.use { stream -> source.outputStream().buffered().use { stream.copyTo(it) } }
        }
        if (source.length() == 0L) {
            source.delete()
            throw IllegalStateException("O arquivo do projeto ficou vazio.")
        }
        val project = SavedPhotoProject(
            id = id,
            name = "Foto " + SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(now)),
            sourcePath = source.absolutePath,
            brightness = brightness,
            contrast = contrast,
            saturation = saturation,
            temperature = temperature,
            tint = tint,
            rotationDegrees = rotationDegrees,
            cropRatio = cropRatio,
            createdAt = now
        )
        val projects = load(context).filterNot { it.id == id } + project
        val array = JSONArray()
        projects.forEach { item ->
            array.put(
                JSONObject()
                    .put("id", item.id)
                    .put("name", item.name)
                    .put("sourcePath", item.sourcePath)
                    .put("brightness", item.brightness.toDouble())
                    .put("contrast", item.contrast.toDouble())
                    .put("saturation", item.saturation.toDouble())
                    .put("temperature", item.temperature.toDouble())
                    .put("tint", item.tint.toDouble())
                    .put("rotationDegrees", item.rotationDegrees)
                    .put("cropRatio", item.cropRatio.toDouble())
                    .put("createdAt", item.createdAt)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_PROJECTS, array.toString()).apply()
        return project
    }
    @Synchronized
    fun delete(context: Context, id: String): Boolean {
        val all = load(context)
        val removed = all.firstOrNull { it.id == id } ?: return false
        val remaining = all.filterNot { it.id == id }
        val array = JSONArray()
        remaining.forEach { item ->
            array.put(
                JSONObject()
                    .put("id", item.id)
                    .put("name", item.name)
                    .put("sourcePath", item.sourcePath)
                    .put("brightness", item.brightness.toDouble())
                    .put("contrast", item.contrast.toDouble())
                    .put("saturation", item.saturation.toDouble())
                    .put("temperature", item.temperature.toDouble())
                    .put("tint", item.tint.toDouble())
                    .put("rotationDegrees", item.rotationDegrees)
                    .put("cropRatio", item.cropRatio.toDouble())
                    .put("createdAt", item.createdAt)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_PROJECTS, array.toString()).apply()
        if (remaining.none { it.sourcePath == removed.sourcePath }) {
            File(removed.sourcePath).delete()
        }
        return true
    }

}

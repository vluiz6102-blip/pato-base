package com.mediastudio.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SavedVideoProject(
    val id: String,
    val name: String,
    val sourceUris: List<String>,
    val startMs: Long,
    val endMs: Long,
    val brightness: Float,
    val contrast: Float,
    val saturation: Float,
    val speed: Float,
    val rotationDegrees: Int,
    val overlayText: String,
    val outputHeight: Int,
    val outputFps: Int,
    val muteAudio: Boolean,
    val aiOutputEdge: Int,
    val createdAt: Long
)

object VideoProjectStore {
    private const val PREFS = "media_studio_video_projects"
    private const val KEY_PROJECTS = "items"

    fun load(context: Context): List<SavedVideoProject> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_PROJECTS, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val sourcesArray = item.optJSONArray("sourceUris") ?: JSONArray()
                    val sources = buildList {
                        for (sourceIndex in 0 until sourcesArray.length()) {
                            val uri = sourcesArray.optString(sourceIndex)
                            if (uri.isNotBlank()) add(uri)
                        }
                    }
                    if (sources.isEmpty() || sources.any { !canReadSource(context, it) }) continue
                    add(
                        SavedVideoProject(
                            id = item.optString("id"),
                            name = item.optString("name", "Projeto de vídeo"),
                            sourceUris = sources,
                            startMs = item.optLong("startMs", 0L),
                            endMs = item.optLong("endMs", 0L),
                            brightness = item.optDouble("brightness", 0.0).toFloat(),
                            contrast = item.optDouble("contrast", 0.0).toFloat(),
                            saturation = item.optDouble("saturation", 1.0).toFloat(),
                            speed = item.optDouble("speed", 1.0).toFloat(),
                            rotationDegrees = item.optInt("rotationDegrees", 0),
                            overlayText = item.optString("overlayText", ""),
                            outputHeight = item.optInt("outputHeight", 0),
                            outputFps = item.optInt("outputFps", 30),
                            muteAudio = item.optBoolean("muteAudio", false),
                            aiOutputEdge = item.optInt("aiOutputEdge", 1920),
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
        uris: List<Uri>,
        existingId: String?,
        startMs: Long,
        endMs: Long,
        brightness: Float,
        contrast: Float,
        saturation: Float,
        speed: Float,
        rotationDegrees: Int,
        overlayText: String,
        outputHeight: Int,
        outputFps: Int,
        muteAudio: Boolean,
        aiOutputEdge: Int = 1920
    ): SavedVideoProject {
        require(uris.isNotEmpty()) { "Adicione pelo menos um vídeo ao projeto." }
        uris.forEach { uri ->
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // The original picker may have supplied a temporary grant.
                // The project still saves its URI, but Android may later revoke access.
            } catch (_: IllegalArgumentException) {
                // Some content providers do not offer persistable grants.
            }
        }

        val now = System.currentTimeMillis()
        val id = existingId ?: now.toString()
        val project = SavedVideoProject(
            id = id,
            name = "Vídeo " + SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(now)),
            sourceUris = uris.map(Uri::toString),
            startMs = startMs.coerceAtLeast(0L),
            endMs = endMs.coerceAtLeast(0L),
            brightness = brightness,
            contrast = contrast,
            saturation = saturation,
            speed = speed.coerceIn(0.25f, 4f),
            rotationDegrees = rotationDegrees,
            overlayText = overlayText,
            outputHeight = outputHeight,
            outputFps = outputFps,
            muteAudio = muteAudio,
            aiOutputEdge = aiOutputEdge.coerceIn(1280, 3840),
            createdAt = now
        )

        val projects = load(context).filterNot { it.id == id } + project
        val array = JSONArray()
        projects.forEach { item ->
            val sourceArray = JSONArray()
            item.sourceUris.forEach(sourceArray::put)
            array.put(
                JSONObject()
                    .put("id", item.id)
                    .put("name", item.name)
                    .put("sourceUris", sourceArray)
                    .put("startMs", item.startMs)
                    .put("endMs", item.endMs)
                    .put("brightness", item.brightness.toDouble())
                    .put("contrast", item.contrast.toDouble())
                    .put("saturation", item.saturation.toDouble())
                    .put("speed", item.speed.toDouble())
                    .put("rotationDegrees", item.rotationDegrees)
                    .put("overlayText", item.overlayText)
                    .put("outputHeight", item.outputHeight)
                    .put("outputFps", item.outputFps)
                    .put("muteAudio", item.muteAudio)
                    .put("aiOutputEdge", item.aiOutputEdge)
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
            val sources = JSONArray()
            item.sourceUris.forEach(sources::put)
            array.put(
                JSONObject()
                    .put("id", item.id)
                    .put("name", item.name)
                    .put("sourceUris", sources)
                    .put("startMs", item.startMs)
                    .put("endMs", item.endMs)
                    .put("brightness", item.brightness.toDouble())
                    .put("contrast", item.contrast.toDouble())
                    .put("saturation", item.saturation.toDouble())
                    .put("speed", item.speed.toDouble())
                    .put("rotationDegrees", item.rotationDegrees)
                    .put("overlayText", item.overlayText)
                    .put("outputHeight", item.outputHeight)
                    .put("outputFps", item.outputFps)
                    .put("muteAudio", item.muteAudio)
                    .put("aiOutputEdge", item.aiOutputEdge)
                    .put("createdAt", item.createdAt)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_PROJECTS, array.toString()).apply()
        removed.sourceUris.distinct().forEach { raw ->
            val stillUsed = remaining.any { raw in it.sourceUris }
            if (!stillUsed) {
                try {
                    context.contentResolver.releasePersistableUriPermission(
                        Uri.parse(raw), Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {}
            }
        }
        return true
    }

    private fun canReadSource(context: Context, rawUri: String): Boolean = try {
        context.contentResolver.openAssetFileDescriptor(Uri.parse(rawUri), "r")?.use { true } ?: false
    } catch (_: Exception) {
        false
    }

}

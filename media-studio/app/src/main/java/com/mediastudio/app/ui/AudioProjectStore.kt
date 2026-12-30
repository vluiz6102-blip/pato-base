package com.mediastudio.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SavedAudioProject(
    val id:String,
    val name:String,
    val sourceUri:String,
    val bass:Float,
    val spatial:Float,
    val clarity:Float,
    val dynamics:Float,
    val noiseReduction:Float,
    val createdAt:Long
)

object AudioProjectStore {
    private const val PREFS="media_studio_audio_projects"
    private const val KEY="items"

    fun load(context:Context):List<SavedAudioProject>{
        val raw=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).getString(KEY,"[]") ?: "[]"
        return try{
            val array=JSONArray(raw)
            buildList{
                for(index in 0 until array.length()){
                    val item=array.optJSONObject(index) ?: continue
                    val uri=item.optString("sourceUri")
                    if(uri.isBlank() || !canRead(context,uri))continue
                    add(SavedAudioProject(
                        id=item.optString("id"),
                        name=item.optString("name","Projeto de áudio"),
                        sourceUri=uri,
                        bass=item.optDouble("bass",0.45).toFloat(),
                        spatial=item.optDouble("spatial",0.35).toFloat(),
                        clarity=item.optDouble("clarity",0.35).toFloat(),
                        dynamics=item.optDouble("dynamics",0.45).toFloat(),
                        noiseReduction=item.optDouble("noiseReduction",0.0).toFloat(),
                        createdAt=item.optLong("createdAt",0L)
                    ))
                }
            }.sortedByDescending{it.createdAt}
        }catch(_:Exception){emptyList()}
    }

    @Synchronized
    fun save(
        context:Context,
        uri:Uri,
        existingId:String?,
        bass:Float,
        spatial:Float,
        clarity:Float,
        dynamics:Float,
        noiseReduction:Float = 0f
    ):SavedAudioProject{
        try{
            context.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }catch(_:SecurityException){
            if(!canRead(context,uri.toString()))throw IllegalStateException("O Android não manteve acesso à faixa. Importe novamente usando o seletor de documentos.")
        }catch(_:IllegalArgumentException){
            if(!canRead(context,uri.toString()))throw IllegalStateException("O provedor do arquivo não permite manter acesso à faixa.")
        }
        val now=System.currentTimeMillis()
        val id=existingId ?: now.toString()
        val project=SavedAudioProject(
            id=id,
            name="Áudio "+SimpleDateFormat("dd/MM HH:mm",Locale.getDefault()).format(Date(now)),
            sourceUri=uri.toString(),
            bass=bass,
            spatial=spatial,
            clarity=clarity,
            dynamics=dynamics,
            noiseReduction=noiseReduction.coerceIn(0f,1f),
            createdAt=now
        )
        val all=load(context).filterNot{it.id==id}+project
        val array=JSONArray()
        all.forEach{item->
            array.put(JSONObject()
                .put("id",item.id)
                .put("name",item.name)
                .put("sourceUri",item.sourceUri)
                .put("bass",item.bass.toDouble())
                .put("spatial",item.spatial.toDouble())
                .put("clarity",item.clarity.toDouble())
                .put("dynamics",item.dynamics.toDouble())
                .put("noiseReduction",item.noiseReduction.toDouble())
                .put("createdAt",item.createdAt))
        }
        context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().putString(KEY,array.toString()).apply()
        return project
    }

    private fun canRead(context:Context,rawUri:String):Boolean=try{
        context.contentResolver.openAssetFileDescriptor(Uri.parse(rawUri),"r")?.use{true} ?: false
    }catch(_:Exception){false}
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
                    .put("sourceUri", item.sourceUri)
                    .put("bass", item.bass.toDouble())
                    .put("spatial", item.spatial.toDouble())
                    .put("clarity", item.clarity.toDouble())
                    .put("dynamics", item.dynamics.toDouble())
                    .put("noiseReduction", item.noiseReduction.toDouble())
                    .put("createdAt", item.createdAt)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, array.toString()).apply()
        if (remaining.none { it.sourceUri == removed.sourceUri }) {
            try {
                context.contentResolver.releasePersistableUriPermission(
                    Uri.parse(removed.sourceUri), Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {}
        }
        return true
    }

}

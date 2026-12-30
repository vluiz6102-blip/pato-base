package com.mediastudio.app.ui

import com.mediastudio.app.ai.OfflinePhotoEnhancer
import com.mediastudio.app.ai.OfflineVideoEnhancer

import android.content.ContentValues
import android.content.Context
import android.app.ActivityManager
import android.media.AudioManager
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Virtualizer
import android.os.PowerManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.text.SpannableString
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Matrix
import java.io.ByteArrayInputStream
import androidx.exifinterface.media.ExifInterface
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.C
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.Composition
import androidx.media3.transformer.Effects
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.Presentation
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.effect.SpeedChangeEffect
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.TextOverlay
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.ui.PlayerView
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.io.File
import java.util.Date
import java.util.Locale

private enum class Page { HOME, PHOTO, VIDEO, AUDIO, TOOLS, PROJECTS, SMART }
private data class Module(val title:String,val detail:String,val page:Page)

@Composable
fun MediaStudioApp() {
 var page by remember { mutableStateOf(Page.HOME) }
 var photoUri by remember { mutableStateOf<android.net.Uri?>(null) }
 var videoUri by remember { mutableStateOf<android.net.Uri?>(null) }
 var videoUris by remember { mutableStateOf<List<android.net.Uri>>(emptyList()) }
 var audioUri by remember { mutableStateOf<android.net.Uri?>(null) }
 var toolsUri by remember { mutableStateOf<android.net.Uri?>(null) }
 var toolsVideoUri by remember { mutableStateOf<android.net.Uri?>(null) }
 var toolsAudioUri by remember { mutableStateOf<android.net.Uri?>(null) }
 var selectedPhotoProject by remember { mutableStateOf<SavedPhotoProject?>(null) }
 var selectedVideoProject by remember { mutableStateOf<SavedVideoProject?>(null) }
 var selectedAudioProject by remember { mutableStateOf<SavedAudioProject?>(null) }
 val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if(uri!=null){photoUri=uri;selectedPhotoProject=null;page=Page.PHOTO} }
 val context=LocalContext.current
 val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if(uri!=null){persistVideoUri(context,uri);videoUri=uri;videoUris=listOf(uri);selectedVideoProject=null;page=Page.VIDEO} }
 val multiVideoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris -> if(uris.isNotEmpty()){uris.forEach{persistVideoUri(context,it)};videoUris=uris;videoUri=uris.first();selectedVideoProject=null;page=Page.VIDEO} }
 val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if(uri!=null){persistVideoUri(context,uri);audioUri=uri;selectedAudioProject=null;page=Page.AUDIO} }
 val toolsPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> toolsUri=uri; page=Page.TOOLS }
 val toolsVideoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> toolsVideoUri=uri; page=Page.TOOLS }
 val toolsAudioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if(uri!=null){persistVideoUri(context,uri);toolsAudioUri=uri;page=Page.TOOLS} }
 Scaffold(containerColor=Color(0xFF090D18),bottomBar={
  NavigationBar(containerColor=Color(0xFF111827)) {
   NavigationBarItem(page==Page.HOME,{page=Page.HOME},{Text("⌂")},label={Text("Início")})
   NavigationBarItem(page==Page.PHOTO,{photoPicker.launch("image/*")},{Text("▧")},label={Text("Fotos")})
   NavigationBarItem(page==Page.VIDEO,{picker.launch(arrayOf("video/*"))},{Text("▷")},label={Text("Vídeos")})
   NavigationBarItem(page==Page.AUDIO,{audioPicker.launch(arrayOf("audio/*"))},{Text("♫")},label={Text("Áudio")})
  }
 }) { pad ->
  when(page) {
   Page.HOME -> Home(Modifier.padding(pad),{photoPicker.launch("image/*")},{picker.launch(arrayOf("video/*"))},{audioPicker.launch(arrayOf("audio/*"))},{page=it})
   Page.PHOTO -> PhotoLab(Modifier.padding(pad),photoUri,selectedPhotoProject,{photoPicker.launch("image/*")},{page=Page.HOME})
   Page.VIDEO -> VideoLab(Modifier.padding(pad),videoUri,videoUris,selectedVideoProject,{picker.launch(arrayOf("video/*"))},{multiVideoPicker.launch(arrayOf("video/*"))},{page=Page.HOME})
   Page.AUDIO -> AudioLab(Modifier.padding(pad),audioUri,selectedAudioProject,{audioPicker.launch(arrayOf("audio/*"))},{page=Page.HOME})
   Page.SMART -> SmartEngine(Modifier.padding(pad),{page=Page.HOME})
   Page.TOOLS -> MediaTools(Modifier.padding(pad),toolsUri,toolsVideoUri,toolsAudioUri,{toolsPicker.launch("image/*")},{toolsVideoPicker.launch("video/*")},{toolsAudioPicker.launch(arrayOf("audio/*"))},{page=Page.HOME})
   Page.PROJECTS -> ProjectsScreen(Modifier.padding(pad),{page=Page.HOME},{ saved -> selectedPhotoProject=saved;photoUri=android.net.Uri.fromFile(File(saved.sourcePath));page=Page.PHOTO },{ saved -> selectedVideoProject=saved;videoUris=saved.sourceUris.map{android.net.Uri.parse(it)};videoUri=videoUris.firstOrNull();page=Page.VIDEO },{ saved -> selectedAudioProject=saved;audioUri=android.net.Uri.parse(saved.sourceUri);page=Page.AUDIO })
   else -> ModuleScreen(Modifier.padding(pad),page.name.replace("_"," "),{page=Page.HOME})
  }
 }
}

@Composable private fun Home(modifier:Modifier,onPhoto:()->Unit,onVideo:()->Unit,onAudio:()->Unit,onPage:(Page)->Unit) {
 val modules=listOf(Module("Photo Lab","Edição e aprimoramento",Page.PHOTO),Module("Video Lab","Edição de vídeo",Page.VIDEO),Module("Audio Lab","Som e imersão",Page.AUDIO),Module("Media Tools","Utilitários",Page.TOOLS),Module("Meus projetos","Trabalhos e exportações",Page.PROJECTS),Module("Smart Engine","Desempenho inteligente",Page.SMART))
 Column(modifier.fillMaxSize().padding(20.dp)) {
  Text("MEDIA STUDIO",fontSize=25.sp,fontWeight=FontWeight.Black,color=Color.White)
  Text("Seu espaço de criação.",color=Color(0xFF9EABC2))
  Spacer(Modifier.height(22.dp))
  Box(Modifier.fillMaxWidth().height(174.dp).background(Brush.linearGradient(listOf(Color(0xFF263D83),Color(0xFF6847A8),Color(0xFF202B40))),RoundedCornerShape(26.dp)).padding(20.dp)) {
   Column(Modifier.align(Alignment.CenterStart)) {
    Text("CREATE WITHOUT LIMITS",color=Color(0xFFD7D0FF),fontSize=10.sp,fontWeight=FontWeight.Bold)
    Text("Dê vida às suas ideias.",color=Color.White,fontSize=24.sp,fontWeight=FontWeight.Bold)
    Spacer(Modifier.height(10.dp))
    Row { Button(onClick=onPhoto){Text("Editar foto")}; Spacer(Modifier.width(8.dp)); OutlinedButton(onClick=onVideo){Text("Vídeo")} }
   }
  }
  Spacer(Modifier.height(22.dp)); Text("SEU ESTÚDIO",color=Color(0xFF9EABC2),fontSize=11.sp,fontWeight=FontWeight.Bold)
  Spacer(Modifier.height(10.dp))
  LazyVerticalGrid(GridCells.Fixed(2),verticalArrangement=Arrangement.spacedBy(12.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
   items(modules) { m -> Card(onClick={if(m.page==Page.PHOTO)onPhoto() else if(m.page==Page.VIDEO)onVideo() else if(m.page==Page.AUDIO)onPage(Page.AUDIO) else onPage(m.page)},colors=CardDefaults.cardColors(containerColor=Color(0xFF151D2D)),shape=RoundedCornerShape(18.dp),modifier=Modifier.height(112.dp)) {
    Column(Modifier.fillMaxSize().padding(14.dp),verticalArrangement=Arrangement.Bottom) { Text(m.title,color=Color.White,fontWeight=FontWeight.SemiBold); Text(m.detail,color=Color(0xFF9EABC2),fontSize=11.sp) }
   } }
  }
 }
}


@OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable private fun VideoLab(modifier:Modifier,uri:android.net.Uri?,clips:List<android.net.Uri>,project:SavedVideoProject?,onPick:()->Unit,onPickMultiple:()->Unit,onBack:()->Unit){
 val context=LocalContext.current
 val scope=rememberCoroutineScope()
 val deviceProfile= remember(context){readDeviceProfile(context)}
 var durationMs by remember(uri){mutableLongStateOf(0L)}
 var startMs by remember(uri,project?.id){mutableFloatStateOf(project?.startMs?.toFloat() ?: 0f)}
 var endMs by remember(uri,project?.id){mutableFloatStateOf(project?.endMs?.toFloat() ?: 0f)}
 var videoBrightness by remember(uri,project?.id){mutableFloatStateOf(project?.brightness ?: 0f)}
 var videoContrast by remember(uri,project?.id){mutableFloatStateOf(project?.contrast ?: 0f)}
 var videoSaturation by remember(uri,project?.id){mutableFloatStateOf(project?.saturation ?: 1f)}
 var videoSpeed by remember(uri,project?.id){mutableFloatStateOf(project?.speed ?: 1f)}
 var videoRotation by remember(uri,project?.id){mutableIntStateOf(project?.rotationDegrees ?: 0)}
 var overlayText by remember(uri,project?.id){mutableStateOf(project?.overlayText ?: "")}
 var outputHeight by remember(uri,project?.id){mutableIntStateOf(project?.outputHeight ?: 0)}
 var outputFps by remember(uri,project?.id){mutableIntStateOf(project?.outputFps ?: 30)}
 var muteAudio by remember(uri,project?.id){mutableStateOf(project?.muteAudio ?: false)}
 var exporting by remember(uri){mutableStateOf(false)}
 var exportPercent by remember(uri){mutableIntStateOf(0)}
 var status by remember(uri){mutableStateOf("")}
 var activeTransformer by remember(uri){mutableStateOf<Transformer?>(null)}
 var outputFile by remember(uri){mutableStateOf<File?>(null)}
 var aiVideoRunning by remember(uri){mutableStateOf(false)}
 var aiVideoProgress by remember(uri){mutableIntStateOf(0)}
 var aiVideoStatus by remember(uri){mutableStateOf("")}
 var aiVideoJob by remember(uri){mutableStateOf<Job?>(null)}
 var aiVideoTransformer by remember(uri){mutableStateOf<Transformer?>(null)}
 var aiVideoOutput by remember(uri){mutableStateOf<File?>(null)}
 var aiVideoPrepared by remember(uri){mutableStateOf<OfflineVideoEnhancer.PreparedExport?>(null)}
 var aiVideoOutputEdge by remember(uri,project?.id){mutableIntStateOf(1920)}
 var orderedClips by remember(clips,project?.id){mutableStateOf(project?.sourceUris?.map{android.net.Uri.parse(it)} ?: clips)}
 var currentVideoProject by remember(uri,project?.id){mutableStateOf(project)}
 var savingVideoProject by remember{mutableStateOf(false)}
 val player=remember(context,uri){
  if(uri==null)null else ExoPlayer.Builder(context).build().apply{
   addListener(object:Player.Listener{
    override fun onPlaybackStateChanged(state:Int){
     if(state==Player.STATE_READY && duration>0L){durationMs=duration;if(endMs<=0f)endMs=duration.toFloat()}
    }
   })
   setMediaItem(MediaItem.fromUri(uri));prepare()
  }
 }
 val latestVideoTransformer=rememberUpdatedState(activeTransformer)
 val latestAiVideoTransformer=rememberUpdatedState(aiVideoTransformer)
 val latestVideoOutput=rememberUpdatedState(outputFile)
 val latestAiVideoOutput=rememberUpdatedState(aiVideoOutput)
 val latestAiVideoPrepared=rememberUpdatedState(aiVideoPrepared)
 DisposableEffect(Unit){
  onDispose{
   latestVideoTransformer.value?.cancel()
   latestAiVideoTransformer.value?.cancel()
   latestVideoOutput.value?.delete()
   latestAiVideoOutput.value?.delete()
   latestAiVideoPrepared.value?.close()
  }
 }
 DisposableEffect(player){onDispose{player?.release()}}
 LaunchedEffect(exporting,activeTransformer){
  while(exporting){
   val holder=ProgressHolder()
   val state=activeTransformer?.getProgress(holder)?:return@LaunchedEffect
   if(state==Transformer.PROGRESS_STATE_AVAILABLE)exportPercent=holder.progress
   delay(500)
  }
 }
 LaunchedEffect(aiVideoRunning,aiVideoTransformer){
  while(aiVideoRunning){
   val holder=ProgressHolder()
   val state=aiVideoTransformer?.getProgress(holder)
   if(state==Transformer.PROGRESS_STATE_AVAILABLE)aiVideoProgress=95+(holder.progress*5/100)
   delay(500)
  }
 }
 Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
  Row(verticalAlignment=Alignment.CenterVertically){
   TextButton(onClick=onBack){Text("← Voltar")}
   Text("VIDEO LAB",color=Color.White,fontWeight=FontWeight.Bold)
   Spacer(Modifier.weight(1f))
   TextButton(onClick=onPick,enabled=!exporting && !aiVideoRunning){Text("Abrir vídeo")}
  }
  if(uri==null || player==null){
   Box(Modifier.fillMaxWidth().height(280.dp),contentAlignment=Alignment.Center){
    Column(horizontalAlignment=Alignment.CenterHorizontally){Text("Escolha um vídeo para editar",color=Color.White);Button(onClick=onPick){Text("Selecionar vídeo")}}
   }
  }else{
   AndroidView(factory={vc->PlayerView(vc).apply{this.player=player;useController=true}},update={it.player=player},modifier=Modifier.fillMaxWidth().height(220.dp))
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
    OutlinedButton(onClick=onPick,enabled=!exporting && !aiVideoRunning,modifier=Modifier.weight(1f)){Text("Abrir um vídeo")}
    OutlinedButton(onClick=onPickMultiple,enabled=!exporting && !aiVideoRunning,modifier=Modifier.weight(1f)){Text("Selecionar vários")}
   }
   if(orderedClips.size>1){
    Text("JUNTAR VÍDEOS • ${orderedClips.size} clipes",color=Color(0xFFB7A4FF),fontWeight=FontWeight.Bold,fontSize=12.sp)
    orderedClips.forEachIndexed{index,clip->
     Row(Modifier.fillMaxWidth().background(Color(0xFF151D2D),RoundedCornerShape(10.dp)).padding(horizontal=10.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically){
      Text("${index+1}. ${clip.lastPathSegment ?: "Vídeo"}",color=Color.White,fontSize=12.sp,modifier=Modifier.weight(1f),maxLines=1)
      TextButton(onClick={if(index>0)orderedClips=orderedClips.toMutableList().also{val item=it.removeAt(index);it.add(index-1,item)}},enabled=index>0 && !exporting && !aiVideoRunning){Text("↑")}
      TextButton(onClick={if(index<orderedClips.lastIndex)orderedClips=orderedClips.toMutableList().also{val item=it.removeAt(index);it.add(index+1,item)}},enabled=index<orderedClips.lastIndex && !exporting && !aiVideoRunning){Text("↓")}
      TextButton(onClick={orderedClips=orderedClips.filterIndexed{idx,_->idx!=index}},enabled=!exporting && !aiVideoRunning){Text("×")}
     }
    }
    Button(onClick={
     if(orderedClips.size<2){status="Selecione pelo menos dois vídeos."}
     else try{
      val items=orderedClips.map{clipUri->
       val sourceHasAudio=hasAudioTrack(context,clipUri)
       val linkedSpeed=if(videoSpeed!=1f && !muteAudio && sourceHasAudio)Effects.createExperimentalSpeedChangingEffect(fixedSpeedProvider(videoSpeed))else null
       val clipEffects=Effects(
        linkedSpeed?.let{listOf(it.first)}?:emptyList(),
        buildList {
         linkedSpeed?.second?.let{add(it)}
         if(videoSpeed!=1f && linkedSpeed==null)add(SpeedChangeEffect(videoSpeed))
         add(Brightness(videoBrightness))
         add(Contrast(videoContrast))
         add(HslAdjustment.Builder().adjustSaturation((videoSaturation-1f)*100f).build())
         if(videoRotation!=0)add(ScaleAndRotateTransformation.Builder().setRotationDegrees(videoRotation.toFloat()).build())
         if(overlayText.isNotBlank())add(OverlayEffect(listOf(TextOverlay.createStaticTextOverlay(SpannableString(overlayText)))))
         if(outputHeight>0)add(Presentation.createForHeight(outputHeight))
        }
       )
       EditedMediaItem.Builder(MediaItem.fromUri(clipUri))
        .setFrameRate(outputFps)
        .setEffects(clipEffects)
        .setRemoveAudio(muteAudio)
        .build()
      }
      val sequence=androidx.media3.transformer.EditedMediaItemSequence.Builder(items).build()
      val composition=Composition.Builder(sequence).build()
      val file=File(context.cacheDir,"media_studio_join_"+System.currentTimeMillis()+".mp4")
      outputFile=file;exportPercent=0;status="Juntando ${orderedClips.size} vídeos..."
      val listener=object:Transformer.Listener{
       override fun onCompleted(composition:Composition,result:ExportResult){scope.launch{val saved=withContext(Dispatchers.IO){exportVideoToMediaStore(context,file)};file.delete();exporting=false;activeTransformer=null;exportPercent=100;status=if(saved)"Vídeos unidos e salvos em Movies/MediaStudio." else "Junção concluída, mas não foi possível salvar."}}
       override fun onError(composition:Composition,result:ExportResult,exception:ExportException){file.delete();exporting=false;activeTransformer=null;status="Falha ao juntar vídeos: "+(exception.message?:"formato incompatível.")}
      }
      val worker=Transformer.Builder(context).addListener(listener).build()
      activeTransformer=worker;exporting=true;worker.start(composition,file.absolutePath)
     }catch(e:Exception){exporting=false;status="Não foi possível iniciar a junção: "+(e.message?:"erro desconhecido")}
    },enabled=orderedClips.size>1 && !exporting && !aiVideoRunning,modifier=Modifier.fillMaxWidth()){Text("Juntar e exportar MP4")}
   }
   Button(onClick={
    if(orderedClips.isNotEmpty() && !savingVideoProject){
     savingVideoProject=true
     scope.launch{
      try{
       val saved=withContext(Dispatchers.IO){
        VideoProjectStore.save(context,orderedClips,currentVideoProject?.id,startMs.toLong(),endMs.toLong(),videoBrightness,videoContrast,videoSaturation,videoSpeed,videoRotation,overlayText,outputHeight,outputFps,muteAudio,aiVideoOutputEdge)
       }
       currentVideoProject=saved
       status="Projeto de vídeo salvo em Meus Projetos."
      }catch(e:Exception){status=e.message ?: "Não foi possível salvar o projeto de vídeo."}
      finally{savingVideoProject=false}
     }
    }
   },enabled=orderedClips.isNotEmpty() && !exporting && !aiVideoRunning && !savingVideoProject,modifier=Modifier.fillMaxWidth()){
    Text(if(savingVideoProject)"Salvando projeto..." else "Salvar projeto de vídeo")
   }
   Text("CORTAR E EXPORTAR",color=Color(0xFFB7A4FF),fontWeight=FontWeight.Bold,fontSize=12.sp)
   Text("Início: "+formatAudioTime(startMs.toLong()),color=Color.White,fontSize=13.sp)
   Slider(value=startMs.coerceIn(0f,(durationMs-1000L).coerceAtLeast(0L).toFloat()),onValueChange={v->
    startMs=v.coerceAtMost((durationMs-1000L).coerceAtLeast(0L).toFloat())
    if(endMs<startMs+1000f)endMs=(startMs+1000f).coerceAtMost(durationMs.toFloat())
   },valueRange=0f..(durationMs-1000L).coerceAtLeast(0L).toFloat().coerceAtLeast(1f),enabled=durationMs>1000L && !exporting && !aiVideoRunning)
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End){TextButton(onClick={startMs=player.currentPosition.coerceAtMost((durationMs-1000L).coerceAtLeast(0L)).toFloat()},enabled=durationMs>1000L && !exporting){Text("Marcar início atual")}}
   Text("Fim: "+formatAudioTime(endMs.toLong()),color=Color.White,fontSize=13.sp)
   val endMin=(startMs+1000f).coerceAtMost(durationMs.toFloat()).coerceAtLeast(0f)
   Slider(value=endMs.coerceIn(endMin,durationMs.toFloat().coerceAtLeast(endMin)),onValueChange={endMs=it},valueRange=endMin..durationMs.toFloat().coerceAtLeast(endMin+1f),enabled=durationMs>1000L && !exporting)
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End){TextButton(onClick={endMs=player.currentPosition.coerceIn((startMs.toLong()+1000L).coerceAtMost(durationMs),durationMs).toFloat()},enabled=durationMs>1000L && !exporting){Text("Marcar fim atual")}}
   Text("Duração selecionada: "+formatAudioTime((endMs-startMs).toLong()),color=Color(0xFFB7C2D6),fontSize=12.sp)
   Card(colors=CardDefaults.cardColors(containerColor=Color(0xFF17233A)),shape=RoundedCornerShape(18.dp)){
    Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
     Text("AI VIDEO RESTORE",color=Color(0xFFB7A4FF),fontWeight=FontWeight.Bold,fontSize=12.sp)
     Text("A IA restaura quadros no aparelho e preserva a faixa de áudio quando disponível. Limite atual: trechos de até 8 segundos.",color=Color(0xFFB7C2D6),fontSize=12.sp)
     Text("RESOLUÇÃO DE SAÍDA",color=Color(0xFFB7A4FF),fontWeight=FontWeight.Bold,fontSize=11.sp)
     Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
      listOf(1920 to "1080p",2560 to "1440p",3840 to "4K").forEach{(edge,label)->
       FilterChip(selected=aiVideoOutputEdge==edge,onClick={aiVideoOutputEdge=edge},enabled=!aiVideoRunning,label={Text(label)})
      }
     }
     OutlinedButton(onClick={
      aiVideoOutputEdge=when{
       deviceProfile.thermal=="Alto" || deviceProfile.thermal=="Crítico" || deviceProfile.thermal=="Emergência" -> 1920
       deviceProfile.tier=="Ultra" -> 3840
       deviceProfile.tier=="Premium" -> 2560
       else -> 1920
      }
     },enabled=!aiVideoRunning,modifier=Modifier.fillMaxWidth()){Text("Otimizar IA com Smart Engine")}
     if(aiVideoRunning){
      LinearProgressIndicator(progress=aiVideoProgress/100f,modifier=Modifier.fillMaxWidth())
      Text("$aiVideoProgress% • $aiVideoStatus",color=Color(0xFFB7A4FF),fontSize=12.sp)
      OutlinedButton(onClick={
       aiVideoJob?.cancel()
       aiVideoTransformer?.cancel()
       aiVideoOutput?.delete()
       aiVideoPrepared?.close()
       aiVideoRunning=false
       aiVideoTransformer=null
       aiVideoPrepared=null
       aiVideoStatus="Restauração cancelada."
      },modifier=Modifier.fillMaxWidth()){Text("Cancelar restauração")}
     }else{
      Button(onClick={
       val source=uri
       val trimStart=startMs.toLong().coerceAtLeast(0L)
       val trimEnd=endMs.toLong().coerceAtMost(durationMs)
       if(source==null)aiVideoStatus="Selecione um vídeo primeiro."
       else if(trimEnd-trimStart !in 500L..OfflineVideoEnhancer.MAX_DURATION_MS)aiVideoStatus="Ajuste o trecho para até 8 segundos."
       else{
        aiVideoRunning=true
        aiVideoProgress=0
        aiVideoStatus="Preparando quadros..."
        aiVideoJob=scope.launch{
         var prepared:OfflineVideoEnhancer.PreparedExport?=null
         try{
          val preparedExport=OfflineVideoEnhancer.prepare(context,source,trimStart,trimEnd,aiVideoOutputEdge){percent,message->
           withContext(Dispatchers.Main){aiVideoProgress=percent;aiVideoStatus=message}
          }
          prepared=preparedExport
          aiVideoPrepared=preparedExport
          val file=File(context.cacheDir,"media_studio_ai_video_"+System.currentTimeMillis()+".mp4")
          aiVideoOutput=file
          val listener=object:Transformer.Listener{
           override fun onCompleted(composition:Composition,result:ExportResult){
            scope.launch{
             val saved=withContext(Dispatchers.IO){exportVideoToMediaStore(context,file)}
             file.delete()
             preparedExport.close()
             aiVideoPrepared=null
             aiVideoTransformer=null
             aiVideoRunning=false
             aiVideoProgress=100
             aiVideoStatus=if(saved)"Vídeo aprimorado salvo em Movies/MediaStudio." else "IA concluída, mas não foi possível salvar o MP4."
            }
           }
           override fun onError(composition:Composition,result:ExportResult,exception:ExportException){
            file.delete()
            preparedExport.close()
            aiVideoPrepared=null
            aiVideoTransformer=null
            aiVideoRunning=false
            aiVideoStatus="Falha na exportação da IA: "+(exception.message?:"formato incompatível.")
           }
          }
          val worker=Transformer.Builder(context).addListener(listener).build()
          aiVideoTransformer=worker
          aiVideoStatus="Codificando vídeo aprimorado..."
          worker.start(preparedExport.composition,file.absolutePath)
         }catch(e:CancellationException){
          prepared?.close()
          aiVideoPrepared=null
          aiVideoRunning=false
          aiVideoStatus="Restauração cancelada."
          throw e
         }catch(e:Exception){
          prepared?.close()
          aiVideoPrepared=null
          aiVideoTransformer=null
          aiVideoRunning=false
          aiVideoStatus="Não foi possível aprimorar: "+(e.message?:"erro desconhecido.")
         }
        }
       }
      },enabled=!exporting && durationMs>0L,modifier=Modifier.fillMaxWidth()){Text("Aprimorar vídeo com IA")}
     }
     Text(aiVideoStatus,color=Color(0xFF9EABC2),fontSize=11.sp)
     Text("Este primeiro motor é quadro a quadro. Cenas com muito movimento podem apresentar pequenas diferenças entre quadros; ainda não há estabilização temporal neural.",color=Color(0xFF8997AE),fontSize=11.sp)
    }
   }
   Text("AJUSTES DE IMAGEM",color=Color(0xFFB7A4FF),fontWeight=FontWeight.Bold,fontSize=12.sp)
   Adjust("Brilho",videoBrightness,-0.5f..0.5f){videoBrightness=it}
   Adjust("Contraste",videoContrast,-0.5f..0.5f){videoContrast=it}
   Adjust("Saturação",videoSaturation,0f..2f){videoSaturation=it}
   Text("VELOCIDADE",color=Color(0xFFB7A4FF),fontWeight=FontWeight.Bold,fontSize=12.sp)
   Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
    listOf(.5f to "0,5x",.75f to "0,75x",1f to "1x",1.5f to "1,5x",2f to "2x").forEach{(speed,label)->FilterChip(selected=videoSpeed==speed,onClick={videoSpeed=speed},enabled=!exporting && !aiVideoRunning,label={Text(label)})}
   }
   Text("ROTAÇÃO",color=Color(0xFFB7A4FF),fontWeight=FontWeight.Bold,fontSize=12.sp)
   Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
    listOf(0,90,180,270).forEach{degrees->FilterChip(selected=videoRotation==degrees,onClick={videoRotation=degrees},enabled=!exporting && !aiVideoRunning,label={Text("$degrees°")})}
   }
   OutlinedTextField(value=overlayText,onValueChange={overlayText=it.take(80)},modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text("Texto sobre o vídeo")},placeholder={Text("Adicione um título ou legenda")},enabled=!exporting && !aiVideoRunning)
   OutlinedButton(onClick={
    if(deviceProfile.thermal=="Alto" || deviceProfile.thermal=="Crítico" || deviceProfile.thermal=="Emergência"){
     outputHeight=720;outputFps=24
    }else when(deviceProfile.tier){
     "Ultra"->{outputHeight=1440;outputFps=30}
     "Premium"->{outputHeight=1080;outputFps=30}
     "Standard"->{outputHeight=720;outputFps=30}
     else->{outputHeight=480;outputFps=24}
    }
   },enabled=!exporting && !aiVideoRunning,modifier=Modifier.fillMaxWidth()){
    Text("Otimizar exportação com Smart Engine")
   }
   Text("RESOLUÇÃO DE SAÍDA",color=Color(0xFFB7A4FF),fontWeight=FontWeight.Bold,fontSize=12.sp)
   Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
    listOf(0 to "Original",480 to "480p",720 to "720p",1080 to "1080p",1440 to "1440p",2160 to "4K").forEach{(height,label)->
     FilterChip(selected=outputHeight==height,onClick={outputHeight=height},enabled=!exporting && !aiVideoRunning,label={Text(label,fontSize=11.sp)})
    }
   }
   Text("LIMITE DE QUADROS POR SEGUNDO",color=Color(0xFFB7A4FF),fontWeight=FontWeight.Bold,fontSize=12.sp)
   Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
    listOf(24,30,60).forEach{fps->FilterChip(selected=outputFps==fps,onClick={outputFps=fps},enabled=!exporting && !aiVideoRunning,label={Text("$fps FPS")})}
   }
   Row(verticalAlignment=Alignment.CenterVertically){
    Checkbox(checked=muteAudio,onCheckedChange={muteAudio=it},enabled=!exporting && !aiVideoRunning)
    Text("Remover áudio original",color=Color.White,fontSize=13.sp)
   }
   if(exporting){
    LinearProgressIndicator(progress=exportPercent/100f,modifier=Modifier.fillMaxWidth())
    Text("Exportando MP4: $exportPercent%",color=Color(0xFFB7A4FF),fontSize=12.sp)
    OutlinedButton(onClick={activeTransformer?.cancel();outputFile?.delete();exporting=false;activeTransformer=null;status="Exportação cancelada."},modifier=Modifier.fillMaxWidth()){Text("Cancelar exportação")}
   }else{
    Button(onClick={
     val start=startMs.toLong().coerceAtLeast(0L)
     val end=endMs.toLong().coerceAtMost(durationMs)
     if(end<=start || end-start<500L){status="Escolha um intervalo de pelo menos meio segundo."}
     else{
      try{
       val clip=MediaItem.ClippingConfiguration.Builder().setStartPositionMs(start).setEndPositionMs(end).build()
       val item=MediaItem.Builder().setUri(uri).setClippingConfiguration(clip).build()
       val sourceHasAudio=hasAudioTrack(context,uri)
       val linkedSpeed=if(videoSpeed!=1f && !muteAudio && sourceHasAudio)Effects.createExperimentalSpeedChangingEffect(fixedSpeedProvider(videoSpeed))else null
       val videoEffects=Effects(
        linkedSpeed?.let{listOf(it.first)}?:emptyList(),
        buildList {
         linkedSpeed?.second?.let{add(it)}
         if(videoSpeed!=1f && linkedSpeed==null)add(SpeedChangeEffect(videoSpeed))
         add(Brightness(videoBrightness))
         add(Contrast(videoContrast))
         add(HslAdjustment.Builder().adjustSaturation((videoSaturation-1f)*100f).build())
         if(videoRotation!=0)add(ScaleAndRotateTransformation.Builder().setRotationDegrees(videoRotation.toFloat()).build())
         if(overlayText.isNotBlank())add(OverlayEffect(listOf(TextOverlay.createStaticTextOverlay(SpannableString(overlayText)))))
         if(outputHeight>0)add(Presentation.createForHeight(outputHeight))
        }
       )
       val edited=EditedMediaItem.Builder(item)
        .setEffects(videoEffects)
        .setFrameRate(outputFps)
        .setRemoveAudio(muteAudio)
        .build()
       val file=File(context.cacheDir,"media_studio_clip_"+System.currentTimeMillis()+".mp4")
       outputFile=file;exportPercent=0;status="Preparando exportação..."
       val listener=object:Transformer.Listener{
        override fun onCompleted(composition:Composition,result:ExportResult){
         scope.launch{
          val saved=withContext(Dispatchers.IO){exportVideoToMediaStore(context,file)}
          file.delete();exporting=false;activeTransformer=null;exportPercent=100
          status=if(saved)"Vídeo salvo em Movies/MediaStudio." else "A edição terminou, mas não foi possível salvar na galeria."
         }
        }
        override fun onError(composition:Composition,result:ExportResult,exception:ExportException){
         file.delete();exporting=false;activeTransformer=null;status="Falha ao exportar: "+(exception.message?: "formato não suportado.")
        }
       }
       val worker=Transformer.Builder(context).addListener(listener).build()
       activeTransformer=worker;exporting=true;status="Cortando e codificando vídeo..."
       worker.start(edited,file.absolutePath)
      }catch(e:Exception){exporting=false;status="Não foi possível iniciar: "+(e.message?:"erro desconhecido")}
     }
    },enabled=durationMs>1000L && endMs>startMs && !exporting && !aiVideoRunning,modifier=Modifier.fillMaxWidth()){Text("Exportar trecho em MP4")}
   }
   Text(status,color=Color(0xFFB7A4FF),fontSize=12.sp)
   Text("A exportação cria um novo MP4 e preserva o arquivo original. O tempo depende da resolução, do codec e do processador do celular.",color=Color(0xFF8997AE),fontSize=11.sp)
   OutlinedButton(onClick=onPick,modifier=Modifier.fillMaxWidth()){Text("Trocar vídeo")}
  }
 }
}
private fun fixedSpeedProvider(speed:Float):SpeedProvider=object:SpeedProvider{
 override fun getSpeed(presentationTimeUs:Long)=speed
 override fun getNextSpeedChangeTimeUs(timeUs:Long)=C.TIME_UNSET
}
private fun hasAudioTrack(context:Context,uri:android.net.Uri):Boolean{
 val extractor=android.media.MediaExtractor()
 return try{
  extractor.setDataSource(context,uri,null)
  (0 until extractor.trackCount).any{index->
   extractor.getTrackFormat(index).getString(android.media.MediaFormat.KEY_MIME)?.startsWith("audio/")==true
  }
 }catch(_:Exception){false}finally{extractor.release()}
}
private fun exportVideoToMediaStore(context:Context,file:File):Boolean{
 if(!file.exists() || file.length()==0L)return false
 val values=ContentValues().apply{
  put(MediaStore.Video.Media.DISPLAY_NAME,"MEDIA_STUDIO_"+SimpleDateFormat("yyyyMMdd_HHmmss",Locale.US).format(Date())+".mp4")
  put(MediaStore.Video.Media.MIME_TYPE,"video/mp4")
  if(Build.VERSION.SDK_INT>=29)put(MediaStore.Video.Media.RELATIVE_PATH,"Movies/MediaStudio")
 }
 val dest=context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,values)?:return false
 return try{
  val stream=context.contentResolver.openOutputStream(dest)
  if(stream==null){context.contentResolver.delete(dest,null,null);return false}
  stream.use{out->file.inputStream().use{input->input.copyTo(out)}}
  true
 }catch(_:Exception){context.contentResolver.delete(dest,null,null);false}
}

@OptIn(androidx.media3.common.util.UnstableApi::class)
private fun playerKey(uri:android.net.Uri?,projectId:String?)=uri?.toString().orEmpty()+"|"+projectId.orEmpty()

@Composable private fun AudioLab(modifier:Modifier,uri:android.net.Uri?,project:SavedAudioProject?,onPick:()->Unit,onBack:()->Unit) {
 val context=LocalContext.current
 val scope=rememberCoroutineScope()
 val sessionId=remember(context,uri){if(uri!=null)(context.getSystemService(Context.AUDIO_SERVICE) as AudioManager).generateAudioSessionId()else 0}
 val noiseGate=remember(context,uri){NoiseGateAudioProcessor()}
 val spatialProcessor=remember(context,uri){StereoImmersiveAudioProcessor()}
 val compressorProcessor=remember(context,uri){DynamicCompressorAudioProcessor()}
 var noiseReduction by remember(playerKey(uri,project?.id)){mutableFloatStateOf(project?.noiseReduction ?: 0f)}
 val renderersFactory=remember(context,noiseGate){
  object:DefaultRenderersFactory(context){
   override fun buildAudioSink(context:Context,enableFloatOutput:Boolean,enableAudioTrackPlaybackParams:Boolean):AudioSink{
    return DefaultAudioSink.Builder(context)
     .setEnableFloatOutput(enableFloatOutput)
     .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
     .setAudioProcessors(arrayOf(noiseGate,spatialProcessor,compressorProcessor))
     .build()
   }
  }
 }
 val player=remember(context,uri,sessionId,renderersFactory) {
  if(uri==null)null else ExoPlayer.Builder(context,renderersFactory).build().apply{if(sessionId>0)setAudioSessionId(sessionId);setMediaItem(MediaItem.fromUri(uri));prepare()}
 }
 }
 DisposableEffect(player){onDispose{player?.release()}}
 val effects=remember(player,sessionId){if(sessionId>0)AudioEffects(sessionId)else null}
 DisposableEffect(effects){onDispose{effects?.release()}}
 var playing by remember(player){mutableStateOf(false)}
 var position by remember(player){mutableLongStateOf(0L)}
 var duration by remember(player){mutableLongStateOf(0L)}
 var bass by remember(player,project?.id){mutableFloatStateOf(project?.bass ?: .45f)}
 var surround by remember(player,project?.id){mutableFloatStateOf(project?.spatial ?: .35f)}
 var clarity by remember(player,project?.id){mutableFloatStateOf(project?.clarity ?: .35f)}
 var dynamicRange by remember(player,project?.id){mutableFloatStateOf(project?.dynamics ?: .45f)}
 var profile by remember(player,project?.id){mutableStateOf("Personalizado")}
 var effectStatus by remember(player){mutableStateOf("")}
 var currentAudioProject by remember(uri,project?.id){mutableStateOf(project)}
 var savingAudioProject by remember{mutableStateOf(false)}
 var audioExporting by remember(uri){mutableStateOf(false)}
 var audioExportProgress by remember(uri){mutableIntStateOf(0)}
 var audioExportTransformer by remember(uri){mutableStateOf<Transformer?>(null)}
 var audioExportFile by remember(uri){mutableStateOf<File?>(null)}
  LaunchedEffect(noiseGate,noiseReduction){noiseGate.setStrength(noiseReduction)}
  LaunchedEffect(spatialProcessor,surround){spatialProcessor.setStrength(surround)}
  LaunchedEffect(compressorProcessor,dynamicRange){compressorProcessor.setStrength(dynamicRange)}
  val latestAudioTransformer=rememberUpdatedState(audioExportTransformer)
  val latestAudioFile=rememberUpdatedState(audioExportFile)
  DisposableEffect(Unit){
   onDispose{
    latestAudioTransformer.value?.cancel()
    latestAudioFile.value?.delete()
   }
  }
 LaunchedEffect(player){val p=player?:return@LaunchedEffect;while(isActive){position=p.currentPosition.coerceAtLeast(0L);duration=p.duration.takeIf{it>0}?:0L;playing=p.isPlaying;delay(250)}}
 LaunchedEffect(effects,bass,surround,clarity,dynamicRange){effects?.applyControls(bass,surround,clarity,dynamicRange)}
 LaunchedEffect(audioExporting,audioExportTransformer){
  while(audioExporting){
   val holder=ProgressHolder()
   val state=audioExportTransformer?.getProgress(holder)?:return@LaunchedEffect
   if(state==Transformer.PROGRESS_STATE_AVAILABLE)audioExportProgress=holder.progress
   delay(400)
  }
 }
 Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
  Row(verticalAlignment=Alignment.CenterVertically){TextButton(onClick=onBack){Text("← Voltar")};Text("AUDIO LAB",color=Color.White,fontWeight=FontWeight.Bold);Spacer(Modifier.weight(1f));TextButton(onClick=onPick,enabled=!audioExporting && !savingAudioProject){Text("Abrir áudio")}}
  Card(colors=CardDefaults.cardColors(containerColor=Color(0xFF17233A)),shape=RoundedCornerShape(22.dp),modifier=Modifier.fillMaxWidth()){
   Column(Modifier.fillMaxWidth().padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)){
    Text("MEDIA IMMERSIVE AUDIO",color=Color(0xFFB7A4FF),fontSize=11.sp,fontWeight=FontWeight.Bold)
    Text(if(uri==null)"Sua próxima faixa começa aqui" else "Áudio local selecionado",color=Color.White,fontSize=18.sp,fontWeight=FontWeight.SemiBold)
    Text("Processamento em tempo real no dispositivo",color=Color(0xFF9EABC2),fontSize=12.sp)
    Button(onClick=onPick,enabled=!audioExporting && !savingAudioProject){Text(if(uri==null)"Selecionar faixa" else "Trocar faixa")}
    if(player!=null){
     Slider(value=if(duration>0)position.toFloat().coerceIn(0f,duration.toFloat())else 0f,onValueChange={position=it.toLong()},onValueChangeFinished={player.seekTo(position)},valueRange=0f..duration.coerceAtLeast(1L).toFloat(),enabled=!audioExporting)
     Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(formatAudioTime(position),color=Color(0xFFB7C2D6),fontSize=11.sp);Text(formatAudioTime(duration),color=Color(0xFFB7C2D6),fontSize=11.sp)}
     Button(onClick={if(player.isPlaying)player.pause()else player.play()},enabled=!audioExporting,modifier=Modifier.fillMaxWidth()){Text(if(playing)"Pausar"else"Reproduzir")}
    }
   }
  }
  Text("PERFIS DE SOM",color=Color(0xFFB7A4FF),fontWeight=FontWeight.Bold,fontSize=12.sp)
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
   listOf("Cinema","Música","Voz","Imersivo").forEach{p->FilterChip(selected=profile==p,onClick={
    profile=p
    when(p){"Cinema"->{bass=.62f;surround=.78f;clarity=.46f;dynamicRange=.55f};"Música"->{bass=.56f;surround=.28f;clarity=.48f;dynamicRange=.30f};"Voz"->{bass=.18f;surround=.12f;clarity=.88f;dynamicRange=.82f};else->{bass=.72f;surround=.92f;clarity=.62f;dynamicRange=.55f}}
   },label={Text(p,fontSize=11.sp)})}
  }
  Text("AJUSTE FINO",color=Color(0xFFB7A4FF),fontWeight=FontWeight.Bold,fontSize=12.sp)
  AudioControl("Graves dinâmicos",bass){bass=it;profile="Personalizado"}
  AudioControl("Espacialização imersiva estéreo",surround){surround=it;profile="Personalizado"}
  AudioControl("Realce de clareza",clarity){clarity=it;profile="Personalizado"}
  AudioControl("Controle dinâmico",dynamicRange){dynamicRange=it;profile="Personalizado"}
  AudioControl("Redução de ruído ambiente",noiseReduction){noiseReduction=it}
  Text("O gate atenua sons muito baixos durante a reprodução PCM. Não é restauração espectral e pode cortar vozes suaves quando ajustado alto.",color=Color(0xFF8997AE),fontSize=11.sp)
  Button(onClick={
   if(uri!=null && !savingAudioProject){
    savingAudioProject=true
    scope.launch{
     try{
      val saved=withContext(Dispatchers.IO){AudioProjectStore.save(context,uri,currentAudioProject?.id,bass,surround,clarity,dynamicRange,noiseReduction)}
      currentAudioProject=saved
      effectStatus="Projeto de áudio salvo em Meus Projetos."
     }catch(e:Exception){effectStatus=e.message ?: "Não foi possível salvar o projeto de áudio."}
     finally{savingAudioProject=false}
    }
   }
  },enabled=uri!=null && !savingAudioProject,modifier=Modifier.fillMaxWidth()){
   Text(if(savingAudioProject)"Salvando projeto..." else "Salvar projeto de áudio")
  }
  if(audioExporting){
   LinearProgressIndicator(progress=audioExportProgress/100f,modifier=Modifier.fillMaxWidth())
   Text("Exportando M4A: $audioExportProgress%",color=Color(0xFFB7A4FF),fontSize=12.sp)
   OutlinedButton(onClick={
    audioExportTransformer?.cancel()
    audioExportFile?.delete()
    audioExportTransformer=null
    audioExporting=false
    effectStatus="Exportação de áudio cancelada."
   },modifier=Modifier.fillMaxWidth()){Text("Cancelar exportação")}
  }else{
   Button(onClick={
    val source=uri
    if(source!=null){
     val file=File(context.cacheDir,"media_studio_audio_gate_"+System.currentTimeMillis()+".m4a")
     val gateProcessor=NoiseGateAudioProcessor().apply{setStrength(noiseReduction)}
     val spatialExportProcessor=StereoImmersiveAudioProcessor().apply{setStrength(surround)}
     val compressorExportProcessor=DynamicCompressorAudioProcessor().apply{setStrength(dynamicRange)}
     try{
      val edited=EditedMediaItem.Builder(MediaItem.fromUri(source))
       .setEffects(Effects(listOf(gateProcessor,spatialExportProcessor,compressorExportProcessor),emptyList()))
       .build()
      val listener=object:Transformer.Listener{
       override fun onCompleted(composition:Composition,result:ExportResult){
        scope.launch{
         val saved=withContext(Dispatchers.IO){copyToolOutputToMediaStore(context,file,true)}
         file.delete()
         audioExportTransformer=null
         audioExportFile=null
         audioExporting=false
         audioExportProgress=100
         effectStatus=if(saved)"Faixa tratada salva em Music/MediaStudio." else "Processamento concluído, mas não foi possível salvar o M4A."
        }
       }
       override fun onError(composition:Composition,result:ExportResult,exception:ExportException){
        file.delete()
        audioExportTransformer=null
        audioExportFile=null
        audioExporting=false
        effectStatus="Falha ao exportar áudio: "+(exception.message?:"formato não suportado.")
       }
      }
      val worker=Transformer.Builder(context)
       .setAudioMimeType(MimeTypes.AUDIO_AAC)
       .addListener(listener)
       .build()
      audioExportFile=file
      audioExportProgress=0
      audioExportTransformer=worker
      audioExporting=true
      worker.start(edited,file.absolutePath)
     }catch(e:Exception){
      file.delete()
      audioExporting=false
      effectStatus="Não foi possível iniciar a exportação: "+(e.message?:"erro desconhecido.")
     }
    }
   },enabled=uri!=null && !audioExporting,modifier=Modifier.fillMaxWidth()){
    Text("Exportar áudio com redução de ruído")
   }
  }
  Text("A exportação M4A incorpora gate, espacialização estéreo e compressão dinâmica. Equalização e efeitos nativos do Android continuam apenas na reprodução.",color=Color(0xFF8997AE),fontSize=11.sp)
  Text(if(effectStatus.isNotBlank())effectStatus else effects?.status()?: "Os efeitos serão ativados quando o áudio for carregado.",color=Color(0xFF9EABC2),fontSize=12.sp)
  Text("O motor próprio amplia o campo estéreo por processamento Mid/Side e mantém graves mais centralizados. Ele não cria canais de altura ou multicanal discreto; arquivos mono não recebem esse efeito.",color=Color(0xFF8997AE),fontSize=11.sp)
 }
}
@Composable private fun AudioControl(label:String,value:Float,onChange:(Float)->Unit){
 Column(verticalArrangement=Arrangement.spacedBy(2.dp)){
  Row(verticalAlignment=Alignment.CenterVertically){Text(label,color=Color.White,fontSize=13.sp);Spacer(Modifier.weight(1f));Text(String.format(Locale.US,"%d%%",(value*100).toInt()),color=Color(0xFFB7C2D6),fontSize=12.sp)}
  Slider(value=value,onValueChange=onChange,valueRange=0f..1f)
 }
}
private class AudioEffects(sessionId:Int){
 private var equalizer:Equalizer?=null
 private var bassBoost:BassBoost?=null
 private var virtualizer:Virtualizer?=null
 private var dynamics:DynamicsProcessing?=null
 private val state:String
 init{
  try{equalizer=Equalizer(0,sessionId).apply{enabled=true}}catch(_:Exception){}
  try{bassBoost=BassBoost(0,sessionId).apply{enabled=true}}catch(_:Exception){}
  try{virtualizer=Virtualizer(0,sessionId).apply{enabled=true}}catch(_:Exception){}
  try{
   val config=DynamicsProcessing.Config.Builder(DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,2,false,0,true,3,false,0,true).build()
   dynamics=DynamicsProcessing(0,sessionId,config).apply{enabled=true}
  }catch(_:Exception){}
  state=if(equalizer==null&&bassBoost==null&&virtualizer==null&&dynamics==null)"Este aparelho não disponibilizou efeitos para esta sessão." else "Efeitos nativos do Android conectados."
 }
 fun status()=state
 fun applyControls(bass:Float,surround:Float,clarity:Float,dynamicRange:Float){
  try{bassBoost?.setStrength((bass*900).toInt().coerceIn(0,1000).toShort())}catch(_:Exception){}
  try{virtualizer?.setStrength((surround*850).toInt().coerceIn(0,1000).toShort())}catch(_:Exception){}
  try{
   val eq=equalizer
   if(eq!=null){val bands=eq.numberOfBands.toInt();val range=eq.bandLevelRange;val min=range[0].toInt();val max=range[1].toInt()
    for(i in 0 until bands){
     val frequency=eq.getCenterFreq(i.toShort())/1000
     val gainDb=when{
      frequency<250 -> (bass-0.45f)*12f
      frequency>=3000 -> (clarity-0.35f)*8f
      else -> 0f
     }
     val level=(gainDb*100f).toInt().coerceIn(min,max)
     eq.setBandLevel(i.toShort(),level.toShort())
    }
   }
  }catch(_:Exception){}
  try{
   val engine=dynamics
   if(engine!=null){
    for(channel in 0 until engine.channelCount){
     for(bandIndex in 0 until engine.getMbcBandCount()){
      val band=engine.getMbcBandByChannelIndex(channel,bandIndex)
      band.setThreshold((-30f+dynamicRange*16f).coerceIn(-30f,-8f))
      band.setRatio(1.2f+dynamicRange*3f)
      band.setAttackTime(8f)
      band.setReleaseTime(90f+dynamicRange*100f)
      engine.setMbcBandByChannelIndex(channel,bandIndex,band)
     }
     val limiter=engine.getLimiterByChannelIndex(channel)
     limiter.setThreshold(-1.5f)
     limiter.setRatio(15f+dynamicRange*10f)
     limiter.setAttackTime(3f)
     limiter.setReleaseTime(70f)
     engine.setLimiterByChannelIndex(channel,limiter)
    }
   }
  }catch(_:Exception){}
 }
 fun release(){try{equalizer?.release()}catch(_:Exception){};try{bassBoost?.release()}catch(_:Exception){};try{virtualizer?.release()}catch(_:Exception){};try{dynamics?.release()}catch(_:Exception){}}
}
@Composable private fun SmartEngine(modifier:Modifier,onBack:()->Unit){
 val context=LocalContext.current
 var info by remember{mutableStateOf(readDeviceProfile(context))}
 DisposableEffect(context){
  val power=context.getSystemService(Context.POWER_SERVICE) as PowerManager
  val listener=PowerManager.OnThermalStatusChangedListener{info=readDeviceProfile(context)}
  if(Build.VERSION.SDK_INT>=29)power.addThermalStatusListener(context.mainExecutor,listener)
  onDispose{if(Build.VERSION.SDK_INT>=29)power.removeThermalStatusListener(listener)}
 }
 Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
  TextButton(onClick=onBack){Text("← Início")}
  Text("SMART ENGINE",color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Bold)
  Card(colors=CardDefaults.cardColors(containerColor=Color(0xFF17233A)),shape=RoundedCornerShape(20.dp)){
   Column(Modifier.fillMaxWidth().padding(18.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
    Text("PERFIL DE DESEMPENHO",color=Color(0xFFB7A4FF),fontSize=11.sp,fontWeight=FontWeight.Bold)
    Text(info.tier,color=Color.White,fontSize=24.sp,fontWeight=FontWeight.Bold)
    Text(info.recommendation,color=Color(0xFFB7C2D6),fontSize=13.sp)
   }
  }
  Text("HARDWARE DETECTADO",color=Color(0xFFB7A4FF),fontWeight=FontWeight.Bold,fontSize=12.sp)
  DeviceInfoRow("Processador",info.soc);DeviceInfoRow("Arquitetura",info.abi);DeviceInfoRow("Núcleos lógicos",info.cores.toString());DeviceInfoRow("Memória RAM",info.ram);DeviceInfoRow("Tela",info.refresh);DeviceInfoRow("Estado térmico",info.thermal)
  Text("O estado térmico é atualizado pelo Android enquanto esta tela está aberta. O perfil recomenda uma carga inicial, e os próximos módulos usam limites de memória para proteger o processamento.",color=Color(0xFF8997AE),fontSize=11.sp)
 }
}
private data class DeviceProfile(val tier:String,val recommendation:String,val soc:String,val abi:String,val cores:Int,val ram:String,val refresh:String,val thermal:String)
private fun readDeviceProfile(context:Context):DeviceProfile{
 val am=context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
 val mem=ActivityManager.MemoryInfo().also{am.getMemoryInfo(it)}
 val ramGb=mem.totalMem/1024.0/1024.0/1024.0
 val cores=Runtime.getRuntime().availableProcessors()
 val soc=if(Build.VERSION.SDK_INT>=31)listOf(Build.SOC_MANUFACTURER,Build.SOC_MODEL).filter{it.isNotBlank()}.joinToString(" ").ifBlank{Build.HARDWARE}else Build.HARDWARE
 val dm=context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
 val hz=dm.getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate?:60f
 val power=context.getSystemService(Context.POWER_SERVICE) as PowerManager
 val thermal=if(Build.VERSION.SDK_INT>=29)when(power.currentThermalStatus){
  PowerManager.THERMAL_STATUS_NONE->"Normal";PowerManager.THERMAL_STATUS_LIGHT->"Leve";PowerManager.THERMAL_STATUS_MODERATE->"Moderado";PowerManager.THERMAL_STATUS_SEVERE->"Alto";PowerManager.THERMAL_STATUS_CRITICAL->"Crítico";PowerManager.THERMAL_STATUS_EMERGENCY->"Emergência";PowerManager.THERMAL_STATUS_SHUTDOWN->"Desligamento";else->"Indisponível"
 }else "Não disponível"
 val tier=when{ramGb>=8.0&&cores>=8->"Ultra";ramGb>=6.0&&cores>=6->"Premium";ramGb>=4.0&&cores>=4->"Standard";else->"Lite"}
 val recommendation=when(tier){"Ultra"->"Prévia em alta resolução e processamento paralelo quando suportado.";"Premium"->"Prévia em alta qualidade com tarefas pesadas em blocos.";"Standard"->"Processamento equilibrado e exportação com uso moderado de memória.";else->"Prévia otimizada e processamento em etapas para reduzir pressão de memória."}
 return DeviceProfile(tier,recommendation,soc,Build.SUPPORTED_ABIS.firstOrNull()?:"Desconhecida",cores,String.format(Locale.US,"%.1f GB",ramGb),String.format(Locale.US,"%.0f Hz",hz),thermal)
}
@Composable private fun DeviceInfoRow(label:String,value:String){
 Row(Modifier.fillMaxWidth().background(Color(0xFF151D2D),RoundedCornerShape(12.dp)).padding(13.dp),verticalAlignment=Alignment.CenterVertically){
  Text(label,color=Color(0xFF9EABC2),fontSize=12.sp);Spacer(Modifier.weight(1f));Text(value,color=Color.White,fontSize=13.sp,fontWeight=FontWeight.SemiBold)
 }
}
private fun formatAudioTime(ms:Long):String{val total=(ms.coerceAtLeast(0L)/1000L).toInt();return String.format(Locale.US,"%d:%02d",total/60,total%60)}


@OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable private fun MediaTools(
 modifier:Modifier,
 imageUri:android.net.Uri?,
 videoUri:android.net.Uri?,
 audioUri:android.net.Uri?,
 onPickImage:()->Unit,
 onPickVideo:()->Unit,
 onPickAudio:()->Unit,
 onBack:()->Unit
){
 val context=LocalContext.current
 val scope=rememberCoroutineScope()
 var bitmap by remember(imageUri){mutableStateOf<Bitmap?>(null)}
 var format by remember(imageUri){mutableStateOf("JPEG")}
 var maxDimension by remember(imageUri){mutableFloatStateOf(4096f)}
 var quality by remember(imageUri){mutableFloatStateOf(90f)}
 var videoOutputHeight by remember(videoUri){mutableIntStateOf(720)}
 var videoOutputFps by remember(videoUri){mutableIntStateOf(30)}
 var busy by remember{mutableStateOf(false)}
 var exporting by remember{mutableStateOf(false)}
 var extractingAudio by remember{mutableStateOf(false)}
 var transformer by remember{mutableStateOf<Transformer?>(null)}
 var tempFile by remember{mutableStateOf<File?>(null)}
 var progress by remember{mutableIntStateOf(0)}
 var status by remember{mutableStateOf("")}
 LaunchedEffect(imageUri){
  val old=bitmap
  bitmap=null
  if(old!=null){
   withFrameNanos{}
   if(!old.isRecycled)old.recycle()
  }
  if(imageUri!=null){
   busy=true
   try{
    val decoded=withContext(Dispatchers.IO){context.contentResolver.openInputStream(imageUri)?.use{decodePreview(it,4096)}}
    bitmap=decoded
   }catch(e:Exception){status=e.message ?: "Não foi possível abrir a imagem."}
   finally{busy=false}
  }
 }
 val latestToolTransformer=rememberUpdatedState(transformer)
 val latestToolFile=rememberUpdatedState(tempFile)
 val latestMediaBitmap=rememberUpdatedState(bitmap)
 DisposableEffect(Unit){
  onDispose{
   latestToolTransformer.value?.cancel()
   latestToolFile.value?.delete()
   latestMediaBitmap.value?.let{if(!it.isRecycled)it.recycle()}
  }
 }
 LaunchedEffect(exporting,transformer){
  while(exporting){val holder=ProgressHolder();val state=transformer?.getProgress(holder)?:return@LaunchedEffect;if(state==Transformer.PROGRESS_STATE_AVAILABLE)progress=holder.progress;delay(500)}
 }
 Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
  Row(verticalAlignment=Alignment.CenterVertically){TextButton(onClick=onBack){Text("← Voltar")};Text("MEDIA TOOLS",color=Color.White,fontWeight=FontWeight.Bold);Spacer(Modifier.weight(1f))}
  Text("IMAGENS",color=Color(0xFFB7A4FF),fontWeight=FontWeight.Bold,fontSize=12.sp)
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
   OutlinedButton(onClick=onPickImage,enabled=!busy && !exporting,modifier=Modifier.weight(1f)){Text(if(imageUri==null)"Selecionar imagem" else "Trocar imagem")}
   OutlinedButton(onClick=onPickVideo,enabled=!busy && !exporting,modifier=Modifier.weight(1f)){Text(if(videoUri==null)"Selecionar vídeo" else "Trocar vídeo")}
   OutlinedButton(onClick=onPickAudio,enabled=!busy && !exporting,modifier=Modifier.weight(1f)){Text(if(audioUri==null)"Selecionar áudio" else "Trocar áudio")}
  }
  if(busy && bitmap==null)Box(Modifier.fillMaxWidth().height(140.dp),contentAlignment=Alignment.Center){CircularProgressIndicator()}
  else if(bitmap!=null){
   Card(Modifier.fillMaxWidth().height(200.dp),colors=CardDefaults.cardColors(containerColor=Color(0xFF151D2D)),shape=RoundedCornerShape(18.dp)){Image(bitmap!!.asImageBitmap(),null,Modifier.fillMaxSize().padding(6.dp),contentScale=ContentScale.Fit)}
   Text("Formato de saída",color=Color.White,fontWeight=FontWeight.SemiBold)
   Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf("JPEG","PNG","WEBP").forEach{f->FilterChip(selected=format==f,onClick={format=f},label={Text(f)})}}
   Text("Maior lado: ${maxDimension.toInt()} px",color=Color.White,fontSize=13.sp)
   Slider(value=maxDimension,onValueChange={maxDimension=it},valueRange=512f..4096f,steps=6)
   Text("Qualidade: ${quality.toInt()}%",color=Color.White,fontSize=13.sp)
   Slider(value=quality,onValueChange={quality=it},valueRange=50f..100f,steps=9,enabled=format!="PNG")
   Button(onClick={
    val src=bitmap
    if(src!=null){busy=true;status="";scope.launch{
     val ok=withContext(Dispatchers.IO){exportConvertedImage(context,src,format,maxDimension.toInt(),quality.toInt())}
     busy=false;status=if(ok)"Imagem convertida em Pictures/MediaStudio" else "Falha na conversão da imagem."
    }}
   },enabled=!busy && !exporting,modifier=Modifier.fillMaxWidth()){Text(if(busy)"Convertendo..." else "Converter imagem")}
  }else Text("JPEG, PNG e WEBP com redimensionamento e qualidade ajustável.",color=Color(0xFFB7C2D6),fontSize=12.sp)
  Divider(color=Color(0xFF27344A))
  Text("VÍDEOS E ÁUDIO",color=Color(0xFFB7A4FF),fontWeight=FontWeight.Bold,fontSize=12.sp)
  if(audioUri!=null){
   Text("Áudio selecionado. A conversão será local e salvará uma cópia AAC/M4A.",color=Color(0xFFB7C2D6),fontSize=12.sp)
   OutlinedButton(onClick={
    startAudioTranscode(context,audioUri,scope,
     {worker,file->transformer=worker;tempFile=file;exporting=true;extractingAudio=true;progress=0;status="Convertendo faixa para AAC/M4A..."},
     {message->exporting=false;transformer=null;tempFile=null;status=message}
    )
   },enabled=!exporting && !busy,modifier=Modifier.fillMaxWidth()){Text("Converter áudio para M4A")}
  }
  if(videoUri==null)Text("Selecione um vídeo para converter para MP4 ou extrair sua faixa de áudio.",color=Color(0xFFB7C2D6),fontSize=12.sp)
  else{
   Text("Vídeo carregado. O arquivo original será preservado.",color=Color(0xFFB7C2D6),fontSize=12.sp)
   Text("RESOLUÇÃO",color=Color(0xFFB7A4FF),fontWeight=FontWeight.Bold,fontSize=11.sp)
   Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
    listOf(480,720,1080,1440).forEach{height->FilterChip(selected=videoOutputHeight==height,onClick={videoOutputHeight=height},enabled=!exporting,label={Text(height.toString()+"p")})}
   }
   Text("FPS máximo",color=Color(0xFFB7A4FF),fontWeight=FontWeight.Bold,fontSize=11.sp)
   Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
    listOf(24,30,60).forEach{fps->FilterChip(selected=videoOutputFps==fps,onClick={videoOutputFps=fps},enabled=!exporting,label={Text(fps.toString())})}
   }
   if(exporting){
    LinearProgressIndicator(progress=progress/100f,modifier=Modifier.fillMaxWidth())
    Text("Processando: $progress%",color=Color(0xFFB7A4FF),fontSize=12.sp)
    OutlinedButton(onClick={transformer?.cancel();tempFile?.delete();transformer=null;exporting=false;status="Operação cancelada."},modifier=Modifier.fillMaxWidth()){Text("Cancelar")}
   }else{
    Button(onClick={startVideoToolExport(context,videoUri,false,videoOutputHeight,videoOutputFps,scope,{worker,file->transformer=worker;tempFile=file;exporting=true;extractingAudio=false;progress=0;status="Convertendo vídeo para MP4..."},{message->exporting=false;transformer=null;tempFile=null;status=message})},enabled=!exporting,modifier=Modifier.fillMaxWidth()){Text("Converter vídeo para MP4")}
    OutlinedButton(onClick={startVideoToolExport(context,videoUri,true,videoOutputHeight,videoOutputFps,scope,{worker,file->transformer=worker;tempFile=file;exporting=true;extractingAudio=true;progress=0;status="Extraindo áudio..."},{message->exporting=false;transformer=null;tempFile=null;status=message})},enabled=!exporting,modifier=Modifier.fillMaxWidth()){Text("Extrair áudio")}
   }
  }
  Text(status,color=Color(0xFFB7A4FF),fontSize=12.sp)
  Text("Conversões são processadas localmente e geram arquivos novos. A compatibilidade final depende dos codecs presentes no Android.",color=Color(0xFF8997AE),fontSize=11.sp)
 }
}
private fun startAudioTranscode(
 context:Context,
 uri:android.net.Uri,
 scope:kotlinx.coroutines.CoroutineScope,
 onStarted:(Transformer,File)->Unit,
 onFinished:(String)->Unit
){
 val file=File(context.cacheDir,"media_studio_audio_"+System.currentTimeMillis()+".m4a")
 val listener=object:Transformer.Listener{
  override fun onCompleted(composition:Composition,result:ExportResult){
   scope.launch{
    val saved=withContext(Dispatchers.IO){copyToolOutputToMediaStore(context,file,true)}
    file.delete()
    onFinished(if(saved)"Áudio AAC/M4A salvo em Music/MediaStudio." else "Conversão concluída, mas não foi possível salvar a faixa.")
   }
  }
  override fun onError(composition:Composition,result:ExportResult,exception:ExportException){
   file.delete()
   onFinished("Falha ao converter áudio: "+(exception.message?:"formato não suportado."))
  }
 }
 try{
  val edited=EditedMediaItem.Builder(MediaItem.fromUri(uri)).setRemoveVideo(true).build()
  val worker=Transformer.Builder(context).setAudioMimeType(MimeTypes.AUDIO_AAC).addListener(listener).build()
  onStarted(worker,file)
  worker.start(edited,file.absolutePath)
 }catch(e:Exception){file.delete();onFinished("Não foi possível iniciar a conversão: "+(e.message?:"erro desconhecido."))}
}

private fun startVideoToolExport(
 context:Context,
 uri:android.net.Uri,
 extractAudio:Boolean,
 outputHeight:Int,
 outputFps:Int,
 scope:kotlinx.coroutines.CoroutineScope,
 onStarted:(Transformer,File)->Unit,
 onFinished:(String)->Unit
){
 val suffix=if(extractAudio)"m4a" else "mp4"
 val file=File(context.cacheDir,"media_studio_tool_"+System.currentTimeMillis()+"."+suffix)
 val listener=object:Transformer.Listener{
  override fun onCompleted(composition:Composition,result:ExportResult){
   scope.launch{
    val saved=withContext(Dispatchers.IO){copyToolOutputToMediaStore(context,file,extractAudio)}
    file.delete()
    onFinished(if(saved){if(extractAudio)"Áudio salvo em Music/MediaStudio." else "Vídeo MP4 salvo em Movies/MediaStudio."}else "Processamento concluído, mas não foi possível salvar o arquivo.")
   }
  }
  override fun onError(composition:Composition,result:ExportResult,exception:ExportException){
   file.delete()
   onFinished("Falha no processamento: "+(exception.message?:"formato não suportado."))
  }
 }
 try{
  val builder=EditedMediaItem.Builder(MediaItem.fromUri(uri))
  if(extractAudio){
   builder.setRemoveVideo(true)
  }else{
   builder.setFrameRate(outputFps)
   builder.setEffects(Effects(emptyList(),listOf(Presentation.createForHeight(outputHeight))))
  }
  val worker=Transformer.Builder(context).addListener(listener).build()
  onStarted(worker,file)
  worker.start(builder.build(),file.absolutePath)
 }catch(e:Exception){file.delete();onFinished("Não foi possível iniciar: "+(e.message?:"erro desconhecido"))}
}
private fun copyToolOutputToMediaStore(context:Context,file:File,audio:Boolean):Boolean{
 if(!file.exists()||file.length()==0L)return false
 val collection=if(audio)MediaStore.Audio.Media.EXTERNAL_CONTENT_URI else MediaStore.Video.Media.EXTERNAL_CONTENT_URI
 val folder=if(audio)"Music/MediaStudio" else "Movies/MediaStudio"
 val ext=if(audio)"m4a" else "mp4"
 val mime=if(audio)"audio/mp4" else "video/mp4"
 val values=ContentValues().apply{
  put(MediaStore.MediaColumns.DISPLAY_NAME,"MEDIA_STUDIO_"+SimpleDateFormat("yyyyMMdd_HHmmss",Locale.US).format(Date())+"."+ext)
  put(MediaStore.MediaColumns.MIME_TYPE,mime)
  if(Build.VERSION.SDK_INT>=29)put(MediaStore.MediaColumns.RELATIVE_PATH,folder)
 }
 val destination=context.contentResolver.insert(collection,values)?:return false
 return try{
  val stream=context.contentResolver.openOutputStream(destination)
  if(stream==null){context.contentResolver.delete(destination,null,null);return false}
  stream.use{out->file.inputStream().use{input->input.copyTo(out)}}
  true
 }catch(_:Exception){context.contentResolver.delete(destination,null,null);false}
}

private fun exportConvertedImage(ctx:Context,source:Bitmap,format:String,maxSide:Int,quality:Int):Boolean{
 val longSide=maxOf(source.width,source.height)
 val scale=minOf(1f,maxSide.toFloat()/longSide.toFloat())
 val output=if(scale<1f)Bitmap.createScaledBitmap(source,(source.width*scale).toInt().coerceAtLeast(1),(source.height*scale).toInt().coerceAtLeast(1),true)else source
 val config=when(format){"PNG"->Bitmap.CompressFormat.PNG;"WEBP"->Bitmap.CompressFormat.WEBP;else->Bitmap.CompressFormat.JPEG}
 val ext=when(format){"PNG"->"png";"WEBP"->"webp";else->"jpg"}
 val mime=when(format){"PNG"->"image/png";"WEBP"->"image/webp";else->"image/jpeg"}
 val values=ContentValues().apply{
  put(MediaStore.Images.Media.DISPLAY_NAME,"MEDIA_STUDIO_"+SimpleDateFormat("yyyyMMdd_HHmmss",Locale.US).format(Date())+"."+ext)
  put(MediaStore.Images.Media.MIME_TYPE,mime)
  if(Build.VERSION.SDK_INT>=29)put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/MediaStudio")
 }
 val dest=ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values)?:return false
 val success=try{
  val stream=ctx.contentResolver.openOutputStream(dest)
  if(stream==null)false else stream.use{output.compress(config,quality.coerceIn(50,100),it)}
 }catch(_:Exception){false}
 if(!success)ctx.contentResolver.delete(dest,null,null)
 if(output!==source)output.recycle()
 return success
}
private data class ProjectLists(
 val photos:List<SavedPhotoProject>,
 val videos:List<SavedVideoProject>,
 val audio:List<SavedAudioProject>,
 val exports:List<ExportEntry>
)

@Composable private fun ProjectsScreen(
 modifier:Modifier,
 onBack:()->Unit,
 onOpenProject:(SavedPhotoProject)->Unit,
 onOpenVideoProject:(SavedVideoProject)->Unit,
 onOpenAudioProject:(SavedAudioProject)->Unit
){
 val context=LocalContext.current
 var exports by remember{mutableStateOf<List<ExportEntry>>(emptyList())}
 var projects by remember{mutableStateOf<List<SavedPhotoProject>>(emptyList())}
 var videoProjects by remember{mutableStateOf<List<SavedVideoProject>>(emptyList())}
 var audioProjects by remember{mutableStateOf<List<SavedAudioProject>>(emptyList())}
 var refreshProjects by remember{mutableIntStateOf(0)}
 var pendingDelete by remember{mutableStateOf<Pair<String,String>?>(null)}
 val scope=rememberCoroutineScope()
 LaunchedEffect(refreshProjects){
  val stored=withContext(Dispatchers.IO){
   ProjectLists(PhotoProjectStore.load(context),VideoProjectStore.load(context),AudioProjectStore.load(context),loadRecentExports(context))
  }
  projects=stored.photos
  videoProjects=stored.videos
  audioProjects=stored.audio
  exports=stored.exports
 }
 Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
  TextButton(onClick=onBack){Text("← Início")}
  Text("MEUS PROJETOS",color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Bold)
  Text("Edições salvas no aparelho",color=Color(0xFF9EABC2),fontSize=13.sp)
  if(projects.isEmpty())Text("Você ainda não salvou projetos. Abra uma foto no Photo Lab e use Salvar projeto.",color=Color(0xFFB7C2D6),fontSize=13.sp)
  projects.forEach{project->
   Card(onClick={onOpenProject(project)},colors=CardDefaults.cardColors(containerColor=Color(0xFF17233A)),shape=RoundedCornerShape(14.dp)){
    Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
     Text(project.name,color=Color.White,fontWeight=FontWeight.SemiBold)
     Text("Projeto de foto • "+SimpleDateFormat("dd/MM/yyyy HH:mm",Locale.getDefault()).format(Date(project.createdAt)),color=Color(0xFF9EABC2),fontSize=11.sp)
     Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
      Text("Toque para continuar editando",color=Color(0xFFB7A4FF),fontSize=11.sp,modifier=Modifier.weight(1f))
      TextButton(onClick={pendingDelete="photo" to project.id}){Text("Excluir")}
     }
    }
   }
  }
  Text("PROJETOS DE VÍDEO",color=Color(0xFFB7A4FF),fontWeight=FontWeight.Bold,fontSize=12.sp)
  if(videoProjects.isEmpty())Text("Ainda não há projetos de vídeo salvos.",color=Color(0xFFB7C2D6),fontSize=13.sp)
  videoProjects.forEach{project->
   Card(onClick={onOpenVideoProject(project)},colors=CardDefaults.cardColors(containerColor=Color(0xFF17233A)),shape=RoundedCornerShape(14.dp)){
    Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
     Text(project.name,color=Color.White,fontWeight=FontWeight.SemiBold)
     Text("Vídeo • "+project.sourceUris.size+" clipes • "+SimpleDateFormat("dd/MM/yyyy HH:mm",Locale.getDefault()).format(Date(project.createdAt)),color=Color(0xFF9EABC2),fontSize=11.sp)
     Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
      Text("Toque para reabrir a edição",color=Color(0xFFB7A4FF),fontSize=11.sp,modifier=Modifier.weight(1f))
      TextButton(onClick={pendingDelete="video" to project.id}){Text("Excluir")}
     }
    }
   }
  }
  Text("PROJETOS DE ÁUDIO",color=Color(0xFFB7A4FF),fontWeight=FontWeight.Bold,fontSize=12.sp)
  if(audioProjects.isEmpty())Text("Ainda não há projetos de áudio salvos.",color=Color(0xFFB7C2D6),fontSize=13.sp)
  audioProjects.forEach{project->
   Card(onClick={onOpenAudioProject(project)},colors=CardDefaults.cardColors(containerColor=Color(0xFF17233A)),shape=RoundedCornerShape(14.dp)){
    Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
     Text(project.name,color=Color.White,fontWeight=FontWeight.SemiBold)
     Text("Áudio • "+SimpleDateFormat("dd/MM/yyyy HH:mm",Locale.getDefault()).format(Date(project.createdAt)),color=Color(0xFF9EABC2),fontSize=11.sp)
     Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
      Text("Toque para reabrir o perfil de som",color=Color(0xFFB7A4FF),fontSize=11.sp,modifier=Modifier.weight(1f))
      TextButton(onClick={pendingDelete="audio" to project.id}){Text("Excluir")}
     }
    }
   }
  }
  Divider(color=Color(0xFF27344A))
  Text("EXPORTAÇÕES RECENTES",color=Color(0xFFB7A4FF),fontWeight=FontWeight.Bold,fontSize=12.sp)
  if(exports.isEmpty())Text("Ainda não há arquivos exportados pelo MEDIA STUDIO.",color=Color(0xFFB7C2D6),fontSize=13.sp)
  exports.forEach{entry->
   Card(colors=CardDefaults.cardColors(containerColor=Color(0xFF151D2D)),shape=RoundedCornerShape(14.dp)){
    Column(Modifier.fillMaxWidth().padding(14.dp)){
     Text(entry.name,color=Color.White,fontWeight=FontWeight.SemiBold)
     Text(entry.kind+" • "+entry.date,color=Color(0xFF9EABC2),fontSize=11.sp)
    }
   }
  }
 }
 if(pendingDelete!=null){
  AlertDialog(
   onDismissRequest={pendingDelete=null},
   title={Text("Excluir projeto?")},
   text={Text("Esta ação remove apenas o projeto salvo no MEDIA STUDIO. Os arquivos originais e exportados não serão apagados.")},
   confirmButton={
    TextButton(onClick={
     val target=pendingDelete
     pendingDelete=null
     if(target!=null)scope.launch{
      withContext(Dispatchers.IO){
       when(target.first){
        "photo"->PhotoProjectStore.delete(context,target.second)
        "video"->VideoProjectStore.delete(context,target.second)
        "audio"->AudioProjectStore.delete(context,target.second)
       }
      }
      refreshProjects++
     }
    }){Text("Excluir")}
   },
   dismissButton={TextButton(onClick={pendingDelete=null}){Text("Cancelar")}}
  )
 }
}

private data class ExportEntry(val name:String,val kind:String,val date:String,val timestamp:Long)
private fun loadRecentExports(context:Context):List<ExportEntry>{
 val list=mutableListOf<ExportEntry>()
 val collections=listOf(MediaStore.Images.Media.EXTERNAL_CONTENT_URI to "Imagem",MediaStore.Video.Media.EXTERNAL_CONTENT_URI to "Vídeo",MediaStore.Audio.Media.EXTERNAL_CONTENT_URI to "Áudio")
 for((collection,kind) in collections){
  try{
   val projection=arrayOf(MediaStore.MediaColumns.DISPLAY_NAME,MediaStore.MediaColumns.DATE_ADDED,MediaStore.MediaColumns.RELATIVE_PATH)
   val selection="${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
   context.contentResolver.query(collection,projection,selection,arrayOf("%MediaStudio%"),"${MediaStore.MediaColumns.DATE_ADDED} DESC")?.use{cursor->
    val nameIdx=cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
    val dateIdx=cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)
    while(cursor.moveToNext()){
     val name=cursor.getString(nameIdx)?:continue
     val date=Date(cursor.getLong(dateIdx)*1000L)
     list.add(ExportEntry(name,kind,SimpleDateFormat("dd/MM/yyyy HH:mm",Locale.getDefault()).format(date),cursor.getLong(dateIdx)))
    }
   }
  }catch(_:Exception){}
 }
 return list.sortedByDescending{it.timestamp}.take(30)
}

private data class PhotoAdjustments(
 val brightness:Float=0f,
 val contrast:Float=1f,
 val saturation:Float=1f,
 val temperature:Float=0f,
 val tint:Float=0f,
 val rotationDegrees:Int=0,
 val cropRatio:Float=0f
)

@Composable private fun PhotoLab(modifier:Modifier,uri:android.net.Uri?,project:SavedPhotoProject?,onPick:()->Unit,onBack:()->Unit) {
 val ctx=LocalContext.current
 val scope=rememberCoroutineScope()
 var source by remember(uri){mutableStateOf<Bitmap?>(null)}
 var edits by remember(uri,project?.id){
  mutableStateOf(PhotoAdjustments(
   brightness=project?.brightness ?: 0f,
   contrast=project?.contrast ?: 1f,
   saturation=project?.saturation ?: 1f,
   temperature=project?.temperature ?: 0f,
   tint=project?.tint ?: 0f,
   rotationDegrees=project?.rotationDegrees ?: 0,
   cropRatio=project?.cropRatio ?: 0f
  ))
 }
 val brightness=edits.brightness
 val contrast=edits.contrast
 val saturation=edits.saturation
 val temperature=edits.temperature
 val tint=edits.tint
 val undoStack=remember(uri,project?.id){mutableStateListOf<PhotoAdjustments>()}
 val redoStack=remember(uri,project?.id){mutableStateListOf<PhotoAdjustments>()}
 var aiResult by remember(uri){mutableStateOf<Bitmap?>(null)}
 var result by remember(uri){mutableStateOf<Bitmap?>(null)}
 var showOriginal by remember(uri,project?.id){mutableStateOf(false)}
 var currentProject by remember(uri,project?.id){mutableStateOf(project)}
 fun clearAiResult(){
  val old=aiResult
  aiResult=null
  if(old!=null)scope.launch{
   withFrameNanos{}
   if(old!==source && old!==result && !old.isRecycled)old.recycle()
  }
 }
 fun applyEdits(next:PhotoAdjustments,invalidateAi:Boolean=true){
  if(next!=edits){
   undoStack.add(edits)
   if(undoStack.size>40)undoStack.removeAt(0)
   redoStack.clear()
   edits=next
   if(invalidateAi)clearAiResult()
   showOriginal=false
  }
 }
 fun undoEdit(){
  if(undoStack.isNotEmpty()){
   redoStack.add(edits)
   edits=undoStack.removeAt(undoStack.lastIndex)
   clearAiResult()
   showOriginal=false
  }
 }
 fun redoEdit(){
  if(redoStack.isNotEmpty()){
   undoStack.add(edits)
   edits=redoStack.removeAt(redoStack.lastIndex)
   clearAiResult()
   showOriginal=false
  }
 }
 var savingProject by remember{mutableStateOf(false)}
 var status by remember(uri){mutableStateOf("")}
 var busy by remember(uri){mutableStateOf(false)}
 var exporting by remember{mutableStateOf(false)}

 LaunchedEffect(uri) {
  if(uri!=null) {
   busy=true
   val retired=listOfNotNull(source,result,aiResult).distinct()
   source=null
   result=null
   aiResult=null
   showOriginal=false
   // Let Compose replace the old preview before releasing its backing bitmaps.
   withFrameNanos { }
   retired.forEach{if(!it.isRecycled)it.recycle()}
   try {
    val decoded=withContext(Dispatchers.IO) {
     ctx.contentResolver.openInputStream(uri)?.use{decodePreview(it)}
    }
    source=decoded
    if(source==null)status="Não foi possível abrir esta imagem."
   } catch(e:Exception) { status=e.message ?: "Falha ao carregar a imagem." }
   finally { busy=false }
  }
 }
 LaunchedEffect(source,brightness,contrast,saturation,temperature,tint) {
  val snapshot=source?.takeIf{!it.isRecycled}?.copy(Bitmap.Config.ARGB_8888,false)
  val updated=try{
   withContext(Dispatchers.Default) {
    snapshot?.let{adjust(it,brightness,contrast,saturation,temperature,tint)}
   }
  }finally{
   if(snapshot!=null && !snapshot.isRecycled)snapshot.recycle()
  }
  val previous=result
  result=updated
  if(previous!=null && previous!==source && previous!==aiResult && previous!==updated && !previous.isRecycled)previous.recycle()
 }
 val finalBitmap=remember(aiResult,result,edits.rotationDegrees,edits.cropRatio){
  (aiResult ?: result)?.let{transformPhoto(it,edits.rotationDegrees,edits.cropRatio)}
 }
 val displayed=if(showOriginal)source else finalBitmap
 val latestBitmaps by rememberUpdatedState(listOfNotNull(source,result,aiResult,finalBitmap).distinct())
 DisposableEffect(Unit){
  onDispose{
   latestBitmaps.forEach{bitmap->if(!bitmap.isRecycled)bitmap.recycle()}
  }
 }
 DisposableEffect(finalBitmap,source,result,aiResult){
  onDispose{
   if(finalBitmap!=null && finalBitmap!==source && finalBitmap!==result && finalBitmap!==aiResult && !finalBitmap.isRecycled)finalBitmap.recycle()
  }
 }

 Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
  Row(verticalAlignment=Alignment.CenterVertically) {
   TextButton(onClick=onBack){Text("← Voltar")}
   Text("PHOTO LAB",color=Color.White,fontWeight=FontWeight.Bold)
   Spacer(Modifier.weight(1f))
   TextButton(onClick=onPick,enabled=!busy && !exporting){Text("Abrir foto")}
  }
  if(busy && source==null) {
   Box(Modifier.fillMaxWidth().height(300.dp),contentAlignment=Alignment.Center){CircularProgressIndicator()}
  } else if(source==null) {
   Box(Modifier.fillMaxWidth().height(300.dp),contentAlignment=Alignment.Center) {
    Column(horizontalAlignment=Alignment.CenterHorizontally) {
     Text("Escolha uma imagem para editar",color=Color.White)
     Button(onClick=onPick){Text("Selecionar imagem")}
    }
   }
  } else {
   Card(Modifier.fillMaxWidth().height(280.dp),colors=CardDefaults.cardColors(containerColor=Color(0xFF151D2D))) {
    displayed?.let{Image(it.asImageBitmap(),null,Modifier.fillMaxSize().padding(6.dp),contentScale=ContentScale.Fit)}
   }
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
    Text(if(showOriginal)"Original" else if(aiResult!=null)"IA x4 aplicada" else "Prévia editada",color=Color(0xFFB7A4FF),fontSize=12.sp,fontWeight=FontWeight.SemiBold)
    TextButton(onClick={showOriginal=!showOriginal},enabled=!busy && !exporting){Text(if(showOriginal)"Ver edição" else "Comparar original")}
   }
   Text("AJUSTES",color=Color(0xFFB7A4FF),fontWeight=FontWeight.Bold,fontSize=12.sp)
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
    OutlinedButton(onClick={undoEdit()},enabled=undoStack.isNotEmpty() && !busy && !exporting,modifier=Modifier.weight(1f)){Text("Desfazer")}
    OutlinedButton(onClick={redoEdit()},enabled=redoStack.isNotEmpty() && !busy && !exporting,modifier=Modifier.weight(1f)){Text("Refazer")}
   }
   Adjust("Brilho",brightness,-0.5f..0.5f,enabled=!busy && !exporting){applyEdits(edits.copy(brightness=it))}
   Adjust("Contraste",contrast,0.5f..1.8f,enabled=!busy && !exporting){applyEdits(edits.copy(contrast=it))}
   Adjust("Saturação",saturation,0f..2f,enabled=!busy && !exporting){applyEdits(edits.copy(saturation=it))}
   Adjust("Temperatura",temperature,-1f..1f,enabled=!busy && !exporting){applyEdits(edits.copy(temperature=it))}
   Adjust("Matiz",tint,-1f..1f,enabled=!busy && !exporting){applyEdits(edits.copy(tint=it))}
   Text("RECORTE",color=Color(0xFFB7A4FF),fontWeight=FontWeight.Bold,fontSize=12.sp)
   Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
    listOf(0f to "Original",1f to "1:1",1.3333334f to "4:3",1.7777778f to "16:9").forEach{(ratio,label)->FilterChip(selected=if(ratio==0f)edits.cropRatio==0f else kotlin.math.abs(edits.cropRatio-ratio)<0.01f,onClick={applyEdits(edits.copy(cropRatio=ratio),invalidateAi=false)},enabled=!busy && !exporting,label={Text(label)})}
   }
   Text("ROTAÇÃO",color=Color(0xFFB7A4FF),fontWeight=FontWeight.Bold,fontSize=12.sp)
   Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
    listOf(0,90,180,270).forEach{degrees->FilterChip(selected=edits.rotationDegrees==degrees,onClick={applyEdits(edits.copy(rotationDegrees=degrees),invalidateAi=false)},enabled=!busy && !exporting,label={Text(degrees.toString()+"°")})}
   }

   Card(colors=CardDefaults.cardColors(containerColor=Color(0xFF17233A)),shape=RoundedCornerShape(18.dp)) {
    Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
     Text("AI PHOTO ENHANCE",color=Color(0xFFB7A4FF),fontSize=11.sp,fontWeight=FontWeight.Bold)
     Text("Modelo neural x4 processado em blocos no próprio celular. A saída é limitada a 4096 px no lado maior para controlar memória. Na primeira utilização, o modelo é baixado; depois pode funcionar offline.",color=Color(0xFFB7C2D6),fontSize=12.sp)
     Button(onClick={
      val input=result ?: source
      if(input!=null && !busy && !input.isRecycled) {
       busy=true
       showOriginal=false
       status="Preparando o modelo e aprimorando a imagem..."
       scope.launch {
        var inputSnapshot:Bitmap?=null
        try {
         inputSnapshot=input.copy(Bitmap.Config.ARGB_8888,false)
          ?: throw IllegalStateException("Sem memória para criar uma cópia segura da imagem.")
         val enhanced=withContext(Dispatchers.IO){OfflinePhotoEnhancer.enhance(ctx,inputSnapshot)}
         val previousAi=aiResult
         aiResult=enhanced
         if(previousAi!=null && previousAi!==source && previousAi!==result && !previousAi.isRecycled)previousAi.recycle()
         status="Aprimoramento concluído. A imagem original continua intacta."
        } catch(e:Exception) {
         status="Não foi possível aprimorar: "+(e.message ?: "erro no modelo ou no processamento.")
        } finally {
         inputSnapshot?.let{if(!it.isRecycled)it.recycle()}
         busy=false
        }
       }
      }
     },enabled=!busy && !exporting,modifier=Modifier.fillMaxWidth()) {
      Text(if(busy)"Processando..." else "Aprimorar com IA x4")
     }
     if(busy)LinearProgressIndicator(modifier=Modifier.fillMaxWidth())
    }
   }
   Button(onClick={
    if(uri!=null && !savingProject){
     savingProject=true
     scope.launch{
      try{
       val saved=withContext(Dispatchers.IO){
        PhotoProjectStore.save(ctx,uri,currentProject?.id,brightness,contrast,saturation,temperature,tint,edits.rotationDegrees,edits.cropRatio)
       }
       currentProject=saved
       status="Projeto salvo em Meus Projetos."
      }catch(e:Exception){status=e.message ?: "Não foi possível salvar o projeto."}
      finally{savingProject=false}
     }
    }
   },enabled=uri!=null && !busy && !savingProject && !exporting,modifier=Modifier.fillMaxWidth()){
    Text(if(savingProject)"Salvando projeto..." else "Salvar projeto")
   }
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
    OutlinedButton(onClick={
     applyEdits(PhotoAdjustments());showOriginal=false;status=""
    },enabled=!busy && !exporting,modifier=Modifier.weight(1f)){Text("Redefinir")}
    Button(onClick={
     val outputWasAiEnhanced=aiResult!=null
     val bitmapToSave=finalBitmap
     val originalUri=uri
     val settings=edits
     if(bitmapToSave!=null && originalUri!=null)scope.launch {
      exporting=true
      var original:Bitmap?=null
      var adjustedFull:Bitmap?=null
      var output:Bitmap?=null
      try{
       if(outputWasAiEnhanced){
        output=bitmapToSave.copy(Bitmap.Config.ARGB_8888,false)
         ?: throw IllegalStateException("Sem memória para criar a imagem de exportação.")
       }else{
        original=withContext(Dispatchers.IO){
         ctx.contentResolver.openInputStream(originalUri)?.use{decodePreview(it,choosePhotoExportEdge(ctx))}
        } ?: throw IllegalStateException("Não foi possível reler o arquivo original.")
        adjustedFull=withContext(Dispatchers.Default){
         adjust(original!!,settings.brightness,settings.contrast,settings.saturation,settings.temperature,settings.tint)
        }
        original?.recycle()
        original=null
        output=withContext(Dispatchers.Default){
         transformPhoto(adjustedFull!!,settings.rotationDegrees,settings.cropRatio)
        }
        if(output!==adjustedFull){adjustedFull?.recycle();adjustedFull=null}
       }
       val saved=withContext(Dispatchers.IO){export(ctx,output!!)}
       status=if(saved)"Exportada em Pictures/MediaStudio" else "Falha ao exportar."
      }catch(e:Exception){
       status=e.message ?: "Falha ao preparar a exportação."
      }finally{
       original?.let{if(!it.isRecycled)it.recycle()}
       adjustedFull?.let{if(!it.isRecycled)it.recycle()}
       output?.let{if(!it.isRecycled)it.recycle()}
       exporting=false
      }
     }
    },enabled=finalBitmap!=null && !busy && !exporting,modifier=Modifier.weight(1f)){
     Text(if(exporting)"Exportando..." else "Exportar")
    }
   }
   Text(status,color=Color(0xFFB7A4FF),fontSize=12.sp)
   Text("A exportação normal relê o original e adapta a resolução à memória disponível (até 6144 px). A saída de IA é limitada pelo próprio processamento. Nenhum método recupera fielmente detalhes ausentes.",color=Color(0xFF8997AE),fontSize=11.sp)
  }
 }
}

@Composable private fun Adjust(label:String,value:Float,range:ClosedFloatingPointRange<Float>,enabled:Boolean=true,change:(Float)->Unit) {
 Row(verticalAlignment=Alignment.CenterVertically){Text(label,color=Color.White,fontSize=13.sp);Spacer(Modifier.weight(1f));Text(String.format(Locale.US,"%.2f",value),color=Color.LightGray,fontSize=12.sp)}
 Slider(value=value,onValueChange=change,valueRange=range,enabled=enabled)
}
private fun decodePreview(input: java.io.InputStream, maxSide:Int=3072): Bitmap? {
 val bytes=input.readBytes()
 val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true}
 BitmapFactory.decodeByteArray(bytes,0,bytes.size,bounds)
 if(bounds.outWidth<=0 || bounds.outHeight<=0)return null
 var sample=1
 while(bounds.outWidth/sample>maxSide || bounds.outHeight/sample>maxSide) sample*=2
 val options=BitmapFactory.Options().apply{inSampleSize=sample;inPreferredConfig=Bitmap.Config.ARGB_8888}
 val decoded=BitmapFactory.decodeByteArray(bytes,0,bytes.size,options)?:return null
 val orientation=try{
  ExifInterface(ByteArrayInputStream(bytes)).getAttributeInt(ExifInterface.TAG_ORIENTATION,ExifInterface.ORIENTATION_NORMAL)
 }catch(_:Exception){ExifInterface.ORIENTATION_NORMAL}
 val matrix=Matrix()
 when(orientation){
  ExifInterface.ORIENTATION_FLIP_HORIZONTAL->matrix.setScale(-1f,1f)
  ExifInterface.ORIENTATION_ROTATE_180->matrix.setRotate(180f)
  ExifInterface.ORIENTATION_FLIP_VERTICAL->matrix.setScale(1f,-1f)
  ExifInterface.ORIENTATION_TRANSPOSE->{matrix.setRotate(90f);matrix.postScale(-1f,1f)}
  ExifInterface.ORIENTATION_ROTATE_90->matrix.setRotate(90f)
  ExifInterface.ORIENTATION_TRANSVERSE->{matrix.setRotate(270f);matrix.postScale(-1f,1f)}
  ExifInterface.ORIENTATION_ROTATE_270->matrix.setRotate(270f)
 }
 if(matrix.isIdentity)return decoded
 val oriented=Bitmap.createBitmap(decoded,0,0,decoded.width,decoded.height,matrix,true)
 if(oriented!==decoded)decoded.recycle()
 return oriented
}
private fun choosePhotoExportEdge(context:Context):Int{
 val manager=context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
 val memory=ActivityManager.MemoryInfo().also{manager.getMemoryInfo(it)}
 return when{
  memory.availMem>=5_000_000_000L->6144
  memory.availMem>=2_500_000_000L->4096
  else->3072
 }
}
private fun adjust(src:Bitmap,brightness:Float,contrast:Float,saturation:Float,temperature:Float,tint:Float):Bitmap {
 val out=Bitmap.createBitmap(src.width,src.height,Bitmap.Config.ARGB_8888)
 val sat=ColorMatrix().apply{setSaturation(saturation)}
 val c=contrast;val t=128f*(1f-c)+brightness*255f
 val warm=temperature*24f; val magenta=tint*16f
  val cm=ColorMatrix(floatArrayOf(c,0f,0f,0f,t+warm+magenta,0f,c,0f,0f,t-magenta*2f,0f,0f,c,0f,t-warm+magenta,0f,0f,0f,1f,0f))
 sat.postConcat(cm)
 Canvas(out).drawBitmap(src,0f,0f,Paint(Paint.ANTI_ALIAS_FLAG).apply{colorFilter=ColorMatrixColorFilter(sat)})
 return out
}
private fun transformPhoto(source:Bitmap,rotationDegrees:Int,cropRatio:Float):Bitmap {
 val rotated=if(rotationDegrees%360!=0){
  val matrix=android.graphics.Matrix().apply{postRotate(rotationDegrees.toFloat())}
  Bitmap.createBitmap(source,0,0,source.width,source.height,matrix,true)
 }else source
 if(cropRatio<=0f)return rotated
 val currentRatio=rotated.width.toFloat()/rotated.height.toFloat()
 val cropWidth: Int
 val cropHeight: Int
 if(currentRatio>cropRatio){
  cropHeight=rotated.height
  cropWidth=(cropHeight*cropRatio).toInt().coerceIn(1,rotated.width)
 }else{
  cropWidth=rotated.width
  cropHeight=(cropWidth/cropRatio).toInt().coerceIn(1,rotated.height)
 }
 val left=(rotated.width-cropWidth)/2
 val top=(rotated.height-cropHeight)/2
 val cropped=Bitmap.createBitmap(rotated,left,top,cropWidth,cropHeight)
 if(rotated!==source && cropped!==rotated)rotated.recycle()
 return cropped
}
private fun export(ctx:android.content.Context,b:Bitmap):Boolean {
 val v=ContentValues().apply{put(MediaStore.Images.Media.DISPLAY_NAME,"MEDIA_STUDIO_"+SimpleDateFormat("yyyyMMdd_HHmmss",Locale.US).format(Date())+".jpg");put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg");if(Build.VERSION.SDK_INT>=29)put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/MediaStudio")}
 val uri=ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v)?:return false
 return try{
  val stream=ctx.contentResolver.openOutputStream(uri)
  if(stream==null){ctx.contentResolver.delete(uri,null,null);false}else stream.use{b.compress(Bitmap.CompressFormat.JPEG,95,it)}
 }catch(e:Exception){ctx.contentResolver.delete(uri,null,null);false}
}
private fun persistVideoUri(context:Context,uri:android.net.Uri){
 try{
  context.contentResolver.takePersistableUriPermission(uri,android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
 }catch(_:SecurityException){}catch(_:IllegalArgumentException){}
}

@Composable private fun ModuleScreen(modifier:Modifier,title:String,onBack:()->Unit) {
 Column(modifier.fillMaxSize().padding(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
  TextButton(onClick=onBack){Text("← Início")}
  Text(title,color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Bold)
  Text("Módulo em desenvolvimento. A base do MEDIA STUDIO está sendo construída por etapas, com processamento local e sem serviços pagos.",color=Color(0xFFB7C2D6),fontSize=15.sp)
 }
}

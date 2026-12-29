package com.mediastudio.app.ui

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class Page { HOME, PHOTO, VIDEO, AUDIO, TOOLS, PROJECTS, SMART }
private data class Module(val title:String,val detail:String,val page:Page)

@Composable
fun MediaStudioApp() {
 var page by remember { mutableStateOf(Page.HOME) }
 var photoUri by remember { mutableStateOf<android.net.Uri?>(null) }
 var videoUri by remember { mutableStateOf<android.net.Uri?>(null) }
 val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if(uri!=null){photoUri=uri;page=Page.PHOTO} }
 val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if(uri!=null){videoUri=uri;page=Page.VIDEO} }
 val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if(uri!=null) page=Page.AUDIO }
 Scaffold(containerColor=Color(0xFF090D18),bottomBar={
  NavigationBar(containerColor=Color(0xFF111827)) {
   NavigationBarItem(page==Page.HOME,{page=Page.HOME},{Text("⌂")},label={Text("Início")})
   NavigationBarItem(page==Page.PHOTO,{photoPicker.launch("image/*")},{Text("▧")},label={Text("Fotos")})
   NavigationBarItem(page==Page.VIDEO,{picker.launch("video/*")},{Text("▷")},label={Text("Vídeos")})
   NavigationBarItem(page==Page.AUDIO,{audioPicker.launch("audio/*")},{Text("♫")},label={Text("Áudio")})
  }
 }) { pad ->
  when(page) {
   Page.HOME -> Home(Modifier.padding(pad),{photoPicker.launch("image/*")},{picker.launch("video/*")},{audioPicker.launch("audio/*")},{page=it})
   Page.PHOTO -> PhotoLab(Modifier.padding(pad),photoUri,{photoPicker.launch("image/*")},{page=Page.HOME})
   Page.VIDEO -> VideoLab(Modifier.padding(pad),videoUri,{picker.launch("video/*")},{page=Page.HOME})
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
   items(modules) { m -> Card(onClick={if(m.page==Page.PHOTO)onPhoto() else if(m.page==Page.VIDEO)onVideo() else if(m.page==Page.AUDIO)onAudio() else onPage(m.page)},colors=CardDefaults.cardColors(containerColor=Color(0xFF151D2D)),shape=RoundedCornerShape(18.dp),modifier=Modifier.height(112.dp)) {
    Column(Modifier.fillMaxSize().padding(14.dp),verticalArrangement=Arrangement.Bottom) { Text(m.title,color=Color.White,fontWeight=FontWeight.SemiBold); Text(m.detail,color=Color(0xFF9EABC2),fontSize=11.sp) }
   } }
  }
 }
}


@Composable private fun VideoLab(modifier:Modifier,uri:android.net.Uri?,onPick:()->Unit,onBack:()->Unit) {
 val context=LocalContext.current
 Column(modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
  Row(verticalAlignment=Alignment.CenterVertically) {
   TextButton(onClick=onBack){Text("← Voltar")}
   Text("VIDEO LAB",color=Color.White,fontWeight=FontWeight.Bold)
   Spacer(Modifier.weight(1f))
   TextButton(onClick=onPick){Text("Abrir vídeo")}
  }
  if(uri==null) {
   Box(Modifier.fillMaxWidth().weight(1f),contentAlignment=Alignment.Center) {
    Column(horizontalAlignment=Alignment.CenterHorizontally) {
     Text("Escolha um vídeo para reproduzir",color=Color.White)
     Button(onClick=onPick){Text("Selecionar vídeo")}
    }
   }
  } else {
   val player= remember(context,uri) {
    ExoPlayer.Builder(context).build().apply {
     setMediaItem(MediaItem.fromUri(uri))
     prepare()
    }
   }
   DisposableEffect(player) { onDispose { player.release() } }
   AndroidView(
    factory={ viewContext -> PlayerView(viewContext).apply { this.player=player; useController=true } },
    update={ it.player=player },
    modifier=Modifier.fillMaxWidth().height(250.dp)
   )
   Text("REPRODUÇÃO LOCAL",color=Color(0xFFB7A4FF),fontWeight=FontWeight.Bold,fontSize=11.sp)
   Text("Reprodução e busca na linha do tempo usam o player do Android. O arquivo original não é alterado.",color=Color(0xFFB7C2D6),fontSize=14.sp)
   OutlinedButton(onClick=onPick){Text("Trocar vídeo")}
  }
 }
}

@Composable private fun PhotoLab(modifier:Modifier,uri:android.net.Uri?,onPick:()->Unit,onBack:()->Unit) {
 val ctx= LocalContext.current; val scope= rememberCoroutineScope()
 var source by remember(uri){mutableStateOf<Bitmap?>(null)}
 var brightness by remember{mutableFloatStateOf(0f)}; var contrast by remember{mutableFloatStateOf(1f)}; var saturation by remember{mutableFloatStateOf(1f)}
  var temperature by remember{mutableFloatStateOf(0f)}; var tint by remember{mutableFloatStateOf(0f)}; var showOriginal by remember{mutableStateOf(false)}
 var status by remember{mutableStateOf("")}; var busy by remember{mutableStateOf(false)}
 LaunchedEffect(uri){if(uri!=null){busy=true;source=withContext(Dispatchers.IO){ctx.contentResolver.openInputStream(uri)?.use{decodePreview(it)}};busy=false}}
  var result by remember { mutableStateOf<Bitmap?>(null) }
  LaunchedEffect(source,brightness,contrast,saturation) {
   result = withContext(Dispatchers.Default) { source?.let { adjust(it,brightness,contrast,saturation,temperature,tint) } }
  }
  val rendered = result
 Column(modifier.fillMaxSize().padding(16.dp)) {
  Row(verticalAlignment=Alignment.CenterVertically){TextButton(onClick=onBack){Text("← Voltar")};Text("PHOTO LAB",color=Color.White,fontWeight=FontWeight.Bold);Spacer(Modifier.weight(1f));TextButton(onClick=onPick){Text("Abrir foto")}}
  if(busy) Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){CircularProgressIndicator()}
  else if(rendered==null) Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Text("Escolha uma imagem",color=Color.White);Button(onClick=onPick){Text("Selecionar imagem")}}}
  else {
   Card(Modifier.fillMaxWidth().weight(1f),colors=CardDefaults.cardColors(containerColor=Color(0xFF151D2D))) { Image(rendered!!.asImageBitmap(),null,Modifier.fillMaxSize().padding(6.dp),contentScale=ContentScale.Fit) }
   Spacer(Modifier.height(8.dp)); Text("AJUSTES",color=Color(0xFFB7A4FF),fontWeight=FontWeight.Bold)
   Adjust("Brilho",brightness,-0.5f..0.5f){brightness=it};Adjust("Contraste",contrast,0.5f..1.8f){contrast=it};Adjust("Saturação",saturation,0f..2f){saturation=it}
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
    OutlinedButton(onClick={brightness=0f;contrast=1f;saturation=1f;temperature=0f;tint=0f;showOriginal=false},modifier=Modifier.weight(1f)){Text("Redefinir")}
    Button(onClick={
      val bitmapToSave = rendered
      if (bitmapToSave != null) scope.launch {
       val ok=withContext(Dispatchers.IO){export(ctx,bitmapToSave)}
       status=if(ok)"Exportada em Pictures/MediaStudio" else "Falha ao exportar"
      }
     },modifier=Modifier.weight(1f)){Text("Exportar")}
   }
   Text(status,color=Color(0xFFB7A4FF),fontSize=12.sp)
  }
 }
}

@Composable private fun Adjust(label:String,value:Float,range:ClosedFloatingPointRange<Float>,change:(Float)->Unit) {
 Row(verticalAlignment=Alignment.CenterVertically){Text(label,color=Color.White,fontSize=13.sp);Spacer(Modifier.weight(1f));Text(String.format(Locale.US,"%.2f",value),color=Color.LightGray,fontSize=12.sp)}
 Slider(value=value,onValueChange=change,valueRange=range)
}
private fun decodePreview(input: java.io.InputStream): Bitmap? {
 val bytes=input.readBytes()
 val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true}
 BitmapFactory.decodeByteArray(bytes,0,bytes.size,bounds)
 var sample=1
 while(bounds.outWidth/sample>3072 || bounds.outHeight/sample>3072) sample*=2
 val options=BitmapFactory.Options().apply{inSampleSize=sample;inPreferredConfig=Bitmap.Config.ARGB_8888}
 return BitmapFactory.decodeByteArray(bytes,0,bytes.size,options)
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
private fun export(ctx:android.content.Context,b:Bitmap):Boolean {
 val v=ContentValues().apply{put(MediaStore.Images.Media.DISPLAY_NAME,"MEDIA_STUDIO_"+SimpleDateFormat("yyyyMMdd_HHmmss",Locale.US).format(Date())+".jpg");put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg");if(Build.VERSION.SDK_INT>=29)put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/MediaStudio")}
 val uri=ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v)?:return false
 return try{ctx.contentResolver.openOutputStream(uri)?.use{b.compress(Bitmap.CompressFormat.JPEG,95,it)}?:false}catch(e:Exception){ctx.contentResolver.delete(uri,null,null);false}
}
@Composable private fun ModuleScreen(modifier:Modifier,title:String,onBack:()->Unit) {
 Column(modifier.fillMaxSize().padding(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
  TextButton(onClick=onBack){Text("← Início")}
  Text(title,color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Bold)
  Text("Módulo em desenvolvimento. A base do MEDIA STUDIO está sendo construída por etapas, com processamento local e sem serviços pagos.",color=Color(0xFFB7C2D6),fontSize=15.sp)
 }
}

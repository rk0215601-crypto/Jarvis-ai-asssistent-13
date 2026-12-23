package com.aly.elevenvoicestudio
import android.content.ContentValues
import android.media.MediaPlayer
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
private val blue=Color(0xFF356AE6);private val ink=Color(0xFF17243B);private val muted=Color(0xFF718096);private val bg=Color(0xFFF5F7FC)
class MainActivity:ComponentActivity(){
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);val p=getSharedPreferences("studio",MODE_PRIVATE);setContent{MaterialTheme(colorScheme=lightColorScheme(primary=blue,background=bg)){Studio(KeyVault.decrypt(p.getString("key","").orEmpty())){p.edit().putString("key",KeyVault.encrypt(it)).apply()}}}}
}
@Composable private fun Studio(saved:String,save:(String)->Unit){
 val ctx= LocalContext.current;val scope= rememberCoroutineScope();val api= remember{ElevenApi()}
 var tab by remember{mutableIntStateOf(0)};var key by remember{mutableStateOf(saved)};var keyText by remember{mutableStateOf(saved)}
 var script by remember{mutableStateOf("")};var voiceId by remember{mutableStateOf("")};var voices by remember{mutableStateOf(emptyList<Voice>())}
 var audio by remember{mutableStateOf<File?>(null)};var busy by remember{mutableStateOf(false)};var msg by remember{mutableStateOf("Add your API key to begin.")};var player by remember{mutableStateOf<MediaPlayer?>(null)}
 fun launchTask(work:suspend()->Unit){if(busy)return;scope.launch{busy=true;try{work()}catch(e:Exception){msg=e.message?:"Request failed."}finally{busy=false}}}
 Scaffold(containerColor=bg,topBar={Column(Modifier.fillMaxWidth().background(Color.White).padding(22.dp)){Text("ELEVEN VOICE STUDIO",color=blue,fontSize=11.sp,fontWeight=FontWeight.Bold);Text("Create natural speech",color=ink,fontSize=25.sp,fontWeight=FontWeight.Bold);Text("Your personal voice workspace",color=muted,fontSize=13.sp)}},bottomBar={NavigationBar(containerColor=Color.White){listOf("Create","Voices","API").forEachIndexed{i,s->NavigationBarItem(selected=tab==i,onClick={tab=i},icon={Icon(if(i==0)Icons.Default.GraphicEq else if(i==1)Icons.Default.RecordVoiceOver else Icons.Default.Key,null)},label={Text(s)})}}}){pad->
 Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(18.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
  Card(shape=RoundedCornerShape(22.dp),colors=CardDefaults.cardColors(containerColor=Color.White)){Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
   if(tab==0){
    Text("Text to speech",color=ink,fontSize=19.sp,fontWeight=FontWeight.Bold);Text("Enter a script and generate an MP3.",color=muted,fontSize=13.sp)
    OutlinedTextField(script,{script=it},Modifier.fillMaxWidth().height(165.dp),label={Text("Your text")})
    OutlinedTextField(voiceId,{voiceId=it},Modifier.fillMaxWidth(),label={Text("Voice ID")},singleLine=true)
    Button(onClick={if(key.isBlank())msg="Save your API key in API tab." else if(script.isBlank()||voiceId.isBlank())msg="Enter text and Voice ID." else launchTask{msg="Generating audio...";val bytes=withContext(Dispatchers.IO){api.speak(key,voiceId.trim(),script.trim())};audio=File(ctx.cacheDir,"generated_voice.mp3").apply{writeBytes(bytes)};msg="Audio generated successfully."}},enabled=!busy,modifier=Modifier.fillMaxWidth().height(50.dp)){if(busy)CircularProgressIndicator(Modifier.size(20.dp),color=Color.White)else Icon(Icons.Default.AutoAwesome,null);Spacer(Modifier.width(8.dp));Text("Generate voice")}
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
     OutlinedButton(onClick={val f=audio;if(f==null)msg="Generate audio first." else try{player?.release();player=MediaPlayer().apply{setDataSource(f.absolutePath);prepare();start()}}catch(e:Exception){msg=e.message?:"Playback error"}},modifier=Modifier.weight(1f)){Icon(Icons.Default.PlayArrow,null);Text(" Play")}
     OutlinedButton(onClick={val f=audio;if(f==null){msg="Generate audio first."}else try{val v=ContentValues().apply{put(MediaStore.Audio.Media.DISPLAY_NAME,"ElevenVoice.mp3");put(MediaStore.Audio.Media.MIME_TYPE,"audio/mpeg");put(MediaStore.Audio.Media.RELATIVE_PATH,"Music/Eleven Voice Studio")};val u=ctx.contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,v);if(u!=null)ctx.contentResolver.openOutputStream(u)?.use{o->f.inputStream().use{it.copyTo(o)}};msg="Saved to Music/Eleven Voice Studio."}catch(e:Exception){msg=e.message?:"Save failed"}},modifier=Modifier.weight(1f)){Icon(Icons.Default.Download,null);Text(" Save")}
    }
   }else if(tab==1){
    Text("Your voices",color=ink,fontSize=19.sp,fontWeight=FontWeight.Bold);Text("Load and select voices from your account.",color=muted,fontSize=13.sp)
    Button(onClick={if(key.isBlank())msg="Save API key first." else launchTask{voices=withContext(Dispatchers.IO){api.voices(key)};msg="Loaded "+voices.size+" voices."}},enabled=!busy,modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.Refresh,null);Text(" Refresh voices")}
    if(voices.isEmpty())Text("No voices loaded yet.",color=muted)
    voices.forEach{v->Row(Modifier.fillMaxWidth().clickable{voiceId=v.id;tab=0}.padding(vertical=9.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(v.name,color=ink,fontWeight=FontWeight.SemiBold);Text(v.id,color=muted,fontSize=11.sp)};Icon(Icons.Default.ChevronRight,null,tint=blue)};HorizontalDivider()}
   }else{
    Text("API connection",color=ink,fontSize=19.sp,fontWeight=FontWeight.Bold);Text("Your key is encrypted and stored on this device.",color=muted,fontSize=13.sp)
    OutlinedTextField(keyText,{keyText=it},Modifier.fillMaxWidth(),label={Text("ElevenLabs API key")},singleLine=true,visualTransformation=PasswordVisualTransformation())
    Button(onClick={if(keyText.isBlank())msg="Paste your API key first." else launchTask{msg="Testing API key...";withContext(Dispatchers.IO){api.voices(keyText.trim())};key=keyText.trim();save(key);msg="Connected. API key saved securely."}},enabled=!busy,modifier=Modifier.fillMaxWidth().height(50.dp)){Icon(Icons.Default.VerifiedUser,null);Spacer(Modifier.width(8.dp));Text("Test & save API key")}
    TextButton(onClick={key="";keyText="";save("");msg="API key removed from this device."}){Text("Remove saved API key",color=Color(0xFFCC4655))}
   }
  }}
  Card(shape=RoundedCornerShape(15.dp),colors=CardDefaults.cardColors(containerColor=Color(0xFFEAF0FF))){Row(Modifier.padding(14.dp),verticalAlignment=Alignment.Top){Icon(Icons.Default.Info,null,tint=blue);Spacer(Modifier.width(9.dp));Text(msg,color=ink,fontSize=13.sp)}}
  Text("Generation uses your ElevenLabs account and may consume plan credits.",color=muted,fontSize=11.sp)
 }
}}

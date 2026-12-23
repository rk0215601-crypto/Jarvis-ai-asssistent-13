package com.aly.elevenvoicestudio
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.OkHttpClient
import org.json.JSONObject
import java.util.concurrent.TimeUnit
data class Voice(val id:String,val name:String)
class ElevenApi {
 private val client=OkHttpClient.Builder().connectTimeout(25,TimeUnit.SECONDS).readTimeout(90,TimeUnit.SECONDS).build()
 fun voices(key:String):List<Voice>{
  val q=Request.Builder().url("https://api.elevenlabs.io/v1/voices").header("xi-api-key",key).build()
  client.newCall(q).execute().use{r->val b=r.body?.string().orEmpty();if(!r.isSuccessful)throw failure(r.code,b);val a=JSONObject(b).optJSONArray("voices")?:return emptyList();return (0 until a.length()).mapNotNull{i->a.optJSONObject(i)?.let{v->Voice(v.optString("voice_id"),v.optString("name"))}}}
 }
 fun speak(key:String,id:String,text:String):ByteArray{
  val j=JSONObject().put("text",text).put("model_id","eleven_turbo_v2_5").put("voice_settings",JSONObject().put("stability",0.5).put("similarity_boost",0.75))
  val q=Request.Builder().url("https://api.elevenlabs.io/v1/text-to-speech/$id?output_format=mp3_44100_128").header("xi-api-key",key).post(j.toString().toRequestBody("application/json".toMediaType())).build()
  client.newCall(q).execute().use{r->val b=r.body?.bytes()?:byteArrayOf();if(!r.isSuccessful)throw failure(r.code,String(b));return b}
 }
 private fun failure(c:Int,b:String):Exception { val m=when(c){401->"Invalid API key.";403->"Access denied. Check plan permissions.";404->"Voice ID not found.";422->"Text or voice settings rejected.";429->"Usage or rate limit reached.";else->"ElevenLabs error HTTP $c."};return Exception(m+" "+b.take(160)) }
}

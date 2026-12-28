package com.jarvis.assistant

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private val GEMINI_API_KEY = BuildConfig.GEMINI_API_KEY
    private lateinit var tts: TextToSpeech
    private lateinit var statusText: TextView
    private lateinit var circle: TextView
    private var recognizer: SpeechRecognizer? = null
    private var ttsReady = false
    private var autoListen = true
    private var isSpeaking = false
    private var isListening = false
    private val handler = Handler(Looper.getMainLooper())
    private val audioManager by lazy { getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bg = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(Color.parseColor("#00131A"), Color.BLACK, Color.parseColor("#002B36")))
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; background = bg; setPadding(50,80,50,50) }
        layout.addView(TextView(this).apply { text="J A R V I S"; textSize=42f; setTextColor(Color.CYAN); gravity=Gravity.CENTER })
        circle = TextView(this).apply { text="◉"; textSize=180f; setTextColor(Color.CYAN); gravity=Gravity.CENTER }
        layout.addView(circle)
        statusText = TextView(this).apply { text="Starting..."; textSize=20f; setTextColor(Color.WHITE); gravity=Gravity.CENTER }
        layout.addView(statusText); setContentView(layout); tts = TextToSpeech(this,this)
        requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CALL_PHONE, Manifest.permission.READ_CONTACTS),1)
    }
    override fun onInit(status:Int){ if(status==TextToSpeech.SUCCESS){ tts.language=Locale.US; ttsReady=true
        tts.setOnUtteranceProgressListener(object:UtteranceProgressListener(){
            override fun onStart(id:String?){isSpeaking=true}
            override fun onDone(id:String?){isSpeaking=false; if(autoListen) handler.postDelayed({startListening()},500)}
            override fun onError(id:String?){isSpeaking=false; if(autoListen) handler.postDelayed({startListening()},500)}
        }); speak("Hello Syed, Jarvis online. Sollu enna venum?") } }
    private fun speak(text:String){ handler.post{ muteBeep(false); statusText.text=text; circle.setTextColor(Color.GREEN); isSpeaking=true; isListening=false; try{recognizer?.cancel()}catch(e:Exception){}; if(ttsReady) tts.speak(text,TextToSpeech.QUEUE_FLUSH,null,"jarvis") else {isSpeaking=false; startListening()} } }
    private fun muteBeep(mute:Boolean){ val dir=if(mute) AudioManager.ADJUST_MUTE else AudioManager.ADJUST_UNMUTE; try{ audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC,dir,0); audioManager.adjustStreamVolume(AudioManager.STREAM_NOTIFICATION,dir,0); audioManager.adjustStreamVolume(AudioManager.STREAM_SYSTEM,dir,0); audioManager.adjustStreamVolume(AudioManager.STREAM_RING,dir,0)}catch(e:Exception){} }
    private fun cleanText(raw:String):String{ var t=raw.lowercase().trim(); listOf("hey jarvis","jarvis","jervis","jarves","jar is","charvis","service","java").forEach{t=t.replace(it,"")}; t=t.replace("what's up"," whatsapp").replace("whats up"," whatsapp").replace("touch on","torch on").replace("touch off","torch off"); return t.trim() }
    private fun createRecognizer(){ try{recognizer?.destroy()}catch(e:Exception){}; recognizer=SpeechRecognizer.createSpeechRecognizer(this)
        recognizer?.setRecognitionListener(object:RecognitionListener{
            override fun onReadyForSpeech(params:Bundle?){}
            override fun onBeginningOfSpeech(){runOnUiThread{statusText.text="Kekuren... pesite iru"; circle.setTextColor(Color.YELLOW)}}
            override fun onPartialResults(partial:Bundle?){val text=partial?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull(); if(!text.isNullOrEmpty()) runOnUiThread{statusText.text=text}}
            override fun onEndOfSpeech(){runOnUiThread{statusText.text="Yosikuren..."}}
            override fun onResults(results:Bundle?){isListening=false; val all=results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.map{it.lowercase().trim()}?:emptyList(); val keywords=listOf("call","torch","touch","whatsapp","what's up","youtube","chrome","time","mani","jarvis","jervis"); val best=all.maxByOrNull{text->keywords.count{text.contains(it)}}?.takeIf{text->keywords.any{text.contains(it)}}?:all.firstOrNull()?:""; if(best.isEmpty()) handler.postDelayed({startListening()},500) else handleCommand(best)}
            override fun onError(error:Int){isListening=false; if(error==SpeechRecognizer.ERROR_RECOGNIZER_BUSY||error==SpeechRecognizer.ERROR_CLIENT) handler.postDelayed({createRecognizer();startListening()},1000) else if(autoListen&&!isSpeaking) handler.postDelayed({startListening()},800)}
            override fun onRmsChanged(rmsdB:Float){}; override fun onBufferReceived(buffer:ByteArray?){}; override fun onEvent(eventType:Int,params:Bundle?){}
        }) }
    private fun startListening(){ handler.post{ if(!autoListen||isSpeaking||isListening) return@post; if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED) return@post; if(recognizer==null) createRecognizer(); isListening=true; statusText.text="Listening... pesu mapla"; circle.setTextColor(Color.CYAN); muteBeep(true)
        val intent=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply{ putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM); putExtra(RecognizerIntent.EXTRA_LANGUAGE,"en-IN"); putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE,"en-IN"); putExtra("android.speech.extra.EXTRA_ADDITIONAL_LANGUAGES",arrayOf("ta-IN","en-US")); putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,10); putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true); putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,false); putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,2500L); putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS,2500L); putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS,1000L) }
        try{recognizer?.startListening(intent)}catch(e:Exception){isListening=false; handler.postDelayed({createRecognizer();startListening()},1000)} } }
    private fun handleCommand(raw:String){ val command=cleanText(raw); when{ command.isEmpty()->speak("Hello Syed, sollu kekuren"); command.contains("call")->callContact(command); command.contains("torch")&&(command.contains("off")||command.contains("niruthu"))->setTorch(false); command.contains("torch")->setTorch(true); command.contains("whatsapp")->openApp("com.whatsapp","WhatsApp thirakuren"); command.contains("youtube")->openApp("com.google.android.youtube","YouTube thirakuren"); command.contains("chrome")->openApp("com.android.chrome","Chrome thirakuren"); command.contains("mani")||command.contains("time")->speak("Ippo mani "+java.text.SimpleDateFormat("hh:mm a",Locale.US).format(java.util.Date())); else->askAI(command) } }
    private fun askAI(userText:String){ runOnUiThread{statusText.text="AI yosikudhu..."}; if(GEMINI_API_KEY.isEmpty()){speak("Syed, Gemini API key podunga.");return}; Thread{ try{ val url=URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=$GEMINI_API_KEY"); val conn=url.openConnection() as HttpURLConnection; conn.requestMethod="POST"; conn.setRequestProperty("Content-Type","application/json"); conn.doOutput=true; conn.connectTimeout=15000; conn.readTimeout=15000; val body=JSONObject().apply{ put("system_instruction",JSONObject().apply{put("parts",JSONArray().put(JSONObject().apply{put("text","You are Jarvis for Syed. Reply in Tanglish, short, max 2 sentences. No emoji, no markdown.")}))}); put("contents",JSONArray().put(JSONObject().apply{put("parts",JSONArray().put(JSONObject().apply{put("text",userText)}))})) }; conn.outputStream.write(body.toString().toByteArray()); val response=if(conn.responseCode==200) conn.inputStream.bufferedReader().readText() else conn.errorStream?.bufferedReader()?.readText()?:""; val reply=JSONObject(response).optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")?.optJSONObject(0)?.optString("text"); if(reply.isNullOrEmpty()) speak("Sorry Syed, AI reply varala. Marupadiyum sollu") else speak(reply.trim()) }catch(e:Exception){speak("Sorry Syed, AI connect aagala. Net check pannunga.")} }.start() }
    private fun callContact(command:String){ val name=command.replace("ku call pannu","").replace("call pannu","").replace("call","").trim(); if(name.isEmpty()){speak("Yaarku call pannanum Syed?");return}; var number:String?=null; contentResolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,ContactsContract.CommonDataKinds.Phone.NUMBER),null,null,null)?.use{while(it.moveToNext()){if((it.getString(0)?.lowercase()?:"").contains(name)){number=it.getString(1);break}}}; if(number!=null){autoListen=false;speak("$name ku call panren");handler.postDelayed({startActivity(Intent(Intent.ACTION_CALL,Uri.parse("tel:$number")))},1500)} else speak("$name nu contact illa Syed") }
    private fun setTorch(on:Boolean){ try{val manager=getSystemService(CAMERA_SERVICE) as CameraManager; manager.setTorchMode(manager.cameraIdList[0],on); speak(if(on)"Torch on panniten" else "Torch off panniten")}catch(e:Exception){speak("Torch work aagala")} }
    private fun openApp(packageName:String,message:String){ val intent=packageManager.getLaunchIntentForPackage(packageName); if(intent!=null){autoListen=false;speak(message);handler.postDelayed({startActivity(intent)},1500)} else speak("Andha app illa Syed") }
    override fun onDestroy(){ autoListen=false; muteBeep(false); try{recognizer?.destroy()}catch(e:Exception){}; if(::tts.isInitialized) tts.shutdown(); super.onDestroy() }
}
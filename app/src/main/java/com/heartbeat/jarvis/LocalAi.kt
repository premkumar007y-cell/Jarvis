package com.heartbeat.jarvis
import android.content.Context
import com.google.ai.edge.litertlm.*
import java.io.File
import java.net.URL
import java.net.HttpURLConnection

object LocalAi {
 @Volatile private var app: Context? = null
 @Volatile @JvmStatic var status: String = "Model not downloaded"
 private var engine: Engine? = null
 private var conversation: Conversation? = null
 private var turns=0
 private const val URL_MODEL="https://huggingface.co/litert-community/Qwen3-0.6B/resolve/e6bb3e4a1eb3f663153f0c1c12b735d64be657a7/Qwen3-0.6B_dynamic_wi4b32_afp32.litertlm"
 @JvmStatic fun init(ctx:Context){app=ctx.applicationContext}
 private fun file()=File(requireNotNull(app).filesDir,"qwen3-0.6b.litertlm")
 @JvmStatic fun available():Boolean=app!=null&&file().isFile&&file().length()>200000000L
 @JvmStatic @Synchronized fun prepare(){
   if(available()){status="Local AI model ready";return}
   val dest=file();val tmp=File(dest.parentFile,"qwen.download")
   val conn=URL(URL_MODEL).openConnection() as HttpURLConnection
   try{
     status="Connecting to model download"
     conn.connectTimeout=20000;conn.readTimeout=60000;conn.instanceFollowRedirects=true
     if(conn.responseCode!=200)error("Download HTTP "+conn.responseCode)
     val size=conn.contentLengthLong
     if(dest.parentFile!!.usableSpace<500000000L)error("Free at least 500 MB storage")
     var total=0L;val buf=ByteArray(65536)
     conn.inputStream.use{input->tmp.outputStream().use{output->
       while(true){val n=input.read(buf);if(n<0)break;total+=n;if(total>800000000L)error("Unexpected model size");output.write(buf,0,n);status="Downloading model: "+(total/1000000)+" MB"}
     }}
     if(total<200000000L||(size>0&&total!=size))error("Incomplete model download")
     if(!tmp.renameTo(dest))error("Cannot save model")
     status="Local AI model ready"
   }catch(e:Exception){tmp.delete();status="Model download failed: "+e.message;throw e}finally{conn.disconnect()}
 }
 @JvmStatic @Synchronized fun ask(question:String):String{
   if(!available())return "Download the free local AI model from the Jarvis screen first."
   try{
     status="Loading local AI"
     if(engine==null){val candidate=Engine(EngineConfig(modelPath=file().absolutePath,backend=Backend.CPU(),maxNumTokens=2048,cacheDir=requireNotNull(app).cacheDir.absolutePath));try{candidate.initialize();engine=candidate}catch(e:Exception){candidate.close();throw e}}
     if(conversation==null||turns>=4){conversation?.close();conversation=engine!!.createConversation(ConversationConfig(systemInstruction=Contents.of("You are Jarvis, a helpful, safe and age-appropriate assistant. Give short useful answers in the user's language. Be honest about uncertainty. Do not claim to control the phone or have live internet access.")));turns=0}
     status="Generating on device"
     val reply=conversation!!.sendMessage(question.take(1500),extraContext=mapOf("enable_thinking" to false)).toString().trim()
     turns++;status="Local AI ready"
     return if(reply.isEmpty()) "The local model returned no answer. Try a shorter question." else reply
   }catch(e:Exception){status="Local AI error: "+e.message;try{conversation?.close()}catch(_:Exception){};conversation=null;turns=0;throw e}
 }
}

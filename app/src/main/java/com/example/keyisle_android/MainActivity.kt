package com.example.keyisle_android

import android.os.*
import android.view.WindowManager
import android.content.*
import android.hardware.biometrics.*
import android.security.keystore.*
import androidx.activity.*
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.*
import java.security.KeyStore
import javax.crypto.*
import javax.crypto.spec.GCMParameterSpec
import org.json.JSONObject

class MainActivity:ComponentActivity() {
    val store by lazy { Vault(noBackupFilesDir) }
    val prefs by lazy { getSharedPreferences("options",MODE_PRIVATE) }
    var db by mutableStateOf<JSONObject?>(null)
    var busy by mutableStateOf(false)
    var pending by mutableStateOf<android.net.Uri?>(null)
    var exporting by mutableStateOf(false)
    private var key=byteArrayOf()
    private var generation=0
    // Serialize usage snapshots with edits, password changes and subsequent unlocks.
    private val vaultIO=Dispatchers.IO.limitedParallelism(1)
    private val deferredUses=mutableListOf<String>()
    fun used(item:JSONObject){
        val id=item.str("id")
        if(busy){deferredUses.add(id);return}
        val data=db ?: return
        val row=data.rows("accounts").firstOrNull{it.str("id")==id} ?: return
        row.put("uses",row.optLong("uses")+1).put("lastUsed",System.currentTimeMillis()).put("newEntry",false)
        val snapshot=data.copyJson()
        val k=key.clone()
        lifecycleScope.launch {
            try { withContext(vaultIO){store.save(k,snapshot)} }
            catch(e:java.util.concurrent.CancellationException){throw e}
            catch(e:Exception){message("使用次数保存失败")}
            finally {k.fill(0)}
        }
    }
    fun copyAccountField(item:JSONObject,field:String){
        copySecret(item.str(field))
        used(item)
    }
    private val timer=Handler(Looper.getMainLooper())
    private val expire=Runnable { lock() }
    private var prompt:CancellationSignal?=null
    val createFile=registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { pending=it; exporting=true }
    val openFile=registerForActivityResult(ActivityResultContracts.OpenDocument()) { pending=it; exporting=false }
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        idleSeconds=prefs.getInt("idleSeconds",60)
        backgroundSeconds=prefs.getInt("backgroundSeconds",0)
        enableEdgeToEdge()
        setContent { App(this) }
    }
    fun message(s:String)=android.widget.Toast.makeText(this,s,android.widget.Toast.LENGTH_SHORT).show()
    private var stoppedAt:Long?=null
    var idleSeconds by mutableIntStateOf(60)
        private set
    var backgroundSeconds by mutableIntStateOf(0)
        private set

    fun setTimeout(background:Boolean,seconds:Int){
        require(seconds == -1 || seconds in (if(background) 0 else 1)..86400)
        if(background) backgroundSeconds=seconds else idleSeconds=seconds
        prefs.edit().putInt("idleSeconds",idleSeconds).putInt("backgroundSeconds",backgroundSeconds).apply()
        resetIdleTimer()
    }

    private fun resetIdleTimer(){
        if(stoppedAt!=null)return
        timer.removeCallbacks(expire)
        if(db!=null && idleSeconds>0)timer.postDelayed(expire,idleSeconds*1000L)
    }
    override fun onUserInteraction() {
        super.onUserInteraction()
        resetIdleTimer()
    }
    var maskEpoch by mutableIntStateOf(0)
        private set
    override fun onPause(){
        maskEpoch++
        super.onPause()
    }
    override fun onStop(){
        stoppedAt=SystemClock.elapsedRealtime()
        timer.removeCallbacks(expire)
        when {
            db==null || backgroundSeconds==0 -> lock()
            backgroundSeconds>0 -> timer.postDelayed(expire,backgroundSeconds*1000L)
        }
        super.onStop()
    }
    override fun onStart(){
        val start=stoppedAt
        stoppedAt=null
        // Handler delays pause in deep sleep. Check elapsed time before rendering again.
        if(start!=null && db!=null && backgroundSeconds>=0 &&
            SystemClock.elapsedRealtime()-start>=backgroundSeconds*1000L) lock()
        super.onStart()
        resetIdleTimer()
    }
    override fun onDestroy(){
        lock()
        super.onDestroy()
    }
    fun lock(){
        prompt?.cancel()
        generation++
        deferredUses.clear()
        timer.removeCallbacks(expire)
        db=null
        key.fill(0)
    }
    fun <T> work(error:String, job:()->T, done:(T)->Unit){
        if(busy)return
        val start=generation
        busy=true
        lifecycleScope.launch {
            try {
                val result=withContext(vaultIO){job()}
                if(start==generation)done(result)
            }catch(e:Exception){message(error)}
            finally {
                busy=false
                val waiting=deferredUses.toList()
                deferredUses.clear()
                waiting.forEach{id->db?.rows("accounts")?.find{it.str("id")==id}?.let(::used)}
            }
        }
    }
    fun unlock(p:String,create:Boolean){
        val wait=prefs.getLong("until",0)-System.currentTimeMillis()
        if(wait>0){message("请在 ${wait/1000+1} 秒后重试");return}
        work("密码错误或保险库无法读取",{
            if(create){
                require(!store.exists())
                val k=randomBytes(32)
                val data=fresh()
                store.save(k,data,p)
                k to data
            } else try {store.unlock(p)} catch(e:Exception){
                val count=(prefs.getInt("fail",0)+1).coerceAtMost(9)
                prefs.edit().putInt("fail",count).putLong("until",System.currentTimeMillis()+1000L*(1 shl count)).apply()
                throw e
            }
        }){ (k,data)-> enter(k,data) }
    }
    private fun enter(k:ByteArray,data:JSONObject){
        prefs.edit().remove("fail").remove("until").apply()
        key=k
        db=data
        onUserInteraction()
        if(data.rows("accounts").any { expired(it) }){
            val next=data.copyJson()
            next.put("accounts",org.json.JSONArray(next.rows("accounts").filterNot(::expired)))
            save(next){}
        }
    }
    fun save(next:JSONObject,old:String?=null,password:String?=null,done:()->Unit){
        val k=key.clone()
        work("保存失败，请检查原密码和存储空间",{
            try {
                if(old!=null)require(store.unlock(old).first.contentEquals(k))
                store.save(k,next,password)
            } finally {k.fill(0)}
        }){db=next;done()}
    }
    fun copySecret(s:String){
        val cm=getSystemService(ClipboardManager::class.java)
        val token=java.util.UUID.randomUUID().toString()
        val clip=ClipData.newPlainText("密屿",s)
        clip.description.extras=PersistableBundle().apply{
            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE,true)
            putString("owner",token)
        }
        cm.setPrimaryClip(clip)
        message("已复制")
        timer.postDelayed({
            if(cm.primaryClipDescription?.extras?.getString("owner")==token)cm.clearPrimaryClip()
        },30000)
    }
    private val alias="isle.biometric"
    private fun keys()=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
    val bioFile get()=java.io.File(noBackupFilesDir,"bio")
    fun disableBio(){bioFile.delete();runCatching{keys().deleteEntry(alias)}}
    fun biometric(enroll:Boolean,onChange:()->Unit){
        try {
            val cipher=Cipher.getInstance("AES/GCM/NoPadding")
            if(enroll){
                disableBio()
                val gen=KeyGenerator.getInstance("AES","AndroidKeyStore")
                gen.init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes("GCM").setEncryptionPaddings("NoPadding").setUserAuthenticationRequired(true)
                    .setUserAuthenticationParameters(0,KeyProperties.AUTH_BIOMETRIC_STRONG).build())
                cipher.init(Cipher.ENCRYPT_MODE,gen.generateKey())
            } else cipher.init(Cipher.DECRYPT_MODE,keys().getKey(alias,null),GCMParameterSpec(128,bioFile.readBytes(),0,12))
            val start=generation
            val signal=CancellationSignal()
            prompt=signal
            BiometricPrompt.Builder(this).setTitle("密屿 · 验证身份")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .setNegativeButton("取消",mainExecutor){_,_->}.build()
                .authenticate(BiometricPrompt.CryptoObject(cipher),signal,mainExecutor,object:BiometricPrompt.AuthenticationCallback(){
                    override fun onAuthenticationError(code:Int,msg:CharSequence){message(msg.toString())}
                    override fun onAuthenticationSucceeded(result:BiometricPrompt.AuthenticationResult){
                        if(start!=generation)return
                        runCatching {
                            if(enroll){bioFile.writeBytes(cipher.iv+cipher.doFinal(key));onChange()}
                            else {
                                val k=cipher.doFinal(bioFile.readBytes().copyOfRange(12,60))
                                work("请使用主密码",{store.read(k)}){enter(k,it)}
                            }
                        }.onFailure{message("验证失败，请使用主密码")}
                    }
                })
        } catch(e:Exception){message("生物识别不可用，请使用主密码")}
    }
}
fun expired(a:JSONObject)=a.optLong("deleted")>0 && System.currentTimeMillis()-a.optLong("deleted")>=2592000000L





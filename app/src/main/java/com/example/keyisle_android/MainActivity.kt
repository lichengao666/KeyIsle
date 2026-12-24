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
    val global by lazy { getSharedPreferences("options",MODE_PRIVATE) }
    var english by mutableStateOf(false)
    var profile by mutableStateOf("")
        private set
    var people by mutableStateOf(listOf<String>())
    var creating by mutableStateOf(false)
    private var pickerOwner=""
    private fun directory(id:String)=if(id=="legacy")noBackupFilesDir else java.io.File(noBackupFilesDir,id)
    fun vault(id:String)=Vault(directory(id))
    val store get()=vault(profile.also{check(it.isNotEmpty())})
    fun options(id:String)=if(id=="legacy"||id.isEmpty())global else getSharedPreferences("user_"+id,MODE_PRIVATE)
    val prefs get()=options(profile)
    fun nickname(id:String)=options(id).getString("nickname",null)?:if(english)"Default user" else "默认用户"
    fun refresh(){
        people=(listOf("legacy")+noBackupFilesDir.listFiles().orEmpty().filter{it.isDirectory && it.name.matches(Regex("[a-f0-9-]{36}"))}.map{it.name}).filter{vault(it).exists()}.sortedBy{options(it).getLong("created",0)}
    }
    fun select(id:String){
        if(busy)return
        lock()
        profile=id
        idleSeconds=prefs.getInt("idleSeconds",60)
        backgroundSeconds=prefs.getInt("backgroundSeconds",0)
    }
    fun language(en:Boolean){english=en;global.edit().putBoolean("english",en).apply()}
    private fun rename(id:String,name:String,color:Int):Boolean{
        if(name.isBlank() || name.trim().length>32 || people.any{it!=id && nickname(it).equals(name.trim(),true)}){
            message("用户名为空、过长或已存在");return false
        }
        options(id).edit().putString("nickname",name.trim()).putInt("avatar",color).apply()
        refresh()
        return true
    }
    fun create(name:String,color:Int,password:String){
        refresh()
        if(busy || people.size>=5)return
        if(password.isNotEmpty() && (password.isBlank() || password.length<8)){message("请检查密码长度和两次输入");return}
        val id=uid()
        if(!rename(id,name,color))return
        options(id).edit().putLong("created",System.currentTimeMillis()).apply()
        select(id)
        creating=true
        directory(id).mkdirs()
        unlock(password,true)
    }
    fun manage(id:String,password:String,delete:Boolean,name:String,color:Int,done:()->Unit){
        if(busy)return
        val target=vault(id)
        val settings=options(id)
        if(settings.getLong("until",0)>System.currentTimeMillis()){message("请稍后重试");return}
        work("密码错误或保险库无法读取",{
            try{target.unlock(password).first.fill(0)}catch(e:Exception){failed(settings);throw e}
        }){
            settings.edit().remove("until").remove("fail").apply()
            if(delete){
                target.delete()
                java.io.File(target.dir,"bio").delete()
                runCatching{keys().deleteEntry(bioAlias(id))}
                val mode=global.getInt("mode",0)
                val edit=settings.edit().clear()
                if(id=="legacy")edit.putBoolean("english",english).putInt("mode",mode)
                edit.apply()
                refresh()
            }else if(!rename(id,name,color))return@work
            done()
        }
    }
    private fun failed(settings:SharedPreferences){
        val count=(settings.getInt("fail",0)+1).coerceAtMost(9)
        settings.edit().putInt("fail",count).putLong("until",System.currentTimeMillis()+1000L*(1 shl count)).apply()
    }
    fun pick(export:Boolean){
        pickerOwner=profile
        if(export)createFile.launch("KeyIsle-${System.currentTimeMillis()}.kis") else openFile.launch(arrayOf("*/*"))
    }

    var db by mutableStateOf<JSONObject?>(null)
    var busy by mutableStateOf(false)
    var pending by mutableStateOf<android.net.Uri?>(null)
    var exporting by mutableStateOf(false)
    private var key=byteArrayOf()
    private var generation=0
    // Serialize usage snapshots with edits, password changes and subsequent unlocks.
    private val vaultIO=Dispatchers.IO.limitedParallelism(1)
    private val deferredUses=mutableListOf<String>()
    var refreshingVault by mutableStateOf(false)
        private set

    fun reloadVault(){
        if(busy || db==null)return
        val target=store
        val sessionKey=key.clone()
        refreshingVault=true
        work(if(english)"Could not refresh the vault" else "刷新失败，已保留当前列表",{
            try{target.read(sessionKey)}finally{sessionKey.fill(0)}
        }){db=it}
    }

    var usageRevision by mutableLongStateOf(0L)
        private set

    fun used(item:JSONObject){
        val id=item.str("id")
        if(busy){deferredUses.add(id);return}
        val data=db ?: return
        val row=data.rows("accounts").firstOrNull{it.str("id")==id} ?: return
        row.put("uses",row.optLong("uses")+1).put("lastUsed",System.currentTimeMillis()).put("newEntry",false)
        usageRevision++
        val store=this.store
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
    private val expire=Runnable { expireSession() }
    private fun expireSession(){
        val owner=pickerOwner
        val keepPicker=owner.isNotEmpty() && owner==profile
        lock()
        if(keepPicker){profile=owner;pickerOwner=owner}
    }
    private var prompt:CancellationSignal?=null
    private fun picked(uri:android.net.Uri?,export:Boolean){
        val owner=pickerOwner
        pickerOwner=""
        if(owner.isEmpty() || owner!=profile)return
        exporting=export
        pending=uri
        if(db==null && runCatching{store.direct()}.getOrDefault(false))unlock("",false)
    }
    val createFile=registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { picked(it,true) }
    val openFile=registerForActivityResult(ActivityResultContracts.OpenDocument()) { picked(it,false) }
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        english=global.getBoolean("english",false)
        refresh()
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        idleSeconds=prefs.getInt("idleSeconds",60)
        backgroundSeconds=prefs.getInt("backgroundSeconds",0)
        enableEdgeToEdge()
        setContent { App(this) }
    }
    fun message(s:String)=android.widget.Toast.makeText(this,translate(s,english),android.widget.Toast.LENGTH_SHORT).show()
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
            db==null || backgroundSeconds==0 -> { expireSession() }
            backgroundSeconds>0 -> timer.postDelayed(expire,backgroundSeconds*1000L)
        }
        super.onStop()
    }
    override fun onStart(){
        val start=stoppedAt
        stoppedAt=null
        // Handler delays pause in deep sleep. Check elapsed time before rendering again.
        if(start!=null && db!=null && backgroundSeconds>=0 &&
            SystemClock.elapsedRealtime()-start>=backgroundSeconds*1000L) expireSession()
        super.onStart()
        resetIdleTimer()
    }
    override fun onDestroy(){
        lock()
        super.onDestroy()
    }
    fun lock(){
        prompt?.cancel()
        profile=""
        creating=false
        pending=null
        pickerOwner=""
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
                if(start==generation)done(result) else refresh()
            }catch(e:Exception){if(creating){lock();refresh()};message(error)}
            finally {
                refreshingVault=false
                busy=false
                val waiting=deferredUses.toList()
                deferredUses.clear()
                waiting.forEach{id->db?.rows("accounts")?.find{it.str("id")==id}?.let(::used)}
            }
        }
    }
    fun unlock(p:String,create:Boolean){
        if(busy || profile.isEmpty() || create!=creating)return
        val store=this.store
        val prefs=this.prefs
        val wait=prefs.getLong("until",0)-System.currentTimeMillis()
        if(wait>0){message(if(english)"Retry in ${wait/1000+1} s" else "请在 ${wait/1000+1} 秒后重试");return}
        work("密码错误或保险库无法读取",{
            if(create){
                require(!store.exists())
                val k=randomBytes(32)
                val data=fresh()
                store.save(k,data,p)
                k to data
            } else try {store.unlock(p)} catch(e:Exception){
                failed(prefs)
                throw e
            }
        }){ (k,data)-> enter(k,data) }
    }
    private fun enter(k:ByteArray,data:JSONObject){
        prefs.edit().remove("fail").remove("until").apply()
        creating=false
        refresh()
        key=k
        db=data
        onUserInteraction()
        if(data.rows("accounts").any { expired(it) }){
            val next=data.copyJson()
            next.put("accounts",org.json.JSONArray(next.rows("accounts").filterNot(::expired)))
            val session=generation
            timer.post { if(generation==session && db===data)save(next){} }
        }
    }
    fun save(next:JSONObject,old:String?=null,password:String?=null,done:()->Unit){
        if(busy || db==null)return
        require((old==null)==(password==null))
        val store=this.store
        val settings=prefs
        if(old!=null && settings.getLong("until",0)>System.currentTimeMillis()){message("请稍后重试");return}
        val k=key.clone()
        work("保存失败，请检查原密码和存储空间",{
            try {
                if(old!=null){
                    val verified=try{store.unlock(old).first}catch(e:Exception){failed(settings);throw e}
                    try{require(verified.contentEquals(k))}finally{verified.fill(0)}
                    settings.edit().remove("until").remove("fail").apply()
                }
                // Changing protection also invalidates previous biometric credentials,
                // even when the activity locks while this write is running.
                if(password==null)store.save(k,next)
                else {
                    val replacement=randomBytes(32)
                    try{store.save(replacement,next,password)}finally{replacement.fill(0)}
                    java.io.File(store.dir,"bio").delete()
                }
            } finally {k.fill(0)}
        }){db=next;done()}
    }
    fun copySecret(s:String){
        val cm=getSystemService(ClipboardManager::class.java)
        val token=java.util.UUID.randomUUID().toString()
        val clip=ClipData.newPlainText("KeyIsle",s)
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
    private fun bioAlias(id:String)=if(id=="legacy")"isle.biometric" else "isle.biometric."+id
    private val alias get()=bioAlias(profile)
    private fun keys()=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
    val bioFile get()=java.io.File(store.dir,"bio")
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
            BiometricPrompt.Builder(this).setTitle(translate("密屿 · 验证身份",english))
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .setNegativeButton(translate("取消",english),mainExecutor){_,_->}.build()
                .authenticate(BiometricPrompt.CryptoObject(cipher),signal,mainExecutor,object:BiometricPrompt.AuthenticationCallback(){
                    override fun onAuthenticationError(code:Int,msg:CharSequence){message(msg.toString())}
                    override fun onAuthenticationSucceeded(result:BiometricPrompt.AuthenticationResult){
                        if(start!=generation)return
                        runCatching {
                            if(enroll){bioFile.writeBytes(cipher.iv+cipher.doFinal(key));onChange()}
                            else {
                                val k=cipher.doFinal(bioFile.readBytes().copyOfRange(12,60))
                                val store=this@MainActivity.store
                                work("请使用主密码",{store.read(k)}){enter(k,it)}
                            }
                        }.onFailure{message("验证失败，请使用主密码")}
                    }
                })
        } catch(e:Exception){message("生物识别不可用，请使用主密码")}
    }
}
fun expired(a:JSONObject)=a.optLong("deleted")>0 && System.currentTimeMillis()-a.optLong("deleted")>=2592000000L

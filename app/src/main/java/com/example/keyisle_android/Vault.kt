package com.example.keyisle_android

import java.security.SecureRandom
import javax.crypto.*
import javax.crypto.spec.*
import java.io.File
import android.util.AtomicFile
import org.json.*

private val rng = SecureRandom()
fun randomBytes(n:Int) = ByteArray(n).also(rng::nextBytes)
fun generate(n:Int, enabled:List<Boolean>, exclude:Boolean):String {
    val groups = listOf("ABCDEFGHIJKLMNOPQRSTUVWXYZ","abcdefghijklmnopqrstuvwxyz","0123456789","!@#$%^&*()-_=+?").filterIndexed { i,_ -> enabled[i] }
        .map { it.filterNot { c -> exclude && c in "0O1Il|" } }
    require(groups.isNotEmpty() && n >= groups.size)
    val pool = groups.joinToString("")
    return (groups.map { it[rng.nextInt(it.length)] } +
        List(n-groups.size){pool[rng.nextInt(pool.length)]}).toMutableList().also {
        java.util.Collections.shuffle(it,rng)
    }.joinToString("")
}

object Crypto {
    fun derive(password:String,salt:ByteArray):ByteArray {
        val spec=PBEKeySpec(password.toCharArray(),salt,600000,256)
        return try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded }
        finally { spec.clearPassword() }
    }
    fun seal(key:ByteArray,data:ByteArray):ByteArray {
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE,SecretKeySpec(key,"AES"))
        return cipher.iv + cipher.doFinal(data)
    }
    fun open(key:ByteArray,data:ByteArray):ByteArray {
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE,SecretKeySpec(key,"AES"),GCMParameterSpec(128,data,0,12))
        return cipher.doFinal(data,12,data.size-12)
    }
    fun wrap(password:String,key:ByteArray):ByteArray {
        val salt=randomBytes(16)
        val k=derive(password,salt)
        return try { salt+seal(k,key) } finally { k.fill(0) }
    }
    fun unwrap(password:String,data:ByteArray):ByteArray {
        val k=derive(password,data.copyOf(16))
        return try { open(k,data.copyOfRange(16,data.size)) } finally { k.fill(0) }
    }
}
fun JSONObject.rows(name:String):List<JSONObject> {
    val a=optJSONArray(name) ?: return emptyList()
    return List(a.length()){a.getJSONObject(it)}
}
fun JSONObject.str(name:String)=optString(name,"")
fun JSONObject.copyJson()=JSONObject(toString())
fun JSONObject.updateRow(table:String,row:JSONObject,remove:Boolean=false) {
    if(table=="accounts" && !remove)rows(table).find{it.str("id")==row.str("id")}?.let{row.recordChanges(it,rows("tags"))}
    val all=rows(table).filterNot { it.str("id")==row.str("id") }
    put(table,JSONArray(if(remove) all else all+row))
}
fun fresh()=JSONObject().put("version",1).put("accounts",JSONArray()).put("templates",JSONArray()).put("tags",JSONArray())
fun parseVault(bytes:ByteArray):JSONObject {
    val db=JSONObject(bytes.decodeToString())
    require(db.getInt("version")==1)
    for(t in listOf("accounts","templates","tags")){
        db.getJSONArray(t)
        db.rows(t).forEach { it.getString("id"); it.getString("name") }
    }
    return db
}
class Vault(val dir:File) {
    private val file=AtomicFile(File(dir,"isle.bin"))
    private val deviceAlias="isle.direct."+dir.name
    private val directMagic="KID1".toByteArray()
    fun direct()=exists() && file.openRead().use{it.readNBytes(4).contentEquals(directMagic)}
    private fun keys()=java.security.KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
    fun removeDeviceKey(){keys().deleteEntry(deviceAlias)}
    private fun deviceHeader(key:ByteArray):ByteArray {
        val gen=KeyGenerator.getInstance("AES","AndroidKeyStore")
        gen.init(android.security.keystore.KeyGenParameterSpec.Builder(deviceAlias,
            android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or android.security.keystore.KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes("GCM").setEncryptionPaddings("NoPadding").setKeySize(256).build())
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE,gen.generateKey())
        return (directMagic+randomBytes(16)+cipher.iv+cipher.doFinal(key)).also{require(it.size==80)}
    }
    fun delete(){file.delete();check(!exists());runCatching{removeDeviceKey()}}
    fun exists()=file.baseFile.exists()
    private val magic="KIS1".toByteArray()
    fun unlock(p:String):Pair<ByteArray,JSONObject> {
        val raw=file.readFully()
        if(raw.copyOf(4).contentEquals(directMagic)){
            require(p.isEmpty())
            val cipher=Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE,keys().getKey(deviceAlias,null),GCMParameterSpec(128,raw,20,12))
            val key=cipher.doFinal(raw,32,48)
            return key to read(key,raw)
        }
        require(raw.copyOf(4).contentEquals(magic))
        val key=Crypto.unwrap(p,raw.copyOfRange(4,80))
        return key to read(key,raw)
    }
    fun read(key:ByteArray,raw:ByteArray=file.readFully())=parseVault(Crypto.open(key,raw.copyOfRange(80,raw.size)))
    @Synchronized fun save(key:ByteArray,db:JSONObject,newPassword:String?=null) {
        val header=when(newPassword){
            null->file.readFully().copyOf(80)
            ""->{require(!direct());deviceHeader(key)}
            else->magic+Crypto.wrap(newPassword,key)
        }
        val bytes=header+Crypto.seal(key,db.toString().toByteArray())
        val out=file.startWrite()
        try { out.write(bytes);file.finishWrite(out) }
        catch(e:Exception){ file.failWrite(out);throw e }
        check(file.readFully().contentEquals(bytes))
        if(!newPassword.isNullOrEmpty())runCatching{removeDeviceKey()}
    }
}

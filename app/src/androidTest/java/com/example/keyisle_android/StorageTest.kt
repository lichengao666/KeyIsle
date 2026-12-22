package com.example.keyisle_android

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import org.junit.Assert.*
import org.json.*

class StorageTest {
    @Test fun changePasswordAndRestore(){
        val temp=java.io.File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir,uid())
        val vault=Vault(temp)
        val key=randomBytes(32)
        val db=fresh()
        val tag=JSONObject().put("id",uid()).put("name","家庭")
        db.updateRow("tags",tag)
        val account=JSONObject().put("id",uid()).put("name","Demo").put("pass","SENSITIVE-EXAMPLE")
            .put("ids",JSONArray(listOf(tag.str("id"))))
        db.updateRow("accounts",account)
        db.updateRow("templates",structure(account).put("id",uid()))
        vault.save(key,db,"first-testing")
        assertFalse(java.io.File(temp,"isle.bin").readBytes().decodeToString().contains("SENSITIVE-EXAMPLE"))
        vault.save(key,db,"second-testing")
        assertTrue(runCatching{vault.unlock("first-testing")}.isFailure)
        val current=vault.unlock("second-testing").second
        val exported=Crypto.wrap("backup-testing",current.toString().toByteArray())
        val restored=parseVault(Crypto.unwrap("backup-testing",exported))
        assertEquals(db.toString(),restored.toString())
        exported[22]=(exported[22].toInt() xor 1).toByte()
        assertTrue(runCatching{parseVault(Crypto.unwrap("backup-testing",exported))}.isFailure)
        assertEquals(db.toString(),vault.read(key).toString())
    }
}

package com.example.keyisle_android
import org.junit.Assert.*
import org.junit.Test

class VaultTest {
    @Test fun generator(){
        repeat(500){
            val p=generate(16,List(4){true},true)
            assertEquals(16,p.length)
            assertTrue(p.any{it.isUpperCase()} && p.any{it.isLowerCase()} && p.any{it.isDigit()} && p.any{!it.isLetterOrDigit()})
            assertFalse(p.any{it in "0O1Il|"})
        }
        assertTrue(runCatching{generate(3,List(4){true},false)}.isFailure)
        assertTrue(runCatching{generate(16,List(4){false},false)}.isFailure)
    }
    @Test fun encryptedRoundTrip(){
        val value=randomBytes(32)
        val bytes=Crypto.wrap("temporary test",value)
        assertArrayEquals(value,Crypto.unwrap("temporary test",bytes))
        assertTrue(runCatching{Crypto.unwrap("wrong",bytes)}.isFailure)
        bytes[30]=(bytes[30].toInt() xor 1).toByte()
        assertTrue(runCatching{Crypto.unwrap("temporary test",bytes)}.isFailure)
    }
}

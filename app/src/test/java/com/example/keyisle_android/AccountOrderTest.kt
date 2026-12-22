package com.example.keyisle_android

import org.junit.Assert.*
import org.junit.Test
class AccountOrderTest {
    @Test fun priorities(){
        val old=AccountRank(false,false,0,0,1)
        val top=old.copy(pinned=true)
        val recent=old.copy(fresh=true,created=30)
        val batch=recent.copy(created=20)
        val frequent=old.copy(uses=42,lastUsed=1)
        val newer=old.copy(uses=2,lastUsed=9)
        val older=newer.copy(lastUsed=2)
        assertEquals(listOf(top,recent,batch,frequent,newer,older,old),
            listOf(old,older,newer,frequent,batch,top,recent).sortedWith(accountOrder))
    }
}

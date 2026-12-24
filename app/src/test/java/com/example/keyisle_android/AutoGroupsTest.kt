package com.example.keyisle_android

import org.junit.Assert.*
import org.junit.Test

class AutoGroupsTest {
    @Test fun aliasesAndMultipleLabels(){
        val groups=autoGroups(listOf("a" to "QQ邮箱","b" to "工作qq","c" to "微信支付",
            "d" to "招商银行","e" to "工行信用卡","f" to "谷歌","g" to "Google 工作",
            "h" to "ＷｅＣｈａｔ","i" to "gmail")).associate{it.title to it.ids}
        assertEquals(setOf("a","b"),groups["QQ"])
        assertEquals(setOf("a","i"),groups["邮箱"])
        assertEquals(setOf("c","h"),groups["微信"])
        assertEquals(setOf("d","e"),groups["银行"])
        assertEquals(setOf("f","g","i"),groups["Google"])
    }
    @Test fun skipNumbersAndSortBySize(){
        val groups=autoGroups(listOf("a" to "000","b" to "７８９","c" to "微信","d" to "QQ","e" to "工作QQ"))
        assertEquals(listOf("QQ","微信"),groups.map{it.title})
        assertEquals(listOf(2,1),groups.map{it.ids.size})
    }
    @Test fun fallback(){
        val group=autoGroups(listOf("a" to "校园网-1","b" to "校园网（备用）")).single()
        assertEquals("校园网",group.title)
        assertEquals(2,group.ids.size)
        assertTrue(autoGroups(emptyList()).isEmpty())
        assertEquals("铁路12306",autoGroups(listOf("a" to "铁路12306")).single().title)
    }
}


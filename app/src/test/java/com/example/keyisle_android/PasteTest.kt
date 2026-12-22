package com.example.keyisle_android

import org.junit.Assert.*
import org.junit.Test
class PasteTest {
    @Test fun labelled(){
        val x=PasteParser.parse("平台：Demo\n用户名：tester\nPassword: x:=!#\n备用邮箱：e@example.org\n绑定手机号：123\n安全码：0001\n恢复码：\na\nb")
        assertEquals(listOf("Demo","tester","x:=!#","e@example.org","123","0001","a\nb"),x.values.values.toList())
    }
    @Test fun positional(){
        for(d in listOf("----","|","\t","\r\n")){
            assertEquals(" password ",PasteParser.parse(listOf("Demo","user"," password ").joinToString(d)).values["密码"])
            assertEquals("user",PasteParser.parse("user"+d+"xyz").values["账号"])
        }
    }
    @Test fun sentence(){
        assertEquals(mapOf("名称" to "谷歌","账号" to "a@b.com","密码" to "P!"),PasteParser.parse("我的谷歌账号是a@b.com，密码是P!").values)
    }
    @Test fun uncertain(){
        assertTrue("备注" in PasteParser.parse("账号:a\n密码:b\n未知字段:123").uncertain)
        for(s in listOf("","one","账号:a\n账号:b","a----b\nc----d","a\nb\nc\nd"))
            assertTrue(runCatching{PasteParser.parse(s)}.isFailure)
    }
}

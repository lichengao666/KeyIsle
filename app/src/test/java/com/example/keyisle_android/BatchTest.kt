package com.example.keyisle_android

import org.junit.Assert.*
import org.junit.Test
class BatchTest {
    @Test fun rows(){
        val r=BatchParser.parse("One----u---- pass \nTwo|v|123\nx\ty")
        assertEquals(3,r.size)
        assertEquals(" pass ",r.first().values["密码"])
        assertEquals("x",r.last().values["账号"])
    }
    @Test fun blocks(){
        val r=BatchParser.parse("平台：A\n账号：x\n密码：p\n安全码：0001\n平台：B\n账号：y\n密码：q\n恢复码：a\nb")
        assertEquals(2,r.size)
        assertEquals("a\nb",r.last().values["恢复码"])
        assertEquals("0001",r.first().values["安全码"])
    }
    @Test fun spreadsheet(){
        val r=BatchParser.parse("账号,名称,密码,备注\nu,A,\"a,b\",\"x\"\"y\"\nv,B,z,")
        assertEquals("a,b",r.first().values["密码"])
        assertEquals("x\"y",r.first().values["备注"])
        assertEquals("B",r.last().values["名称"])
    }
    @Test fun limits(){
        assertTrue(runCatching{BatchParser.parse("a|b|c\n".repeat(101))}.isFailure)
        assertTrue(BatchParser.parse("a|b|c|d").single().warning.isNotEmpty())
        assertEquals(accountKey(" Test ","a"),accountKey("test","a"))
    }
}

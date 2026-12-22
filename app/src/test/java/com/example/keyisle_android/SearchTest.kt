package com.example.keyisle_android

import org.junit.Assert.*
import org.junit.Test

class SearchTest {
    @Test fun keywords(){
        val columns=listOf("名称" to "招商银行","账号" to "Alice123","备注" to "工资卡","自定义字段" to "杭州分行")
        assertEquals("名称、账号、备注、自定义字段",matchColumns(columns,listOf("招商","ICE","工资","杭州"))?.second)
        assertNull(matchColumns(columns,listOf("招商","北京")))
    }
    @Test fun privateFields(){
        assertTrue(searchableField("普通文本","开户行"))
        assertFalse(searchableField("保密文本","编号"))
        assertFalse(searchableField("保密多行文本","编号"))
        assertFalse(searchableField("普通文本","支付密码"))
        assertFalse(searchableField("普通文本","Password"))
        assertFalse(searchableField("未知类型","编号"))
    }
    @Test fun noUser(){
        assertEquals("0012",BatchParser.parse("名称,密码\n银行A,0012").single().values["密码"])
        assertEquals("4321",PasteParser.parse("银行名称：测试银行\n支付密码：4321").values["密码"])
    }
}

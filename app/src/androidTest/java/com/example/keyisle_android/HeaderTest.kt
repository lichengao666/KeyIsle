package com.example.keyisle_android

import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.*
import org.junit.Assert.assertEquals

class HeaderTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()

    @Test fun editorHeaderStaysVisible(){
        val a=ui.activity
        Assume.assumeTrue(a.packageName.endsWith(".qa"))
        val data=fresh()
        ui.runOnUiThread { a.setContent { Home(a,data,0,0){_,_->} } }
        ui.onNodeWithText("＋").performClick()
        fun positions()=listOf("返回","编辑账号","锁定").map{
            ui.onNodeWithText(it).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        }
        val before=positions()
        ui.onNodeWithText("保存账号").performScrollTo().assertIsDisplayed()
        assertEquals(before,positions())
        ui.onNodeWithText("返回").performClick()
        ui.onNodeWithText("批量添加").assertIsDisplayed()
    }
}

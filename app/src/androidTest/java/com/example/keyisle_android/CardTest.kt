package com.example.keyisle_android

import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.*
import org.junit.Assert.assertEquals

class CardTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    @Test fun inlineActions(){
        val a=ui.activity
        Assume.assumeTrue(a.packageName.endsWith(".qa"))
        val data=fresh()
        data.updateRow("accounts",org.json.JSONObject().put("id",uid()).put("name","Demo").put("user","demo-user").put("pass","demo-pass"))
        ui.runOnUiThread { a.setContent { Home(a,data,0,0){_,_->} } }
        ui.onNodeWithText("编辑").assertDoesNotExist()
        ui.waitUntil(10000){a.hasWindowFocus()}
        for((label,value) in listOf("复制账号" to "demo-user","复制密码" to "demo-pass")){
            ui.onNodeWithContentDescription(label).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            ui.runOnIdle{assertEquals(value,a.getSystemService(android.content.ClipboardManager::class.java).primaryClip?.getItemAt(0)?.text.toString())}
            ui.onNodeWithText("demo-pass").assertDoesNotExist()
        }
        ui.onNodeWithContentDescription("显示密码").performClick()
        ui.onNodeWithText("demo-pass").assertIsDisplayed()
        ui.onNodeWithContentDescription("隐藏密码").performClick()
        ui.onNodeWithText("Demo").performClick()
        ui.onNodeWithText("更新账号").assertExists()
    }
}

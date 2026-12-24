package com.example.keyisle_android

import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.*
import org.junit.Assert.assertEquals

class GroupsUiTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    @Test fun filtersAndLegacyTags(){
        val a=ui.activity
        Assume.assumeTrue(a.packageName.endsWith(".qa"))
        val data=fresh()
        for(name in listOf("123","微信","QQ","工作QQ")){
            data.updateRow("accounts",org.json.JSONObject().put("id",uid()).put("name",name))
        }
        data.updateRow("tags",org.json.JSONObject().put("id",uid()).put("name","旧平台").put("kind","平台"))
        ui.runOnUiThread { a.setContent { Home(a,data,0,0){_,_->} } }
        ui.onNodeWithText("标签").assertDoesNotExist()
        ui.onNodeWithText("123  1").assertDoesNotExist()
        ui.onNodeWithText("QQ  2").performClick()
        ui.onNodeWithText("123").assertDoesNotExist()
        ui.onNodeWithText("工作QQ").assertExists()
        ui.onNodeWithText("QQ  2").performClick()
        ui.onNodeWithText("123").assertExists()
        ui.onNodeWithText("工具").performClick()
        ui.onNodeWithText("旧平台").performClick()
        ui.onNodeWithText("编辑标签").assertExists()
        ui.onNodeWithText("平台").assertDoesNotExist()
    }
}

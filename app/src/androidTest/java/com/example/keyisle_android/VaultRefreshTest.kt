package com.example.keyisle_android

import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.*
import org.junit.Assert.assertEquals

class VaultRefreshTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    @Test fun pullReloadsCurrentVault(){
        val a=ui.activity
        Assume.assumeTrue(a.packageName.endsWith(".profiles.qa") && a.people.isEmpty())
        ui.runOnIdle{a.create("Refresh demo",0,"")}
        ui.waitUntil(20000){a.db!=null && !a.busy}
        val (key,data)=a.store.unlock("")
        data.updateRow("accounts",org.json.JSONObject().put("id",uid()).put("name","微信演示"))
        a.store.save(key,data)
        key.fill(0)
        ui.onNodeWithText("微信演示").assertDoesNotExist()
        ui.onRoot().performTouchInput{swipeDown(startY=height*0.4f,endY=height*0.85f)}
        ui.waitUntil(10000){ui.onAllNodesWithText("微信演示").fetchSemanticsNodes().isNotEmpty()}
        ui.onNodeWithText("微信  1").assertExists()
    }
}

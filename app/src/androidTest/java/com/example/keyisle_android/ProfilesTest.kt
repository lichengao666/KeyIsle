package com.example.keyisle_android

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.json.JSONObject
import org.junit.*
import org.junit.Assert.*

class ProfilesTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    private fun click(s:String)=ui.onNodeWithText(s).apply{if(!isDisplayed())performScrollTo()}.performClick()
    private fun waitFor(s:String)=ui.waitUntil(30000){ui.onAllNodesWithText(s).fetchSemanticsNodes().isNotEmpty()}
    private fun type(i:Int,s:String)=ui.onAllNodes(hasSetTextAction())[i].performScrollTo().performTextReplacement(s)
    @Test fun upgradeAndSwitch(){
        val a=ui.activity
        Assume.assumeTrue(a.packageName.endsWith(".profiles.qa") && a.people.isEmpty())
        val pass="demo-legacy-457"
        val legacy=a.vault("legacy")
        val db=fresh()
        db.updateRow("accounts",JSONObject().put("name","Original").put("pass","private").put("id",uid()))
        val file=java.io.File(legacy.dir,"isle.bin")
        // Build a v1.0 KIS1 file without invoking the current vault writer.
        val originalKey=randomBytes(32)
        file.writeBytes("KIS1".toByteArray()+Crypto.wrap(pass,originalKey)+Crypto.seal(originalKey,db.toString().toByteArray()))
        val before=file.readBytes()
        ui.runOnIdle{a.refresh()}
        click("默认用户");type(0,pass);click("解锁");waitFor("Original")
        assertArrayEquals(before,file.readBytes())
        ui.runOnIdle{a.setTimeout(false,420)}
        click("锁定");click("＋ 添加用户");type(0,"Guest")
        ui.onNode(isToggleable()).performScrollTo().performClick()
        click("创建保险库");waitFor("保险库")
        assertTrue(a.db!!.rows("accounts").isEmpty())
        assertEquals(60,a.idleSeconds)
        val guest=a.profile
        val guestData=fresh()
        guestData.updateRow("accounts",JSONObject().put("name","Guest entry").put("pass","guest-secret").put("id",uid()))
        ui.runOnIdle{a.save(guestData){}}
        waitFor("Guest entry")
        val directKey=a.vault(guest).unlock("").first
        assertFalse(java.io.File(a.vault(guest).dir,"isle.bin").readText().contains("guest-secret"))
        click("锁定");click("Guest");waitFor("保险库")
        assertEquals(guest,a.profile)
        ui.onNodeWithText("设置").performClick()
        click("语言");ui.onNodeWithText("English").performClick()
        waitFor("Security & privacy")
        click("Master password");type(0,pass);type(1,pass)
        ui.onNodeWithText("Confirm and lock").performClick()
        waitFor("＋ Add user");assertFalse(a.vault(guest).direct())
        assertTrue(runCatching{a.vault(guest).read(directKey)}.isFailure)
        assertTrue(runCatching{a.vault(guest).unlock("")}.isFailure)
        click("Guest");type(0,pass);click("Unlock");waitFor("Guest entry")
        ui.onNodeWithText("Settings").performClick()
        click("Master password");type(0,pass)
        ui.onNodeWithText("Confirm and lock").performClick()
        waitFor("＋ Add user");assertTrue(a.vault(guest).direct())
        click("Guest");waitFor("Guest entry")
        ui.runOnIdle{a.lock()}
        for(i in 3..5){
            ui.runOnIdle{a.create("Guest $i",1,"")}
            waitFor("Vault");click("Lock")
        }
        ui.onNodeWithText("5-user limit reached").assertIsNotEnabled()
        ui.runOnIdle{a.create("Sixth",1,"")}
        assertEquals(5,a.people.size)
        ui.onAllNodesWithText("Manage")[1].performScrollTo().performClick()
        click("Delete user");ui.onNodeWithText("Delete permanently").performClick()
        waitFor("＋ Add user")
        assertFalse(a.vault(guest).exists())
        click("Default user");type(0,pass);click("Unlock");waitFor("Original")
        assertEquals(420,a.idleSeconds)
        ui.onNodeWithText("Guest entry").assertDoesNotExist()
        assertArrayEquals(before,file.readBytes())
        ui.activityRule.scenario.recreate()
        waitFor("Default user")
        assertEquals(4,ui.activity.people.size)
    }
}

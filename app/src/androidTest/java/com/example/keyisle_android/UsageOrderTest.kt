package com.example.keyisle_android

import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.*
import org.junit.Assert.assertEquals

class UsageOrderTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    @Test fun stableUntilRefresh(){
        val a=ui.activity
        Assume.assumeTrue(a.packageName.endsWith(".profiles.qa") && a.people.isEmpty())
        ui.runOnIdle{a.create("Ordering",0,"")}
        ui.waitUntil(20000){a.db!=null && !a.busy}
        val data=fresh()
        val now=System.currentTimeMillis()
        fun add(name:String,uses:Int,newEntry:Boolean,created:Long){
            data.updateRow("accounts",org.json.JSONObject().put("id",uid()).put("name",name)
                .put("uses",uses).put("pass","sample").put("newEntry",newEntry).put("created",created))
        }
        add("Old",0,true,now-90000000)
        add("Frequent",2,false,now-5000)
        add("Recent",1,false,now-3000)
        add("New",0,true,now)
        ui.runOnIdle{a.save(data){}}
        ui.waitUntil(20000){!a.busy}
        fun order()=listOf("Old","Frequent","Recent","New").sortedBy{ui.onNodeWithText(it).getUnclippedBoundsInRoot().top}
        assertEquals(listOf("New","Frequent","Recent","Old"),order())
        ui.onAllNodesWithContentDescription("显示密码")[2].performScrollTo().performClick()
        assertEquals(listOf("New","Frequent","Recent","Old"),order())
        ui.onNodeWithContentDescription("隐藏密码").performScrollTo().performClick()
        ui.onAllNodesWithContentDescription("显示密码")[2].performScrollTo().performClick()
        assertEquals(3,a.db!!.rows("accounts").single{it.str("name")=="Recent"}.getInt("uses"))
        ui.runOnIdle{a.reloadVault()}
        ui.waitUntil(20000){!a.busy}
        assertEquals(listOf("New","Recent","Frequent","Old"),order())
        val next=a.db!!.copyJson()
        for(user in listOf("alpha","beta")){
            next.updateRow("accounts",org.json.JSONObject().put("id",uid()).put("name","Demo").put("user",user).put("pass","test"))
        }
        ui.runOnIdle{a.save(next){}}
        ui.waitUntil(20000){!a.busy}
        ui.onNodeWithText("alpha").assertDoesNotExist()
        ui.onNodeWithText("2 个账号").performScrollTo().performClick()
        ui.onNodeWithText("alpha").assertExists()
        ui.onNodeWithText("Demo").assertExists()
        ui.onNodeWithText("beta").assertExists()
        ui.onNode(hasText("alpha") and hasText("Demo")).assertDoesNotExist()
        val alpha=hasAnyAncestor(hasText("alpha") and hasClickAction())
        ui.onNode(hasContentDescription("添加收藏") and alpha).performScrollTo().performClick()
        ui.waitUntil(20000){!a.busy}
        assertEquals("alpha",a.db!!.rows("accounts").single{it.optBoolean("star")}.str("user"))
        ui.onNode(hasContentDescription("取消收藏") and alpha).performScrollTo().performClick()
        ui.waitUntil(20000){!a.busy}
        assertEquals(0,a.db!!.rows("accounts").count{it.optBoolean("star")})
        ui.onNodeWithText("2 个账号").performScrollTo().performClick()
        ui.onNode(hasSetTextAction()).performScrollTo().performTextReplacement("Demo")
        ui.onNode(hasText("beta") and hasText("••••••••")).assertExists()
    }
}

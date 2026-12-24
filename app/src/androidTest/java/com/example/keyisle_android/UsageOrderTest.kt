package com.example.keyisle_android

import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.*
import org.junit.Assert.assertEquals

class UsageOrderTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    @Test fun revealReordersImmediately(){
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
        assertEquals(listOf("New","Recent","Frequent","Old"),order())
        ui.onNodeWithContentDescription("隐藏密码").performScrollTo().performClick()
        ui.onAllNodesWithContentDescription("显示密码")[1].performScrollTo().performClick()
        assertEquals(3,a.db!!.rows("accounts").single{it.str("name")=="Recent"}.getInt("uses"))
    }
}

package com.example.keyisle_android

import org.junit.Test
import org.junit.Assert.*
import org.json.*

class RestoreTest {
    private fun item(id:String,name:String,p:String)=JSONObject().put("id",id).put("name",name).put("pass",p)
    @Test fun compareAndChoose(){
        val db=fresh()
        db.updateRow("accounts",item("a","Bank","local").put("uses",7))
        db.updateRow("accounts",item("b","Only here","abc"))
        val other=fresh()
        other.updateRow("accounts",item("a","Bank","different"))
        other.updateRow("accounts",item("c","New","abc"))
        other.updateRow("accounts",item("d","Trash","abc").put("deleted",1))
        val original=db.toString()
        val plan=RestorePlan(db,other)
        assertEquals(2,plan.differences.size)
        assertEquals(listOf("密码"),plan.differences.first().changed)
        val merged=plan.merge(emptyMap()).rows("accounts")
        assertEquals(3,merged.size)
        assertEquals("local",merged.first().str("pass"))
        val updated=plan.merge(mapOf("accounts/a" to Decision.IMPORT)).rows("accounts").first()
        assertEquals("different",updated.str("pass"))
        assertEquals(7,updated.getInt("uses"))
        val copies=plan.merge(mapOf("accounts/a" to Decision.COPY)).rows("accounts")
        assertEquals(4,copies.distinctBy{it.str("id")}.size)
        assertEquals(original,db.toString())
    }
    @Test fun remapTagsAndAvoidAmbiguousUpdates(){
        val db=fresh()
        db.updateRow("tags",item("1","Home",""))
        db.updateRow("accounts",item("a","Bank","x"))
        db.updateRow("accounts",item("b","Bank","y"))
        val other=fresh()
        other.updateRow("tags",item("2","Home",""))
        other.updateRow("accounts",item("c","Bank","z"))
        other.updateRow("accounts",item("d","Demo","z").put("ids",JSONArray(listOf("2"))))
        val plan=RestorePlan(db,other)
        assertTrue(plan.differences.first().ambiguous)
        val next=plan.merge(emptyMap())
        assertEquals(3,next.rows("accounts").size)
        assertEquals(listOf("1"),next.rows("accounts").last().ids())
        assertEquals(1,next.rows("tags").size)
        assertEquals(0,RestorePlan(db,db.copyJson()).differences.size)
    }
}


package com.example.keyisle_android

import org.json.JSONArray
import org.json.JSONObject

internal enum class Decision { KEEP, IMPORT, COPY }
internal data class Difference(
    val table:String,val incoming:JSONObject,val local:JSONObject?,
    val changed:List<String>,val ambiguous:Boolean=false
){
    val id get()=incoming.str("id")
    val key get()=table+"/"+id
    val isNew get()=local==null && !ambiguous
    val title get()=when(table){"tags"->"标签";"templates"->"模板";else->"账号"}
    val default get()=if(isNew)Decision.IMPORT else Decision.KEEP
}

private fun identity(table:String,row:JSONObject)=accountKey(row.str("name"),
    when(table){"tags"->row.str("kind");"accounts"->row.str("user");else->""})

private fun changes(table:String,a:JSONObject,b:JSONObject)=buildList {
    if(a.str("name")!=b.str("name"))add("名称")
    if(table=="tags"){
        if(a.str("kind")!=b.str("kind"))add("类别")
        if(a.optInt("color")!=b.optInt("color"))add("颜色")
    }else{
        if(a.ids().toSet()!=b.ids().toSet())add("关联标签")
        fun fields(row:JSONObject)=row.rows("fields").map{listOf(it.str("name"),it.str("type"),it.str("value"))}
        if(fields(a)!=fields(b))add("自定义字段")
        if(table=="accounts"){
            if(a.optLong("deleted")>0)add("本地在回收站")
            if(a.str("user")!=b.str("user"))add("账号")
            if(a.str("pass")!=b.str("pass"))add("密码")
            if(a.str("note")!=b.str("note"))add("备注")
            if(a.optBoolean("star")!=b.optBoolean("star"))add("收藏")
            if(a.optBoolean("pinned")!=b.optBoolean("pinned"))add("置顶")
        }
    }
}

internal class RestorePlan(private val current:JSONObject,val backup:JSONObject){
    val differences=mutableListOf<Difference>()
    var same=0
        private set
    val trashed=backup.rows("accounts").count{it.optLong("deleted")>0}
    private val tables=listOf("tags","templates","accounts")
    private val tagIds=mutableMapOf<String,String>()

    init {
        for(table in tables){
            val local=current.rows(table)
            val source=backup.rows(table)
            require(source.all{it.str("id").isNotBlank() && it.str("name").isNotBlank()})
            require(source.distinctBy{it.str("id")}.size==source.size)
            val byId=local.associateBy{it.str("id")}
            val byName=local.groupBy{identity(table,it)}
            val reserved=source.map{it.str("id")}.toSet()
            val counts=source.groupingBy{identity(table,it)}.eachCount()
            for(original in source){
                val row=original.copyJson()
                val id=row.str("id")
                if(table!="tags"){
                    row.put("ids",JSONArray(row.ids().map{tagIds.getValue(it)}))
                    row.rows("fields")
                }
                if(table=="accounts"){
                    require(row.str("pass").isNotEmpty())
                    if(row.optLong("deleted")>0)continue
                }
                val key=identity(table,row)
                val candidates=byName[key].orEmpty()
                // A name match never takes a local row reserved for a stable ID.
                val match=byId[id] ?: candidates.singleOrNull()?.takeIf{
                    counts[key]==1 && it.str("id") !in reserved
                }
                val ambiguous=match==null && candidates.isNotEmpty() && table!="tags"
                if(table=="tags")tagIds[id]=match?.str("id")?:id
                val diff=if(match!=null)changes(table,match,row) else emptyList()
                if(match!=null && diff.isEmpty())same++
                else differences+=Difference(table,row,match,diff,ambiguous)
            }
        }
    }

    fun merge(choices:Map<String,Decision>):JSONObject {
        val result=current.copyJson()
        val requiredTags=mutableSetOf<String>()
        for(table in tables.asReversed()){
            val rows=result.rows(table).associateByTo(linkedMapOf()){it.str("id")}
            for(d in differences.filter{it.table==table}){
                val choice=choices[d.key]?:d.default
                if(choice==Decision.KEEP && !(table=="tags" && d.id in requiredTags && d.isNew))continue
                require(!d.ambiguous || choice==Decision.COPY)
                val row=d.incoming.copyJson()
                if(choice==Decision.COPY){
                    require(table!="tags")
                    row.put("id",uid())
                }else d.local?.let{old->
                    row.put("id",old.str("id"))
                    if(table=="accounts"){
                        row.recordChanges(old,current.rows("tags")+backup.rows("tags"))
                        for(k in listOf("uses","lastUsed","newEntry","created"))row.put(k,old.opt(k))
                    }
                }
                if(table!="tags")requiredTags.addAll(row.ids())
                rows[row.str("id")]=row
            }
            result.put(table,JSONArray(rows.values.toList()))
        }
        return result
    }
}



package com.example.keyisle_android

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.json.*

internal fun JSONObject.recordChanges(old:JSONObject,tags:List<JSONObject>){
    val changes=JSONArray()
    fun diff(label:String,before:String,after:String,secret:Boolean=false){
        if(before!=after)changes.put(JSONObject().put("label",label).put("before",before)
            .put("after",after).put("secret",secret))
    }
    for((key,label) in mapOf("name" to "名称","user" to "账号","pass" to "密码","note" to "备注")){
        diff(label,old.str(key),str(key),key=="pass")
    }
    fun flag(v:Boolean)=if(v)"开启" else "关闭"
    for((k,label) in mapOf("star" to "收藏","pinned" to "置顶","deleted" to "移入回收站")){
        fun enabled(row:JSONObject)=if(k=="deleted")row.optLong(k)>0 else row.optBoolean(k)
        diff(label,flag(enabled(old)),flag(enabled(this)))
    }
    if(old.ids().toSet()!=ids().toSet()){
        fun names(row:JSONObject)=row.ids().map{id->tags.find{it.str("id")==id}?.str("name")?:"已删除标签"}.sorted().joinToString("、")
        diff("标签",names(old),names(this))
    }
    val previous=old.rows("fields").associateBy{it.str("key")}
    val current=rows("fields").associateBy{it.str("key")}
    for(id in previous.keys+current.keys){
        val a=previous[id]
        val b=current[id]
        val label=(b?:a!!).str("name")
        if(a!=null && b!=null){
            diff("字段名称",a.str("name"),b.str("name"))
            diff(label+"的类型",a.str("type"),b.str("type"))
        }
        val sensitive=listOfNotNull(a,b).any{!searchableField(it.str("type"),it.str("name"))}
        if((a==null || b==null) && (a?:b!!).str("value").isEmpty())
            diff("自定义字段",a?.str("name").orEmpty(),b?.str("name").orEmpty())
        else diff(label,a?.str("value").orEmpty(),b?.str("value").orEmpty(),sensitive)
    }
    val shared=previous.keys.intersect(current.keys)
    fun order(fields:Map<String,JSONObject>)=fields.keys.filter{it in shared}.joinToString(" → "){current.getValue(it).str("name")}
    diff("字段顺序",order(previous),order(current))
    val history=JSONArray(old.rows("history"))
    if(changes.length()>0){
        val now=System.currentTimeMillis()
        put("updated",now)
        history.put(JSONObject().put("time",now).put("changes",changes))
    }else put("updated",old.optLong("updated"))
    put("history",history)
}

@Composable internal fun ChangeHistory(item:JSONObject){
    val history=remember(item){item.rows("history").asReversed()}
    var expanded by remember(LocalMaskEpoch.current){mutableStateOf(false)}
    panel{
        Text((if(LocalEnglish.current)"Created " else "创建于 ")+stamp(item.optLong("created"))+(if(LocalEnglish.current)"\nUpdated " else "\n修改于 ")+stamp(item.optLong("updated")),
            style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
        HorizontalDivider()
        Row(Modifier.fillMaxWidth().clickable(enabled=history.isNotEmpty()){expanded=!expanded}.heightIn(min=48.dp),
            verticalAlignment=Alignment.CenterVertically){
            Text(if(LocalEnglish.current)"Changes (${history.size})" else "修改记录（${history.size}）",Modifier.weight(1f),style=MaterialTheme.typography.titleMedium)
            if(history.isNotEmpty())Box(Modifier.rotate(if(expanded)90f else 0f)){Glyph(R.drawable.isle_next,18)}
        }
        if(expanded)history.forEach{event->
            Text(stamp(event.optLong("time")),color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.labelLarge)
            event.rows("changes").forEach{change->
                val secret=change.optBoolean("secret")
                var shown by remember{mutableStateOf(false)}
                LaunchedEffect(shown){if(shown){delay(10000);shown=false}}
                val en=LocalEnglish.current
                val label=change.str("label")
                fun display(k:String)=when{
                    change.str(k).isEmpty()->if(en)"(empty)" else "（空）"
                    secret && !shown->"••••••••"
                    en && label in listOf("收藏","置顶","移入回收站")->if(change.str(k)=="开启")"On" else "Off"
                    en && label.endsWith("的类型")->translate(change.str(k),true)
                    en->"“"+change.str(k)+"”"
                    else->"「"+change.str(k)+"」"
                }
                Row(verticalAlignment=Alignment.CenterVertically){
                    Text(if(LocalEnglish.current)(if(label.endsWith("的类型"))label.removeSuffix("的类型")+" type" else tr(label))+"  "+display("before")+" → "+display("after") else "将"+change.str("label")+display("before")+"修改为"+display("after"),Modifier.weight(1f))
                    if(secret)EyeButton(shown){shown=!shown}
                }
            }
            HorizontalDivider()
        }
    }
}

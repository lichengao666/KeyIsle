package com.example.keyisle_android

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.*

private val extraTypes=mapOf("备用邮箱" to "邮箱","绑定手机" to "手机号","安全码" to "保密文本","恢复码" to "保密多行文本")
private fun account(v:Map<String,String>):JSONObject{
    val now=System.currentTimeMillis()
    val extras=extraTypes.mapNotNull{(name,type)->
        val value=v[name].orEmpty()
        if(value.isEmpty())null else JSONObject().put("key",uid()).put("name",name).put("type",type).put("value",value)
    }
    return JSONObject().put("id",uid()).put("name",v.getValue("名称").trim()).put("user",v["账号"].orEmpty().trim())
        .put("pass",v.getValue("密码")).put("note",v["备注"].orEmpty()).put("ids",JSONArray())
        .put("fields",JSONArray(extras)).put("newEntry",true).put("created",now).put("updated",now)
}

@Composable fun Batch(a:MainActivity,db:JSONObject,done:()->Unit){
    var raw by remember{mutableStateOf("")}
    var common by remember{mutableStateOf("")}
    var rows by remember{mutableStateOf(listOf<Candidate>())}
    var selected by remember{mutableStateOf(setOf<Int>())}
    var expanded by remember{mutableIntStateOf(-1)}
    var confirm by remember{mutableStateOf(false)}
    val existing=remember(db){db.rows("accounts").map{accountKey(it.str("name"),it.str("user"))}.toSet()}
    if(rows.isEmpty()){
        panel{
            Text("每行一个账号",fontWeight=FontWeight.Bold)
            Text("名称----账号----密码（账号选填）\n也可用竖线、制表符或英文逗号分列。带标签的多行记录请用空行隔开。")
            Text("只有名称和密码时，请加表头「名称,密码」。支持表头：名称、账号、密码、备用邮箱、绑定手机、安全码、恢复码、备注。每批最多 100 条。")
            input("统一名称（仅补空缺）",common){common=it}
            input("粘贴多条账号信息",raw,true,true){raw=it}
            action("从剪贴板粘贴"){
                val clip=runCatching{a.getSystemService(android.content.ClipboardManager::class.java)
                    .primaryClip?.getItemAt(0)?.text?.toString()}.getOrNull()
                if(clip.isNullOrBlank())a.message("剪贴板没有文本") else raw=clip
            }
            Button({
                try{
                    val keys=existing.toMutableSet()
                    rows=BatchParser.parse(raw).map{r->
                        if(r.values["名称"].isNullOrBlank())r.copy(values=r.values+("名称" to common)) else r
                    }
                    selected=rows.indices.filter{i->
                        val r=rows[i]
                        val v=r.values
                        r.warning.isEmpty() && complete(v) && keys.add(accountKey(v.getValue("名称"),v["账号"].orEmpty()))
                    }.toSet()
                    expanded=-1
                }catch(e:IllegalArgumentException){a.message(e.message?:"请检查格式")}
            },Modifier.fillMaxWidth()){Text("识别并预览")}
        }
        return
    }
    val used=existing.toMutableSet()
    val issues=rows.mapIndexed{i,r->
        val key=accountKey(r.values["名称"].orEmpty(),r.values["账号"].orEmpty())
        when{
            !complete(r.values)->"请补齐名称和密码"
            key in existing->"库中已有相同名称和账号（含回收站）"
            key in used->"与本批已选账号重复"
            else->{if(i in selected)used+=key;""}
        }
    }
    val chosen=selected.filter{issues[it].isEmpty()}
    Text("共 ${rows.size} 条 · 已选 ${chosen.size} 条",fontWeight=FontWeight.Bold)
    Text("展开可修改，重复账号不会覆盖。请核对名称与账号，尤其是含分隔符的密码。")
    chips{
        action("重新识别"){confirm=false;rows=emptyList()}
        action(if(selected.isEmpty())"全选有效项" else "取消全选"){
            val keys=existing.toMutableSet()
            selected=if(selected.isNotEmpty())emptySet() else rows.indices.filter{i->
                val v=rows[i].values
                rows[i].warning.isEmpty() && complete(v) && keys.add(accountKey(v.getValue("名称"),v["账号"].orEmpty()))
            }.toSet()
        }
    }
    @Composable fun submit(){
        Button({confirm=true},Modifier.fillMaxWidth(),enabled=chosen.isNotEmpty()&&!a.busy){Text("添加 ${chosen.size} 条账号")}
    }
    submit()
    rows.forEachIndexed{i,r->
        panel{
            Row(verticalAlignment=Alignment.CenterVertically){
                Checkbox(i in chosen,{selected=if(it)selected+i else selected-i},enabled=issues[i].isEmpty())
                Column(Modifier.weight(1f)){
                    Text("第 ${r.line} 行 · "+r.values["名称"].orEmpty().ifBlank{"未命名"},fontWeight=FontWeight.Bold)
                    if(!r.values["账号"].isNullOrBlank())Text(r.values["账号"].orEmpty())
                }
                TextButton({expanded=if(expanded==i)-1 else i}){Text(if(expanded==i)"收起" else "展开")}
            }
            if(r.warning.isNotEmpty())Text(r.warning,color=MaterialTheme.colorScheme.error)
            if(issues[i].isNotEmpty())Text(issues[i],color=MaterialTheme.colorScheme.error)
            if(expanded==i)key(i){
                (listOf("名称","账号","密码")+extraTypes.keys.filter{it in r.values}+"备注").forEach{k->
                    input(k,r.values[k].orEmpty(),k in listOf("密码","安全码","恢复码") || k=="备注" && r.warning.isNotEmpty(),k=="备注"||k=="恢复码"){s->
                        rows=rows.toMutableList().apply{set(i,r.copy(values=rows[i].values+(k to s)))}
                    }
                }
            }
        }
    }
    if(rows.size>3)submit()
    if(confirm)AlertDialog({confirm=false},title={Text("确认批量添加")},text={
        Text("将保存 ${chosen.size} 条账号，跳过 ${rows.size-chosen.size} 条。已有记录保持不变。")
    },confirmButton={TextButton({
        confirm=false
        val next=db.copyJson()
        chosen.sorted().forEach{next.getJSONArray("accounts").put(account(rows[it].values))}
        a.save(next){a.message("已添加 ${chosen.size} 条账号");done()}
    },enabled=!a.busy){Text("确认添加")}},dismissButton={TextButton({confirm=false}){Text("取消")}})
}
private fun complete(v:Map<String,String>)=listOf("名称","密码").all{!v[it].isNullOrBlank()}




package com.example.keyisle_android

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.json.JSONObject

@Composable internal fun RestorePreview(a:MainActivity,plan:RestorePlan){
    var replace by remember{mutableStateOf(false)}
    var confirm by remember{mutableStateOf(false)}
    val choices=remember{mutableStateMapOf<String,Decision>()}
    val sorted=remember(plan){plan.differences.sortedBy{it.isNew}}
    val newCount=sorted.count{it.isNew}
    val required=sorted.filter{it.table!="tags" && (choices[it.key]?:it.default)!=Decision.KEEP}
        .flatMap{it.incoming.ids()}.toSet()
    fun requiredTag(d:Difference)=d.table=="tags" && d.isNew && d.id in required
    fun selected(d:Difference)=if(requiredTag(d))Decision.IMPORT else choices[d.key]?:d.default
    val updates=sorted.count{!it.isNew && selected(it)==Decision.IMPORT}
    val additions=sorted.count{selected(it)==Decision.COPY || it.isNew && selected(it)==Decision.IMPORT}
    val backup=plan.backup
    val totals="备份含 ${backup.rows("accounts").size} 条账号（含回收站 ${plan.trashed} 条）、${backup.rows("tags").size} 个标签、${backup.rows("templates").size} 个模板。"
    val summary="将新增 $additions 项，更新 $updates 项，其余本地数据保留。"
    fun cancel(){if(!a.busy){if(confirm)confirm=false else a.pending=null}}
    AlertDialog(onDismissRequest={cancel()},title={Text(if(confirm)"确认恢复" else "选择恢复方式")},text={
        if(confirm){
            Text(if(replace) "$totals\n当前全部记录、标签、模板和回收站都将被替换，无法撤销。主密码不变。"
                else "$summary\n更新会用备份内容替换所选条目，主密码不变。")
        }else LazyColumn(Modifier.fillMaxWidth().heightIn(max=480.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
            item{
                chips{
                    pill("合并恢复",!replace){replace=false}
                    pill("覆盖恢复",replace){replace=true}
                }
                Spacer(Modifier.height(10.dp))
                Text(totals)
            }
            if(replace){
                item{Text("覆盖将清空当前保险库后用备份替换，本地独有的内容将丢失。",color=MaterialTheme.colorScheme.error)}
            }else{
                item{
                    Text("新增 $newCount 项 · 变化或待核对 ${sorted.size-newCount} 项 · 相同 ${plan.same} 项")
                    Text("默认只新增。相同项和备份回收站不导入。关联的新标签会随记录添加。",style=MaterialTheme.typography.bodyMedium)
                    if(newCount>0)chips{
                        action("全选新增"){sorted.filter{it.isNew}.forEach{choices[it.key]=Decision.IMPORT}}
                        action("取消全选"){choices.clear();sorted.forEach{choices[it.key]=Decision.KEEP}}
                    }
                }
                items(sorted,key={it.key}){d->
                    HorizontalDivider()
                    Spacer(Modifier.height(8.dp))
                    Text(d.title+" · "+d.incoming.str("name"),style=MaterialTheme.typography.titleMedium)
                    if(d.incoming.str("user").isNotBlank())Text(d.incoming.str("user"))
                    when{
                        d.isNew->Text(if(requiredTag(d))"新增 · 已选记录需要此标签" else "新增")
                        d.ambiguous->Text("无法唯一匹配，可另存一份",color=MaterialTheme.colorScheme.error)
                        else->{
                            Text("变化："+d.changed.joinToString("、"),color=MaterialTheme.colorScheme.primary)
                            val local=requireNotNull(d.local)
                            if("名称" in d.changed || "账号" in d.changed)
                                Text("本地："+listOf(local.str("name"),local.str("user")).filter{it.isNotBlank()}.joinToString(" · "))
                            if(local.optLong("updated")>0 && d.incoming.optLong("updated")>0)
                                Text("本地 "+stamp(local.optLong("updated"))+"\n备份 "+stamp(d.incoming.optLong("updated")),style=MaterialTheme.typography.bodySmall)
                        }
                    }
                    if(!requiredTag(d))chips{
                        val choice=selected(d)
                        pill(if(d.isNew)"跳过" else "保留本地",choice==Decision.KEEP){choices[d.key]=Decision.KEEP}
                        if(!d.ambiguous)pill(if(d.isNew)"添加" else "用备份更新",choice==Decision.IMPORT){choices[d.key]=Decision.IMPORT}
                        if(!d.isNew && d.table!="tags")pill("另存一份",choice==Decision.COPY){choices[d.key]=Decision.COPY}
                    }
                }
            }
        }
    },confirmButton={
        TextButton({
            if(!confirm)confirm=true
            else {
                val next=if(replace)backup else plan.merge(choices.toMap())
                a.save(next){a.pending=null;a.message("恢复成功，请重新解锁");a.lock()}
            }
        },enabled=!a.busy && (replace || updates+additions>0)){
            Text(if(!confirm)"下一步" else if(replace)"确认覆盖" else "确认合并")
        }
    },dismissButton={TextButton({cancel()},enabled=!a.busy){Text(if(confirm)"返回" else "取消")}})
}


package com.example.keyisle_android

import androidx.compose.runtime.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.*
import androidx.activity.compose.BackHandler
import kotlinx.coroutines.delay
import org.json.*

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged

fun structure(x:JSONObject)=JSONObject().put("name",x.str("name")).put("ids",JSONArray(x.ids()))
    .put("fields",JSONArray(x.rows("fields").map{JSONObject().put("name",it.str("name")).put("type",it.str("type"))}))

@Composable fun value(a:MainActivity,label:String,s:String,secret:Boolean){
    panel{
        Text(tr(label),color=MaterialTheme.colorScheme.primary)
        if(secret)SecretLine(s) else Text(s)
        action("复制"){a.copySecret(s)}
    }
}
@Composable fun Generator(a:MainActivity,fill:((String)->Unit)?){
    var length by remember{mutableIntStateOf(16)}
    var flags by remember{mutableStateOf(List(4){true})}
    var exclude by remember{mutableStateOf(true)}
    var result by remember(length,flags,exclude){mutableStateOf("")}
    panel{
        Text(if(LocalEnglish.current)"Password generator · $length" else "密码生成器 · $length 位",fontWeight=FontWeight.Bold)
        Slider(length.toFloat(),{length=it.toInt()},valueRange=4f..64f)
        chips{
            listOf("大写","小写","数字","符号").forEachIndexed{i,s->pill(tr(s),flags[i]){flags=flags.mapIndexed{j,b->if(i==j)!b else b}}}
            pill(tr("排除易混淆字符"),exclude){exclude=!exclude}
        }
        if(flags.none{it})Text(tr("至少选择一类字符"))
        else Button({result=generate(length,flags,exclude)}){Text(tr("生成密码"))}
        if(result.isNotEmpty()){
            key(result){value(a,"生成结果",result,true)}
            if(fill!=null)action("填入密码"){fill(result)}
        }
    }
}
@Composable fun Editor(a:MainActivity,x:JSONObject,tags:List<JSONObject>,templates:List<JSONObject>,onDirty:(Boolean)->Unit,template:(JSONObject)->Unit,trash:()->Unit,save:(JSONObject)->Unit){
    var name by remember{mutableStateOf(x.str("name"))}
    var pinned by remember{mutableStateOf(x.optBoolean("pinned"))}
    var user by remember{mutableStateOf(x.str("user"))}
    var pass by remember{mutableStateOf(x.str("pass"))}
    var note by remember{mutableStateOf(x.str("note"))}
    var ids by remember{mutableStateOf(x.ids())}
    val fields=remember{mutableStateListOf<JSONObject>().apply{addAll(x.rows("fields").map{it.copyJson().put("key",it.optString("key",uid()))})}}
    val existing=x.has("id")
    val savedKeys=remember{if(existing)fields.map{it.str("key")}.toSet() else emptySet()}
    val initialFields=remember{JSONArray(fields).toString()}
    val dirty=name!=x.str("name") || user!=x.str("user") || pass!=x.str("pass") || note!=x.str("note") ||
        pinned!=x.optBoolean("pinned") || ids!=x.ids() || JSONArray(fields).toString()!=initialFields
    SideEffect{onDirty(dirty)}
    var generator by remember{mutableStateOf(false)}
    if(!x.has("id")){
        val occupied=buildSet {
            if(name.isNotEmpty())add("名称")
            if(user.isNotEmpty())add("账号")
            if(pass.isNotEmpty())add("密码")
            if(note.isNotEmpty())add("备注")
            fields.filter{it.str("value").isNotEmpty()}.forEach{field->
                val label=field.str("name")
                add(label)
                listOf("安全码","备用邮箱","绑定手机","恢复码").find{translate(it,true)==label}?.let{add(it)}
            }
        }
        SmartPaste(a,occupied){values->
            values.forEach{(label,v)->
                when(label){
                    "名称"->name=v
                    "账号"->user=v
                    "密码"->pass=v
                    "备注"->note=v
                    else->{
                        val type=when(label){
                            "安全码"->"保密文本"
                            "恢复码"->"保密多行文本"
                            "绑定手机"->"手机号"
                            else->"邮箱"
                        }
                        val i=fields.indexOfFirst{it.str("name")==label || it.str("name")==translate(label,true)}
                        val field=if(i<0)JSONObject().put("key",uid()).put("name",translate(label,a.english)) else fields[i].copyJson()
                        field.put("value",v).put("type",type)
                        if(i<0)fields.add(field) else fields[i]=field
                    }
                }
            }
        }
    }
    if(!x.has("id")&&fields.isEmpty())chips{templates.forEach{t->pill((if(LocalEnglish.current)"Apply " else "套用 ")+t.str("name")){
        ids=t.ids();fields.addAll(t.rows("fields").map{it.copyJson().put("key",it.optString("key",uid()))})
    }}}
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        Text(tr("置顶此条目"),Modifier.weight(1f))
        Switch(pinned,{pinned=it})
    }
    input("名称 *",name){name=it}
    input("账号（选填）",user){user=it}
    input("密码 *",pass,true){pass=it}
    if(existing)chips{
        if(user.isNotBlank())action("复制账号"){a.copySecret(user)}
        action("复制密码"){a.copySecret(pass)}
    }
    action(if(generator)"收起" else "生成密码"){generator=!generator}
    if(generator)Generator(a){pass=it;generator=false}
    chips{tags.forEach{t->
        val id=t.str("id")
        pill(t.str("name"),id in ids,t.tint()){
            ids=if(id in ids)ids-id else ids+id
        }
    }}
    input("备注",note,multi=true){note=it}
    Text(tr("自定义字段"),fontWeight=FontWeight.Bold)
    fields.forEachIndexed{i,f->key(f.str("key")){
        fun change(k:String,v:String){fields[i]=f.copyJson().put(k,v)}
        fun move(j:Int){if(j in fields.indices)fields.add(j,fields.removeAt(i))}
        var editing by remember{mutableStateOf(f.str("key") !in savedKeys)}
        val secret=f.str("type").startsWith("保密")
        panel{
            if(!editing){
                Row(verticalAlignment=Alignment.CenterVertically){
                    Text(f.str("name"),Modifier.weight(1f),style=MaterialTheme.typography.titleSmall,
                        color=MaterialTheme.colorScheme.primary)
                    if(f.str("value").isNotEmpty())TextButton({a.copySecret(f.str("value"))}){Text(tr("复制"))}
                    TextButton({editing=true}){Text(tr("编辑"))}
                }
                if(f.str("value").isNotEmpty()){
                    if(secret)SecretLine(f.str("value")) else Text(f.str("value"),Modifier.fillMaxWidth())
                }
                return@panel
            }
            var height by remember{mutableIntStateOf(200)}
            if(fields.size>1)Box(Modifier.fillMaxWidth().onSizeChanged{height=it.height}.pointerInput(i){
                var dy=0f
                detectDragGesturesAfterLongPress(onDragStart={dy=0f},onDragEnd={if(kotlin.math.abs(dy)>height)move((i+if(dy>0)1 else -1).coerceIn(fields.indices))}){c,d->c.consume();dy+=d.y}
            }){Text(tr("☰  长按拖动排序"),Modifier.padding(10.dp))}
            input("字段名称",f.str("name"),grow=true){change("name",it)}
            chips{kinds.forEach{s->pill(tr(s),s==f.str("type")){change("type",s)}}}
            input("内容",f.str("value"),secret,grow=true){change("value",it)}
            chips{if(existing)action("复制"){a.copySecret(f.str("value"))};if(i>0)action("上移"){move(i-1)};if(i<fields.lastIndex)action("下移"){move(i+1)};action("删除"){fields.removeAt(i)}
                Button({editing=false},enabled=f.str("name").isNotBlank()){Text(if(LocalEnglish.current)"Done" else "完成")}
            }
        }
    }}
    chips{listOf("安全码","备用邮箱","绑定手机","恢复码","自定义").forEachIndexed{i,s->action("＋"+tr(s)){
        fields.add(JSONObject().put("key",uid()).put("name",if(i==4)"" else translate(s,a.english)).put("type",kinds[listOf(1,5,4,3,0)[i]]))
    }}}
    if(existing){
        chips{
            action("保存为模板"){if(dirty)a.message("请先更新账号，再保存模板") else template(x)}
            action("移入回收站",trash)
        }
        ChangeHistory(x)
    }
    Button({
        if(name.isBlank()||pass.isEmpty()||fields.any{it.str("name").isBlank()})a.message("请填写必填项和字段名称")
        else {
            val now=System.currentTimeMillis()
            save(x.copyJson().put("id",x.optString("id",uid())).put("name",name.trim()).put("user",user.ifBlank{""})
                .put("pass",pass).put("note",note).put("ids",JSONArray(ids)).put("fields",JSONArray(fields))
                .put("pinned",pinned).put("newEntry",x.optBoolean("newEntry",!x.has("id")))
                .put("created",x.optLong("created",now)).put("updated",now))
        }
    },Modifier.fillMaxWidth(),enabled=!a.busy){Text(tr(if(existing)"更新账号" else "保存账号"))}
}



@Composable private fun SmartPaste(a:MainActivity,occupied:Set<String>,applyValues:(Map<String,String>)->Unit){
    var preview by remember{mutableStateOf<PasteResult?>(null)}
    var raw by remember{mutableStateOf("")}
    var error by remember{mutableStateOf<String?>(null)}
    var visible by remember(LocalMaskEpoch.current){mutableStateOf(raw.isEmpty())}
    val focus=androidx.compose.ui.platform.LocalFocusManager.current
    Surface(shape=RoundedCornerShape(18.dp),color=MaterialTheme.colorScheme.primary.copy(.08f)){
        Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text(tr("智能粘贴"),fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
            OutlinedTextField(
                value=raw,onValueChange={raw=it;error=null},
                modifier=Modifier.fillMaxWidth(),minLines=3,maxLines=7,
                placeholder={Text(tr("粘贴一条账号信息，可直接修改\n支持分行、标签或 ---- 分隔"),style=MaterialTheme.typography.bodyMedium)},
                shape=RoundedCornerShape(14.dp),isError=error!=null,
                keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(autoCorrectEnabled=false,keyboardType=KeyboardType.Text),
                visualTransformation=if(visible)VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon=if(raw.isEmpty())null else {{EyeButton(visible){visible=!visible}}}
            )
            error?.let{Text(tr(it),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)}
            FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                if(raw.isEmpty())OutlinedButton({
                    val text=runCatching{
                        a.getSystemService(android.content.ClipboardManager::class.java)
                            .primaryClip?.getItemAt(0)?.text?.toString()
                    }.getOrNull()
                    if(text.isNullOrBlank())error="剪贴板没有文本，可直接输入"
                    else {raw=text;visible=true;error=null}
                }){Text(tr("粘贴"))}
                else TextButton({raw="";error=null;visible=true}){Text(tr("清空"))}
                Button({
                    focus.clearFocus()
                    try { preview=PasteParser.parse(raw);error=null }
                    catch(e:IllegalArgumentException){error=e.message?:"无法识别，请检查格式"}
                },enabled=raw.isNotBlank()){Text(tr("识别"))}
            }
        }
    }
    val result=preview?:return
    val edits=remember(result){mutableStateMapOf<String,String>().apply{putAll(result.values)}}
    val checked=remember(result){mutableStateMapOf<String,Boolean>().apply{
        result.values.keys.forEach{put(it,it !in occupied && it !in result.uncertain)}
    }}
    val chosen=edits.filter{(k,v)->checked[k]==true && k !in occupied && v.isNotEmpty()}
    AlertDialog({preview=null},title={Text(tr("核对识别结果"))},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text(if(LocalEnglish.current)"Review ${edits.size} fields. Existing values will be kept." else "已识别 ${edits.size} 项，请核对后填入。已有内容会保留。",fontSize=14.sp)
            result.values.keys.forEach{k->
                val blocked=k in occupied
                Row(verticalAlignment=Alignment.CenterVertically){
                    Checkbox(checked[k]==true,{checked[k]=it},enabled=!blocked)
                    if(blocked)Text(if(LocalEnglish.current)tr(k)+" · Already filled" else "$k · 已有内容，跳过")
                    else input(if(k in result.uncertain)(if(LocalEnglish.current)tr(k)+" · Review" else "$k · 待确认") else k,edits.getValue(k),
                        k in listOf("密码","安全码","恢复码") || k in result.uncertain,
                        k=="恢复码" || k=="备注"){edits[k]=it}
                }
            }
        }
    },confirmButton={TextButton({applyValues(chosen);raw="";error=null;preview=null},enabled=chosen.isNotEmpty()){Text(tr("确认填入"))}},
        dismissButton={TextButton({preview=null}){Text(tr("返回修改"))}})
}

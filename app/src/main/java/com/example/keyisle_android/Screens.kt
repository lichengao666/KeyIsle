package com.example.keyisle_android

import androidx.compose.runtime.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.*
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.*
import androidx.activity.compose.BackHandler
import kotlinx.coroutines.delay
import org.json.*

val colors=listOf(0xff0064c7,0xff008578,0xff784abc,0xffb83470,0xff455a75).map{Color(it)}
val kinds=listOf("普通文本","保密文本","多行文本","保密多行文本","手机号","邮箱","网址","日期")
val pages=listOf("保险库","标签","工具","设置")
fun uid()=java.util.UUID.randomUUID().toString()
fun stamp(t:Long)=java.text.SimpleDateFormat("yyyy-MM-dd HH:mm",java.util.Locale.CHINA).format(java.util.Date(t))
fun JSONObject.ids():List<String> {
    val a=optJSONArray("ids")?:return emptyList()
    return List(a.length()){a.getString(it)}
}
@Composable fun input(label:String,s:String,secret:Boolean=false,multi:Boolean=false,set:(String)->Unit){
    var show by remember(LocalMaskEpoch.current) { mutableStateOf(false) }
    LaunchedEffect(show){if(show){delay(10000);show=false}}
    OutlinedTextField(s,set,Modifier.fillMaxWidth(),label={Text(label)},singleLine=!multi,minLines=if(multi)3 else 1,
        shape=RoundedCornerShape(16.dp),visualTransformation=if(secret&&!show)PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(keyboardType=if(secret) KeyboardType.Password else KeyboardType.Text,autoCorrectEnabled=false),
        trailingIcon=if(secret){{EyeButton(show){show=!show}}}else null)
}
@Composable fun action(label:String,click:()->Unit){OutlinedButton(click){Text(label)}}
@Composable fun pill(label:String,selected:Boolean=false,c:Color=MaterialTheme.colorScheme.primary,click:()->Unit){
    Surface(click,shape=RoundedCornerShape(24.dp),color=c.copy(alpha=if(selected) .27f else .10f)){
        Text(label,Modifier.padding(horizontal=14.dp,vertical=10.dp),color=c,fontWeight=if(selected)FontWeight.Bold else FontWeight.Normal)
    }
}
@Composable fun chips(content:@Composable FlowRowScope.()->Unit){
    FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp),content=content)
}
@Composable fun panel(content:@Composable ColumnScope.()->Unit){
    Surface(shape=RoundedCornerShape(22.dp),color=MaterialTheme.colorScheme.surface,modifier=Modifier.fillMaxWidth()){
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp),content=content)
    }
}
@Composable fun App(a:MainActivity){
    var tone by remember{mutableIntStateOf(a.prefs.getInt("tone",0))}
    var mode by remember{mutableIntStateOf(a.prefs.getInt("mode",0))}
    val dark=mode==2 || mode==0 && isSystemInDarkTheme()
    val primary=colors[tone]
    LaunchedEffect(dark){
        androidx.core.view.WindowCompat.getInsetsController(a.window,a.window.decorView).apply{
            isAppearanceLightStatusBars=!dark
            isAppearanceLightNavigationBars=!dark
        }
    }
    MaterialTheme(typography=IsleTypography,colorScheme=if(dark)darkColorScheme(primary=androidx.compose.ui.graphics.lerp(primary,Color.White,.45f),background=Color(0xff101620),surface=Color(0xff1b2431))
        else lightColorScheme(primary=primary,background=Color(0xfff2f6fc),surface=Color.White)){
        Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background){
            Box(Modifier.safeDrawingPadding().imePadding()){
                val db=a.db
                CompositionLocalProvider(LocalMaskEpoch provides a.maskEpoch){
                if(db==null)Gate(a) else Home(a,db,tone,mode){t,m->
                    tone=t;mode=m;a.prefs.edit().putInt("tone",t).putInt("mode",m).apply()
                }
                }
                if(a.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        }
    }
}
@Composable fun Gate(a:MainActivity){
    val create=remember(a.busy){!a.store.exists()}
    var pass by remember{mutableStateOf("")}
    var confirm by remember{mutableStateOf("")}
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(28.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(14.dp)){
        Spacer(Modifier.height(44.dp))
        val blue=MaterialTheme.colorScheme.primary
        Canvas(Modifier.size(106.dp)){
            val w=size.width
            drawCircle(blue.copy(.09f))
            drawOval(blue,androidx.compose.ui.geometry.Offset(.16f*w,.62f*w),androidx.compose.ui.geometry.Size(.68f*w,.16f*w))
            drawCircle(blue,.14f*w,androidx.compose.ui.geometry.Offset(.5f*w,.36f*w),style=androidx.compose.ui.graphics.drawscope.Stroke(.045f*w))
            drawRoundRect(blue,androidx.compose.ui.geometry.Offset(.28f*w,.38f*w),androidx.compose.ui.geometry.Size(.44f*w,.3f*w),androidx.compose.ui.geometry.CornerRadius(.06f*w))
            drawCircle(Color.White,.04f*w,androidx.compose.ui.geometry.Offset(.5f*w,.52f*w))
        }
        Text("密屿",fontSize=42.sp,fontFamily=FontFamily.Serif,letterSpacing=6.sp)
        Text("KEYISLE",letterSpacing=6.sp,color=blue,fontWeight=FontWeight.Light)
        Text("你的密码，你的孤岛。")
        Spacer(Modifier.height(16.dp))
        input(if(create)"创建主密码（至少 8 位）" else "主密码",pass,true){pass=it}
        if(create){
            input("确认主密码",confirm,true){confirm=it}
            Text("请牢记主密码。遗忘后无法找回，未备份的数据可能永久丢失。")
        }
        Button({
            if(create&&(pass.length<8||pass.isBlank()||pass!=confirm))a.message("请检查密码长度和两次输入")
            else a.unlock(pass,create)
        },Modifier.fillMaxWidth().heightIn(min=54.dp),enabled=!a.busy){Text(if(create)"创建保险库" else "解锁")}
        if(!create&&a.bioFile.exists())action("生物识别解锁"){a.biometric(false){}}
    }
}
@Composable fun Home(a:MainActivity,db:JSONObject,tone:Int,mode:Int,appearance:(Int,Int)->Unit){
    var tab by remember{mutableIntStateOf(0)}
    var screen by remember{mutableStateOf("")}
    var selected by remember{mutableStateOf(JSONObject())}
    var filter by remember{mutableStateOf("")}
    var q by remember{mutableStateOf("")}
    var confirm by remember{mutableStateOf<Pair<String,()->Unit>?>(null)}
    var dirty by remember{mutableStateOf(false)}
    fun go(s:String,row:JSONObject=JSONObject()){
        dirty=false
        if(s=="编辑账号" && row.has("id"))a.used(row)
        screen=s;selected=row
    }
    fun back(){if(screen=="编辑账号" && dirty || screen=="批量添加") confirm="放弃未保存的修改？" to {go("")} else go("")}
    fun save(table:String,item:JSONObject,remove:Boolean=false){
        val next=db.copyJson()
        next.updateRow(table,item,remove)
        if(remove&&table=="tags"){
            for(t in listOf("accounts","templates"))next.rows(t).forEach{it.put("ids",JSONArray(it.ids()-item.str("id")))}
            if(filter==item.str("id"))filter=""
        }
        a.save(next){if(screen!="回收站")go("")}
    }
    BackHandler { if(screen.isEmpty())a.lock() else back() }
    val tags=db.rows("tags")
    val accounts=db.rows("accounts")
    val active=accounts.filter{it.optLong("deleted")==0L}
    val groups=remember(db){autoGroups(active.map{it.str("id") to it.str("name")})}
    val smart=groups.firstOrNull{filter=="auto:"+it.title}
    LaunchedEffect(filter,smart){if(filter.startsWith("auto:") && smart==null)filter=""}
    val templates=db.rows("templates")
    val main=screen.isEmpty()
    Scaffold(bottomBar={if(main)NavigationBar(containerColor=MaterialTheme.colorScheme.surface){
        pages.forEachIndexed{i,p->NavigationBarItem(tab==i,{tab=i},icon={Glyph(listOf(R.drawable.isle_lock,R.drawable.isle_tag,R.drawable.isle_tool,R.drawable.isle_gear)[i],26)},label={Text(p)},colors=NavigationBarItemDefaults.colors(
            selectedIconColor=MaterialTheme.colorScheme.primary,selectedTextColor=MaterialTheme.colorScheme.primary,
            indicatorColor=Color.Transparent,unselectedIconColor=MaterialTheme.colorScheme.onSurfaceVariant.copy(.75f)))}
    }},floatingActionButton={if(main&&tab<2)FloatingActionButton({go(if(tab==0)"编辑账号" else "编辑标签")},containerColor=MaterialTheme.colorScheme.primary,contentColor=MaterialTheme.colorScheme.onPrimary){Text("＋",fontSize=28.sp)}}){pad->
        key(tab,screen){
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            PageHeader(if(main) pages[tab] else screen,main,tab,{back()},{go("批量添加")},{a.lock()})
            when(if(main)pages[tab] else screen){
                "保险库"->{
                    val index=remember(db){
                        val tagNames=tags.associate{it.str("id") to it.str("name")}
                        // Keep the current card still while revealing a password. Re-rank on list entry.
                        active.asReversed().sortedWith(compareBy(accountOrder){it.rank()}).map{searchEntry(it,tagNames)}
                    }
                    val terms=remember(q){q.trim().split(Regex("\\s+")).filter{it.isNotEmpty()}.distinct()}
                    val matches=remember(index,terms,filter){
                        index.mapNotNull{entry->
                            val x=entry.row
                            if(smart!=null && x.str("id") !in smart.ids)null
                            else if(smart==null && filter!="" && !(filter=="star" && x.optBoolean("star")) && filter !in x.ids())null
                            else matchColumns(entry.columns,terms)?.let{entry.row to it}
                        }.sortedBy{it.second.first}
                    }
                    val focus=androidx.compose.ui.platform.LocalFocusManager.current
                    var typing by remember{mutableStateOf(false)}
                    OutlinedTextField(q,{q=it;typing=true},Modifier.fillMaxWidth().onFocusChanged{typing=it.isFocused},
                        label={Text("搜索名称、账号、标签、备注或字段")},singleLine=true,shape=RoundedCornerShape(16.dp),
                        keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(autoCorrectEnabled=false,imeAction=ImeAction.Search),
                        keyboardActions=androidx.compose.foundation.text.KeyboardActions(onSearch={focus.clearFocus()}),
                        trailingIcon=if(q.isEmpty())null else {{TextButton({q=""}){Text("清空")}}})
                    if(typing && terms.isNotEmpty() && matches.isNotEmpty()){
                        panel{
                            Text("猜你想搜",style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary)
                            matches.take(3).forEach{(item,match)->
                                Row(Modifier.fillMaxWidth().clickable{focus.clearFocus();go("编辑账号",item)}.heightIn(min=44.dp),
                                    verticalAlignment=Alignment.CenterVertically){
                                    Column(Modifier.weight(1f)){
                                        Text(item.str("name"),fontWeight=FontWeight.Medium)
                                        if(item.str("user").isNotBlank())Text(item.str("user"),style=MaterialTheme.typography.bodySmall)
                                    }
                                    Text(match.second,Modifier.widthIn(max=96.dp),style=MaterialTheme.typography.bodySmall)
                                    Glyph(R.drawable.isle_next,16)
                                }
                            }
                        }
                    }
                    chips{
                        pill("全部 ${active.size}",filter==""){filter=""}
                        pill("★ 收藏",filter=="star",Color(0xffb58114)){filter="star"}
                        if(smart!=null)pill(smart.title+"  ×",true,colors[smart.color]){filter=""}
                        tags.forEach{t->pill(t.str("name"),filter==t.str("id"),t.tint()){filter=t.str("id")}}
                    }
                    val hits=matches.map{it.first}
                    if(hits.isEmpty())Text(if(active.isEmpty())"点击右下角 ＋ 添加第一个账号" else "没有匹配的账号")
                    hits.forEach{x->key(x.str("id")){
                        var menu by remember(LocalMaskEpoch.current){mutableStateOf<androidx.compose.ui.unit.IntOffset?>(null)}
                        Box(Modifier.fillMaxWidth()){
                        val open={go("编辑账号",x)}
                        menu?.let{anchor->AccountActions(a,x,anchor,{menu=null},open,{
                            save("accounts",x.copyJson().put("star",!x.optBoolean("star")))
                        },{
                            save("accounts",x.copyJson().put("pinned",!x.optBoolean("pinned")))
                        },{
                            confirm="将「"+x.str("name")+"」移入回收站？30 天后将清除。" to {
                                save("accounts",x.copyJson().put("deleted",System.currentTimeMillis()))
                            }
                        })
                        }
                        AccountPanel(open,{menu=it}){
                        Row(verticalAlignment=Alignment.CenterVertically){
                            Column(Modifier.weight(1f)){
                                if(x.optBoolean("pinned"))Text("置顶",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.primary)
                                Text(x.str("name"),fontSize=20.sp,fontWeight=FontWeight.Bold)
                                if(x.str("user").isNotBlank())Text(x.str("user"))
                            }
                            TextButton({save("accounts",x.copyJson().put("star",!x.optBoolean("star")))}){Text(if(x.optBoolean("star"))"★" else "☆",color=Color(0xffbd8a19),fontSize=24.sp)}
                        }
                        chips{tags.filter{it.str("id") in x.ids()}.forEach{t->pill(t.str("name"),false,t.tint()){filter=t.str("id")}}}
                        SecretLine(x.str("pass")){a.used(x)}
                        chips{if(x.str("user").isNotBlank())action("复制账号"){a.copyAccountField(x,"user")};action("复制密码"){a.copyAccountField(x,"pass")};action("编辑"){go("编辑账号",x)}}
                        }
                        }
                    }}
                }
                "批量添加"->Batch(a,db){tab=0;q="";filter="";go("")}
                "编辑账号"->Editor(a,selected,tags,templates,{dirty=it},{x->
                    go("模板名称",structure(x).put("id",uid()))
                },{
                    confirm="移入回收站？未保存的修改将丢失，30 天后将清除。" to {
                        save("accounts",selected.copyJson().put("deleted",System.currentTimeMillis()))
                    }
                }){x->a.save(db.copyJson().apply{updateRow("accounts",x)}){tab=0;q="";filter="";go("")}}
                "标签"->{
                    panel{
                        Text("智能分类",style=MaterialTheme.typography.titleMedium)
                        Text(if(groups.isEmpty())"添加记录后，将根据名称自动分类" else "按名称自动归类，点击查看对应记录",
                            style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                        chips{
                            groups.forEach{group->
                                pill(group.title+"  "+group.ids.size,smart==group,colors[group.color]){
                                    filter="auto:"+group.title
                                    q=""
                                    tab=0
                                }
                            }
                        }
                    }
                    listOf("平台","分类").forEach{kind->
                    Text("自定义"+kind,fontWeight=FontWeight.Bold)
                    chips{tags.filter{it.str("kind")==kind}.forEach{t->pill(t.str("name")+"  "+active.count{t.str("id") in it.ids()},false,t.tint()){go("编辑标签",t)}}}
                    action("新增$kind"){go("编辑标签",JSONObject().put("kind",kind))}
                }
                }
                "编辑标签","模板名称"->{
                    val tag=screen=="编辑标签"
                    val table=if(tag)"tags" else "templates"
                    var name by remember{mutableStateOf(selected.str("name"))}
                    var kind by remember{mutableStateOf(selected.optString("kind","分类"))}
                    var color by remember{mutableIntStateOf(selected.optInt("color",tags.size%colors.size))}
                    input("名称",name){name=it}
                    if(tag){
                        if(!selected.has("id"))chips{listOf("平台","分类").forEach{pill(it,kind==it){kind=it}}}
                        else Text(kind)
                        chips{colors.forEachIndexed{i,c->pill(if(i==color)"✓" else "●",i==color,c){color=i}}}
                    }
                    Button({
                        if(name.isBlank())a.message("请输入名称")
                        else save(table,selected.copyJson().put("name",name.trim()).put("id",selected.optString("id",uid())).apply{if(tag){put("color",color);put("kind",kind)}})
                    }){Text("保存")}
                    if(selected.has("id")&&db.rows(table).any{it.str("id")==selected.str("id")})action("删除"){confirm="确认删除？已有账号将保留。" to {save(table,selected,true)}}
                }
                "工具"->{
                    action("批量添加"){go("批量添加")}
                    Generator(a,null)
                    action("回收站 · ${accounts.size-active.size}"){go("回收站")}
                    Text("账号模板",fontWeight=FontWeight.Bold)
                    templates.forEach{t->panel{Text(t.str("name"));chips{
                        action("使用模板"){go("编辑账号",structure(t).put("name",""))}
                        action("管理"){go("模板名称",t)}
                    }}}
                }
                "回收站"->accounts.filter{it.optLong("deleted")>0}.forEach{x->panel{
                    Text(x.str("name")+" · 剩余 "+(30-(System.currentTimeMillis()-x.optLong("deleted"))/86400000)+" 天")
                    chips{
                        action("恢复"){save("accounts",x.copyJson().put("deleted",0))}
                        action("永久删除"){confirm="永久删除后无法恢复，继续？" to {save("accounts",x,true)}}
                    }
                }}
                "设置"->Settings(a,db,tone,mode,appearance)
            }
            Spacer(Modifier.height(90.dp))
        }}
    }
    confirm?.let{pair->AlertDialog({confirm=null},text={Text(pair.first)},confirmButton={TextButton({confirm=null;pair.second()}){Text("确认")}},dismissButton={TextButton({confirm=null}){Text("取消")}})}
    a.pending?.let{Backup(a,db,it)}
}
fun JSONObject.tint()=colors[optInt("color").coerceIn(0,4)]














package com.example.keyisle_android

import androidx.compose.runtime.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.*
import androidx.activity.compose.BackHandler
import kotlinx.coroutines.delay
import org.json.*

val colors=listOf(0xff046DAE,0xff007C70,0xff7155AF,0xffAF4068,0xff445E78).map{Color(it)}
val kinds=listOf("普通文本","保密文本","多行文本","保密多行文本","手机号","邮箱","网址","日期")
val pages=listOf("保险库","工具","设置")
fun uid()=java.util.UUID.randomUUID().toString()
fun stamp(t:Long)=java.text.SimpleDateFormat("yyyy-MM-dd HH:mm",java.util.Locale.CHINA).format(java.util.Date(t))
fun JSONObject.ids():List<String> {
    val a=optJSONArray("ids")?:return emptyList()
    return List(a.length()){a.getString(it)}
}
@Composable fun input(label:String,s:String,secret:Boolean=false,multi:Boolean=false,grow:Boolean=false,set:(String)->Unit){
    var show by remember(LocalMaskEpoch.current) { mutableStateOf(false) }
    LaunchedEffect(show){if(show){delay(10000);show=false}}
    OutlinedTextField(s,set,Modifier.fillMaxWidth(),label={Text(tr(label))},singleLine=!multi && !grow,minLines=if(multi && !grow)3 else 1,
        shape=RoundedCornerShape(16.dp),visualTransformation=if(secret&&!show)PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(keyboardType=if(secret && !grow && !multi) KeyboardType.Password else KeyboardType.Text,autoCorrectEnabled=false),
        trailingIcon=if(secret){{EyeButton(show){show=!show}}}else null)
}
@Composable fun action(label:String,click:()->Unit){OutlinedButton(click){Text(tr(label))}}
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
    var tone by remember(a.profile){mutableIntStateOf(a.prefs.getInt("tone",0))}
    var mode by remember{mutableIntStateOf(a.global.getInt("mode",0))}
    val dark=mode==2 || mode==0 && isSystemInDarkTheme()
    val primary=colors[tone]
    LaunchedEffect(dark){
        androidx.core.view.WindowCompat.getInsetsController(a.window,a.window.decorView).apply{
            isAppearanceLightStatusBars=!dark
            isAppearanceLightNavigationBars=!dark
        }
    }
    MaterialTheme(typography=IsleTypography,colorScheme=islePalette(primary,dark)){
        Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background){
            Box(Modifier.safeDrawingPadding().imePadding()){
                val db=a.db
                CompositionLocalProvider(LocalEnglish provides a.english,LocalMaskEpoch provides a.maskEpoch){
                if(db==null)ProfileGate(a) else Home(a,db,tone,mode){t,m->
                    tone=t;mode=m;a.prefs.edit().putInt("tone",t).apply();a.global.edit().putInt("mode",m).apply()
                }
                }
                if(a.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun PageBody(a:MainActivity,vault:Boolean,pad:PaddingValues,content:@Composable ()->Unit){
    val modifier=Modifier.padding(pad).fillMaxSize()
    if(vault){
        androidx.compose.material3.pulltorefresh.PullToRefreshBox(
            isRefreshing=a.refreshingVault,onRefresh=a::reloadVault,modifier=modifier
        ){content()}
    }else Box(modifier){content()}
}

@Composable fun Home(a:MainActivity,db:JSONObject,tone:Int,mode:Int,appearance:(Int,Int)->Unit){
    var tab by remember{mutableIntStateOf(0)}
    var screen by remember{mutableStateOf("")}
    var selected by remember{mutableStateOf(JSONObject())}
    var filter by remember{mutableStateOf("")}
    var q by remember{mutableStateOf("")}
    var confirm by remember{mutableStateOf<Pair<String,()->Unit>?>(null)}
    var dirty by remember{mutableStateOf(false)}
    val vaultScroll=rememberScrollState()
    val expanded=remember{mutableStateMapOf<String,Boolean>()}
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
    val en=LocalEnglish.current
    val tags=db.rows("tags")
    val accounts=db.rows("accounts")
    val active=accounts.filter{it.optLong("deleted")==0L}
    // Keep usage changes out of the current browsing order, including editor round trips.
    val membership=remember(db){active.map{it.str("id") to it.optBoolean("pinned")}.toSet()}
    val positions=remember(tab,a.orderRevision,membership){
        val now=System.currentTimeMillis()
        active.asReversed().sortedWith(compareBy(accountOrder){it.rank(now)})
            .mapIndexed{i,row->row.str("id") to i}.toMap()
    }
    var previousCount by remember{mutableIntStateOf(membership.size)}
    LaunchedEffect(membership.size){
        if(membership.size>previousCount && screen.isEmpty() && tab==0)vaultScroll.scrollTo(0)
        previousCount=membership.size
    }
    val groups=remember(db){autoGroups(active.map{it.str("id") to it.str("name")})}
    val smart=groups.firstOrNull{filter=="auto:"+it.title}
    LaunchedEffect(filter,smart){if(filter.startsWith("auto:") && smart==null)filter=""}
    val templates=db.rows("templates")
    val main=screen.isEmpty()
    Scaffold(topBar={
        Box(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=6.dp)){
            PageHeader(if(main) pages[tab] else screen,main,tab,{back()},{go("批量添加")},{a.lock()})
        }
    },bottomBar={if(main)NavigationBar(containerColor=MaterialTheme.colorScheme.surface){
        pages.forEachIndexed{i,p->NavigationBarItem(tab==i,{tab=i},icon={Glyph(listOf(R.drawable.isle_lock,R.drawable.isle_tool,R.drawable.isle_gear)[i],26)},label={Text(tr(p))},colors=NavigationBarItemDefaults.colors(
            selectedIconColor=MaterialTheme.colorScheme.primary,selectedTextColor=MaterialTheme.colorScheme.primary,
            indicatorColor=MaterialTheme.colorScheme.primaryContainer,unselectedIconColor=MaterialTheme.colorScheme.onSurfaceVariant.copy(.75f)))}
    }},floatingActionButton={if(main&&tab==0)FloatingActionButton({go("编辑账号")},containerColor=MaterialTheme.colorScheme.primary,contentColor=MaterialTheme.colorScheme.onPrimary){Text("＋",fontSize=28.sp)}}){pad->
        key(tab,screen){
        PageBody(a,main && tab==0,pad){
        Column(Modifier.fillMaxSize().verticalScroll(if(main && tab==0)vaultScroll else rememberScrollState()).padding(horizontal=16.dp,vertical=10.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            when(if(main)pages[tab] else screen){
                "保险库"->{
                    val index=remember(db){
                        val tagNames=tags.associate{it.str("id") to it.str("name")}
                        active.asReversed().map{searchEntry(it,tagNames)}
                    }
                    val terms=remember(q){q.trim().split(Regex("\\s+")).filter{it.isNotEmpty()}.distinct()}
                    val matches=remember(index,terms,filter,positions){
                        index.mapNotNull{entry->
                            val x=entry.row
                            if(smart!=null && x.str("id") !in smart.ids)null
                            else if(smart==null && filter!="" && !(filter=="star" && x.optBoolean("star")) && filter !in x.ids())null
                            else matchColumns(entry.columns,terms)?.let{entry.row to it}
                        }.sortedBy{positions.getValue(it.first.str("id"))}
                    }
                    val focus=androidx.compose.ui.platform.LocalFocusManager.current
                    var typing by remember{mutableStateOf(false)}
                    OutlinedTextField(q,{q=it;typing=true},Modifier.fillMaxWidth().onFocusChanged{typing=it.isFocused},
                        label={Text(tr("搜索名称、账号、标签、备注或字段"))},singleLine=true,shape=RoundedCornerShape(16.dp),
                        keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(autoCorrectEnabled=false,imeAction=ImeAction.Search),
                        keyboardActions=androidx.compose.foundation.text.KeyboardActions(onSearch={focus.clearFocus()}),
                        trailingIcon=if(q.isEmpty())null else {{TextButton({q=""}){Text(tr("清空"))}}})
                    if(typing && terms.isNotEmpty() && matches.isNotEmpty()){
                        panel{
                            Text(tr("猜你想搜"),style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary)
                            matches.take(3).forEach{(item,match)->
                                Row(Modifier.fillMaxWidth().clickable{focus.clearFocus();go("编辑账号",item)}.heightIn(min=44.dp),
                                    verticalAlignment=Alignment.CenterVertically){
                                    Column(Modifier.weight(1f)){
                                        Text(item.str("name"),fontWeight=FontWeight.Medium)
                                        if(item.str("user").isNotBlank())Text(item.str("user"),style=MaterialTheme.typography.bodySmall)
                                    }
                                    Text(if(en)match.second.split("、").joinToString(", "){translate(it,true)} else match.second,Modifier.widthIn(max=96.dp),style=MaterialTheme.typography.bodySmall)
                                    Glyph(R.drawable.isle_next,16)
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        pill(tr("全部")+" ${active.size}",filter==""){filter=""}
                        pill(tr("★ 收藏"),filter=="star",Color(0xffb58114)){filter="star"}
                        groups.forEach{group->
                            val id="auto:"+group.title
                            pill(tr(group.title)+"  "+group.ids.size,filter==id,colors[group.color]){
                                filter=if(filter==id)"" else id
                            }
                        }
                        tags.forEach{t->
                            val id=t.str("id")
                            pill(t.str("name"),filter==id,t.tint()){filter=if(filter==id)"" else id}
                        }
                    }
                    val hits=matches.map{it.first}
                    if(hits.isEmpty())Text(tr(if(active.isEmpty())"点击右下角 ＋ 添加第一个账号" else "没有匹配的账号"))
                    hits.groupBy{it.str("name").trim().lowercase()}.forEach{(name,items)->
                        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface,RoundedCornerShape(20.dp))){
                            val grouped=items.size>1
                            val openGroup=!grouped || terms.isNotEmpty() || expanded[name]==true
                            if(grouped){
                                Box(Modifier.clickable(enabled=terms.isEmpty()){expanded[name]=!openGroup}){
                                    Row(Modifier.fillMaxWidth().padding(16.dp),verticalAlignment=Alignment.CenterVertically,
                                        horizontalArrangement=Arrangement.spacedBy(10.dp)){
                                        Box(Modifier.rotate(if(openGroup)90f else 0f)){Glyph(R.drawable.isle_next,16)}
                                        Text(items.first().str("name"),Modifier.weight(1f),style=MaterialTheme.typography.titleMedium)
                                        if(items.any{it.optBoolean("pinned")})Text(if(en)"Pinned" else "置顶")
                                        Text(if(en)"${items.size} entries" else "${items.size} 个账号",color=MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                            if(openGroup)items.forEach{x->key(x.str("id")){
                                    if(grouped)HorizontalDivider(Modifier.padding(horizontal=16.dp),color=MaterialTheme.colorScheme.outlineVariant)
                                    var menu by remember(LocalMaskEpoch.current){mutableStateOf<androidx.compose.ui.unit.IntOffset?>(null)}
                                    Box(Modifier.fillMaxWidth()){
                                    val open={go("编辑账号",x)}
                                    menu?.let{anchor->AccountActions(a,x,anchor,{menu=null},open,{
                                        save("accounts",x.copyJson().put("star",!x.optBoolean("star")))
                                    },{
                                        save("accounts",x.copyJson().put("pinned",!x.optBoolean("pinned")))
                                    },{
                                        confirm=(if(en)"Move "+x.str("name")+" to trash for 30 days?" else "将「"+x.str("name")+"」移入回收站？30 天后将清除。") to {
                                            save("accounts",x.copyJson().put("deleted",System.currentTimeMillis()))
                                        }
                                    })
                                    }
                                    @Composable fun FavoriteButton(){
                                        val starred=x.optBoolean("star")
                                        val label=tr(if(starred)"取消收藏" else "添加收藏")
                                        IconButton({save("accounts",x.copyJson().put("star",!starred))},
                                            cardActionSize.semantics{contentDescription=label},enabled=!a.busy){
                                            Text(if(starred)"★" else "☆",color=Color(0xffbd8a19),fontSize=if(grouped)20.sp else 24.sp)
                                        }
                                    }
                                    AccountPanel(open,{menu=it},grouped){
                                    if(!grouped)Row(verticalAlignment=Alignment.CenterVertically){
                                        Column(Modifier.weight(1f)){
                                            if(x.optBoolean("pinned"))Text(if(en)"Pinned" else "置顶",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.primary)
                                            Text(x.str("name"),fontSize=18.sp,fontWeight=FontWeight.SemiBold)
                                        }
                                        FavoriteButton()
                                    }
                                    if(x.str("user").isNotBlank())Row(verticalAlignment=Alignment.CenterVertically){
                                        Text(x.str("user"),Modifier.weight(1f),style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                        CopyButton("复制账号"){a.copyAccountField(x,"user")}
                                        if(grouped)FavoriteButton() else Spacer(Modifier.width(48.dp))
                                    }
                                    Row(verticalAlignment=Alignment.CenterVertically){
                                        if(grouped && x.str("user").isBlank())FavoriteButton()
                                        SecretLine(x.str("pass"),onCopy={a.copyAccountField(x,"pass")}){a.used(x)}
                                    }
                                    if(!grouped && x.ids().isNotEmpty())chips{tags.filter{it.str("id") in x.ids()}.forEach{t->pill(t.str("name"),false,t.tint()){filter=t.str("id")}}}
                                    }
                                    }
                                }}
                        }
                    }
                }
                "批量添加"->Batch(a,db){tab=0;q="";filter="";go("")}
                "编辑账号"->Editor(a,selected,tags,templates,{dirty=it},{x->
                    go("模板名称",structure(x).put("id",uid()))
                },{
                    confirm="移入回收站？未保存的修改将丢失，30 天后将清除。" to {
                        save("accounts",selected.copyJson().put("deleted",System.currentTimeMillis()))
                    }
                }){x->a.save(db.copyJson().apply{updateRow("accounts",x)}){if(!selected.has("id")){tab=0;q="";filter="";expanded[x.str("name").trim().lowercase()]=true};go("")}}
                "编辑标签","模板名称"->{
                    val tag=screen=="编辑标签"
                    val table=if(tag)"tags" else "templates"
                    var name by remember{mutableStateOf(selected.str("name"))}
                    val kind=selected.optString("kind","分类")
                    var color by remember{mutableIntStateOf(selected.optInt("color",tags.size%colors.size))}
                    input("名称",name){name=it}
                    if(tag){
                        chips{colors.forEachIndexed{i,c->pill(if(i==color)"✓" else "●",i==color,c){color=i}}}
                    }
                    Button({
                        if(name.isBlank())a.message("请输入名称")
                        else save(table,selected.copyJson().put("name",name.trim()).put("id",selected.optString("id",uid())).apply{if(tag){put("color",color);put("kind",kind)}})
                    }){Text(tr("保存"))}
                    if(selected.has("id")&&db.rows(table).any{it.str("id")==selected.str("id")})action("删除"){confirm="确认删除？已有账号将保留。" to {save(table,selected,true)}}
                }
                "工具"->{
                    panel{
                        Text(tr("自定义标签"),style=MaterialTheme.typography.titleMedium)
                        chips{
                            tags.forEach{t->pill(t.str("name"),false,t.tint()){go("编辑标签",t)}}
                            action("新增标签"){go("编辑标签")}
                        }
                    }
                    action("批量添加"){go("批量添加")}
                    Generator(a,null)
                    action(tr("回收站")+" · ${accounts.size-active.size}"){go("回收站")}
                    Text(tr("账号模板"),fontWeight=FontWeight.Bold)
                    templates.forEach{t->panel{Text(t.str("name"));chips{
                        action("使用模板"){go("编辑账号",structure(t).put("name",""))}
                        action("管理"){go("模板名称",t)}
                    }}}
                }
                "回收站"->accounts.filter{it.optLong("deleted")>0}.forEach{x->panel{
                    Text(x.str("name")+(if(en)" · " else " · 剩余 ")+(30-(System.currentTimeMillis()-x.optLong("deleted"))/86400000)+(if(en)" days left" else " 天"))
                    chips{
                        action("恢复"){save("accounts",x.copyJson().put("deleted",0))}
                        action("永久删除"){confirm="永久删除后无法恢复，继续？" to {save("accounts",x,true)}}
                    }
                }}
                "设置"->Settings(a,db,tone,mode,appearance)
            }
            Spacer(Modifier.height(90.dp))
        }}}
    }
    confirm?.let{pair->AlertDialog({confirm=null},text={Text(tr(pair.first))},confirmButton={TextButton({confirm=null;pair.second()}){Text(tr("确认"))}},dismissButton={TextButton({confirm=null}){Text(tr("取消"))}})}
    a.pending?.let{Backup(a,db,it)}
}
fun JSONObject.tint()=colors[optInt("color").coerceIn(0,4)]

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

import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup

@Composable fun Glyph(id:Int,size:Int=22){
    Icon(painterResource(id),null,Modifier.size(size.dp))
}

@Composable private fun Section(title:String,content:@Composable ColumnScope.()->Unit){
    Text(title,Modifier.padding(start=4.dp,top=4.dp),fontSize=14.sp,
        fontWeight=FontWeight.Medium,color=MaterialTheme.colorScheme.onSurfaceVariant)
    Surface(Modifier.fillMaxWidth(),shape=RoundedCornerShape(20.dp)){
        Column(content=content)
    }
}

@Composable private fun SettingRow(icon:Int,title:String,detail:String="",checked:Boolean?=null,click:()->Unit){
    val en=LocalEnglish.current
    val theme=MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clickable(onClick=click)
        .semantics { if(checked!=null) stateDescription=translate(if(checked)"已开启" else "已关闭",en) }
        .heightIn(min=60.dp).padding(horizontal=16.dp,vertical=8.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
        CompositionLocalProvider(LocalContentColor provides theme.primary){Glyph(icon)}
        Column(Modifier.weight(1f)){
            Text(tr(title),fontSize=16.sp)
            if(detail.isNotEmpty())Text(tr(detail),fontSize=12.sp,lineHeight=18.sp,color=theme.onSurfaceVariant)
        }
        if(checked!=null)Switch(checked,null,colors=SwitchDefaults.colors(checkedTrackColor=theme.primary))
        else CompositionLocalProvider(LocalContentColor provides theme.onSurfaceVariant.copy(.55f)){Glyph(R.drawable.isle_next,18)}
    }
}
@Composable private fun DividerInset(){
    HorizontalDivider(Modifier.padding(start=50.dp),color=MaterialTheme.colorScheme.outlineVariant.copy(.45f))
}

@Composable fun Settings(a:MainActivity,db:JSONObject,tone:Int,mode:Int,appearance:(Int,Int)->Unit){
    var bio by remember{mutableStateOf(a.bioFile.exists())}
    var dialog by remember{mutableStateOf("")}

    val hasPassword=remember(a.profile){!a.store.direct()}
    val t:(String,String)->String={zh,en->if(a.english)en else zh}
    Section(a.nickname(a.profile)){
        SettingRow(R.drawable.isle_next,t("切换用户","Switch user")){a.lock()}
        SettingRow(R.drawable.isle_gear,t("语言","Language"),t("简体中文","English")){dialog="language"}
    }
    if(dialog=="language")AlertDialog({dialog=""},title={Text(t("语言","Language"))},text={
        Column{
            TextButton({dialog="";a.language(false)}){Text("简体中文")}
            TextButton({dialog="";a.language(true)}){Text("English")}
        }
    },confirmButton={TextButton({dialog=""}){Text(t("取消","Cancel"))}})
    Section(tr("安全与隐私")){
        SettingRow(R.drawable.isle_lock,t("主密码保护","Master password"),checked=hasPassword){dialog=if(hasPassword)"关闭主密码" else "设置主密码"}
        DividerInset()
        if(hasPassword){
        SettingRow(R.drawable.isle_finger,"生物识别",checked=bio){
            if(bio){a.disableBio();bio=false}else a.biometric(true){bio=true}
        }
        DividerInset()
        SettingRow(R.drawable.isle_key,"修改主密码"){dialog="修改主密码"}
        DividerInset()
        }
        SettingRow(R.drawable.isle_clock,"闲置自动锁定",durationLabel(a.idleSeconds)){dialog="闲置自动锁定"}
        DividerInset()
        SettingRow(R.drawable.isle_clock,"后台自动锁定",durationLabel(a.backgroundSeconds)){dialog="后台自动锁定"}
        DividerInset()
        SettingRow(R.drawable.isle_lock,"立即锁定"){a.lock()}
    }
    Section(tr("数据管理")){
        val last=a.prefs.getLong("backup",0)
        SettingRow(R.drawable.isle_file,"备份与恢复",if(last==0L)"尚未备份" else tr("上次备份 ")+stamp(last)){
            dialog="备份与恢复"
        }
    }
    Section(tr("外观")){
        Row(Modifier.padding(start=16.dp,top=16.dp),verticalAlignment=Alignment.CenterVertically){
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.primary){
                Glyph(R.drawable.isle_moon)
            }
            Spacer(Modifier.width(12.dp))
            Text(tr("显示模式"),fontSize=16.sp)
        }
        val scheme=MaterialTheme.colorScheme
        Row(Modifier.fillMaxWidth().padding(12.dp)
            .background(scheme.primary.copy(alpha=.08f),RoundedCornerShape(16.dp))
            .padding(4.dp).selectableGroup(),verticalAlignment=Alignment.CenterVertically){
            listOf("跟随系统","浅色","深色").forEachIndexed{i,label->
                val selected=i==mode
                val shape=RoundedCornerShape(12.dp)
                Box(Modifier.weight(if(i==0)1.4f else 1f)
                    .background(if(selected)scheme.primary else Color.Transparent,shape)
                    .selectable(selected,role=Role.RadioButton){appearance(tone,i)}
                    .heightIn(min=48.dp).padding(vertical=6.dp),contentAlignment=Alignment.Center){
                    Text(tr(label),color=if(selected)scheme.onPrimary else scheme.onSurface,
                        style=MaterialTheme.typography.labelLarge,
                        textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
        }
        DividerInset()
        Text(tr("主题颜色"),Modifier.padding(start=16.dp,top=14.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal=8.dp,vertical=8.dp),horizontalArrangement=Arrangement.SpaceEvenly){
            val labels=listOf("海洋蓝","青绿","紫","玫红","深灰蓝").map{tr(it)}
            colors.forEachIndexed{i,c->
                Box(Modifier.weight(1f).height(48.dp).selectable(i==tone,role=Role.RadioButton){appearance(i,mode)}
                    .semantics{contentDescription=labels[i]},contentAlignment=Alignment.Center){
                    Box(Modifier.size(32.dp).background(c,androidx.compose.foundation.shape.CircleShape),contentAlignment=Alignment.Center){
                        if(i==tone)CompositionLocalProvider(LocalContentColor provides Color.White){Glyph(R.drawable.isle_tick,20)}
                    }
                }
            }
        }
    }
    Text(tr("密屿  ·  V1.0.4"),Modifier.fillMaxWidth(),textAlign=androidx.compose.ui.text.style.TextAlign.Center,
        color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=13.sp)
    if(dialog.endsWith("自动锁定")){
        val background=dialog=="后台自动锁定"
        TimeoutDialog(dialog,background,if(background)a.backgroundSeconds else a.idleSeconds,{dialog=""}){
            a.setTimeout(background,it)
            dialog=""
        }
    }
    if(dialog=="备份与恢复"){
        AlertDialog({dialog=""},title={Text(tr(dialog))},text={
            Column{
                Text(tr("选择本地文件后，请输入独立备份密码。若已自动锁定，请先解锁。"))
                TextButton({dialog="";a.pick(true)}){Text(tr("导出加密备份"))}
                TextButton({dialog="";a.pick(false)}){Text(tr("恢复备份"))}
            }
        },confirmButton={TextButton({dialog=""}){Text(tr("关闭"))}})
    }
    if(dialog in listOf("修改主密码","关闭主密码","设置主密码")){
        var old by remember{mutableStateOf("")}
        var p by remember{mutableStateOf("")}
        var again by remember{mutableStateOf("")}
        AlertDialog({dialog=""},title={Text(tr(dialog))},text={
            Column(Modifier.verticalScroll(rememberScrollState())){
                if(hasPassword)input("原密码",old,true){old=it}
                if(dialog=="关闭主密码")Text(t("关闭后任何能操作此设备的人都可以直接进入，生物识别将停用。","Anyone using the device will have access. Biometrics will be disabled.")) else {
                input("新密码（至少 8 位）",p,true){p=it}
                input("确认新密码",again,true){again=it}
                }
            }
        },confirmButton={TextButton({
            if(dialog!="关闭主密码" && (p.length<8||p.isBlank()||p!=again||p==old))a.message("请检查新密码")
            else a.save(db,if(hasPassword)old else "",p){a.disableBio();a.lock()}
        },enabled=!a.busy){Text(tr("确认并锁定"))}},dismissButton={TextButton({dialog=""}){Text(tr("取消"))}})
    }
}
@Composable fun Backup(a:MainActivity,db:JSONObject,uri:android.net.Uri){
    var pass by remember{mutableStateOf("")}
    var again by remember{mutableStateOf("")}
    var restored by remember{mutableStateOf<RestorePlan?>(null)}
    val out=a.exporting
    restored?.let{RestorePreview(a,it);return}
    AlertDialog({if(!a.busy)a.pending=null},title={Text(tr(if(out)"导出加密备份" else "恢复备份"))},text={
        Column{

                input("备份密码",pass,true){pass=it}
                if(out)input("确认密码（至少 8 位）",again,true){again=it}

        }
    },confirmButton={TextButton({
        val password=pass
        val magic="KIB1".toByteArray()

        if(out){
            if(password!=again||password.length<8||password.isBlank())a.message("请检查备份密码")
            else a.work("导出失败",{
                val bytes=magic+Crypto.wrap(password,db.toString().toByteArray())
                require(bytes.size<=16777216)
                requireNotNull(a.contentResolver.openOutputStream(uri,"wt")).use{it.write(bytes)}
            }){a.prefs.edit().putLong("backup",System.currentTimeMillis()).apply();a.pending=null;a.message("备份成功")}
        } else a.work("密码错误、备份损坏或版本不支持",{
            val bytes=requireNotNull(a.contentResolver.openInputStream(uri)).use{it.readNBytes(16777217)}
            require(bytes.size<=16777216 && bytes.copyOf(4).contentEquals(magic))
            RestorePlan(db,parseVault(Crypto.unwrap(password,bytes.copyOfRange(4,bytes.size))))
        }){pass="";restored=it}
    },enabled=!a.busy){Text(tr(if(out)"导出" else "验证并对比"))}},dismissButton={TextButton({a.pending=null},enabled=!a.busy){Text(tr("取消"))}})
}



@Composable private fun durationLabel(seconds:Int)=when {
    LocalEnglish.current -> when {seconds<0->"Never";seconds==0->"Immediately";seconds%3600==0->"${seconds/3600} h";seconds%60==0->"${seconds/60} min";else->"$seconds s"}
    seconds<0 -> "不自动锁定"
    seconds==0 -> "立即"
    seconds%3600==0 -> "${seconds/3600} 小时"
    seconds%60==0 -> "${seconds/60} 分钟"
    else -> "$seconds 秒"
}

@Composable private fun TimeoutDialog(title:String,background:Boolean,current:Int,dismiss:()->Unit,save:(Int)->Unit){
    val presets=listOfNotNull(if(background)0 else null,30,60,300,900,1800,3600,-1)
    var choice by remember{mutableIntStateOf(if(current in presets) current else -2)}
    var minutes by remember{mutableStateOf(current>0 && current%60==0)}
    var amount by remember{mutableStateOf(if(current<=0)"" else (if(minutes)current/60 else current).toString())}
    val seconds=if(choice == -2) (amount.toIntOrNull()?:0)*(if(minutes)60 else 1) else choice
    AlertDialog(onDismissRequest=dismiss,title={Text(tr(title))},text={
        Column(Modifier.verticalScroll(rememberScrollState())){
            (presets + -2).forEach{n->
                Row(Modifier.fillMaxWidth().selectable(choice==n,role=Role.RadioButton){choice=n}
                    .heightIn(min=48.dp),verticalAlignment=Alignment.CenterVertically){
                    RadioButton(choice==n,null)
                    Spacer(Modifier.width(14.dp))
                    Text(if(n == -2)tr("自定义") else durationLabel(n))
                }
            }
            if(choice == -2){
                OutlinedTextField(amount,{if(it.length<=5 && it.all{c->c in '0'..'9'})amount=it},
                    label={Text(tr("时长（最多 24 小时）"))},singleLine=true,
                    keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(keyboardType=KeyboardType.Number),
                    isError=amount.isNotEmpty() && seconds !in 1..86400)
                Row{
                    FilterChip(minutes,{minutes=true},{Text(tr("分钟"))})
                    Spacer(Modifier.width(8.dp))
                    FilterChip(!minutes,{minutes=false},{Text(tr("秒"))})
                }
            }
            if(choice == -1)Text(if(LocalEnglish.current)"The vault will remain open. Remember to lock it manually." else "关闭后，${if(background)"切到后台" else "前台闲置"}时保险库将保持解锁。请记得手动锁定。",color=MaterialTheme.colorScheme.error)
        }
    },confirmButton={TextButton({save(seconds)},enabled=choice != -2 || seconds in 1..86400){Text(tr("确定"))}},
        dismissButton={TextButton(dismiss){Text(tr("取消"))}})
}

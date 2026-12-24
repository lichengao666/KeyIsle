package com.example.keyisle_android

import androidx.compose.runtime.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import androidx.activity.compose.BackHandler


@Composable fun ProfileGate(a:MainActivity){
    var editing by remember(a.maskEpoch){mutableStateOf<String?>(null)}
    val id=a.profile
    var password by remember(id,a.maskEpoch){mutableStateOf("")}
    val t:(String,String)->String={zh,en->if(a.english)en else zh}
    BackHandler(id.isNotEmpty() || editing!=null){
        if(!a.busy){editing=null;a.lock()}
    }
    if(editing!=null){
        ProfileForm(a,editing!!){editing=null}
        return
    }
    Column(Modifier.fillMaxSize().padding(horizontal=24.dp)){
        Row(Modifier.fillMaxWidth()){
            if(id.isNotEmpty())TextButton({a.lock()},enabled=!a.busy){Text(t("返回","Back"))}
            Spacer(Modifier.weight(1f))
            TextButton({a.language(!a.english)}){Text(t("English","简体中文"))}
        }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical=12.dp),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)){
        IsleLogo(82)
        Text(t("密屿","KeyIsle"),fontSize=34.sp,fontFamily=FontFamily.Serif)
        Text(t("你的密码，你的孤岛。","Your passwords. Your island."),color=MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        if(id.isNotEmpty()){
            if(a.creating)return@Column
            Text(a.nickname(id),style=MaterialTheme.typography.titleLarge)
            val direct=remember(id){runCatching{a.store.direct()}.getOrDefault(false)}
            if(!direct)input("主密码",password,true){password=it}
            Button({a.unlock(password,false)},Modifier.fillMaxWidth(),enabled=!a.busy){
                Text(if(direct)t("进入","Open") else t("解锁","Unlock"))
            }
            if(!direct && a.bioFile.exists())action("生物识别解锁"){a.biometric(false){}}
        }else{
            Text(t("选择用户","Choose a user")+"  "+a.people.size+"/5",Modifier.fillMaxWidth(),style=MaterialTheme.typography.titleMedium)
            a.people.forEach{user->key(user){
                val direct=remember(a.busy){runCatching{a.vault(user).direct()}.getOrDefault(false)}
                val name=a.nickname(user)
                val tint=colors[a.options(user).getInt("avatar",0)]
                Surface(shape=RoundedCornerShape(18.dp)){
                    Row(Modifier.fillMaxWidth().padding(8.dp),verticalAlignment=Alignment.CenterVertically){
                        Row(Modifier.weight(1f).clickable(enabled=!a.busy){
                            a.select(user)
                            if(direct)a.unlock("",false)
                        }.padding(6.dp),verticalAlignment=Alignment.CenterVertically){
                            Box(Modifier.size(42.dp).background(tint,androidx.compose.foundation.shape.CircleShape),contentAlignment=Alignment.Center){
                                Text(name.take(name.offsetByCodePoints(0,1)),color=Color.White,fontSize=20.sp)
                            }
                            Column(Modifier.weight(1f).padding(start=10.dp)){
                                Text(name,fontWeight=FontWeight.SemiBold)
                                Text(if(direct)t("直接进入","No password") else t("密码保护","Protected"),style=MaterialTheme.typography.bodySmall)
                            }
                            Glyph(R.drawable.isle_next,16)
                        }
                        TextButton({editing=user},enabled=!a.busy){Text(t("管理","Manage"))}
                    }
                }
            }}
            Button({editing=""},Modifier.fillMaxWidth(),enabled=!a.busy && a.people.size<5){
                Text(if(a.people.size>=5)t("已达 5 个用户上限","5-user limit reached") else t("＋ 添加用户","＋ Add user"))
            }
        }
    }
    }
}

@Composable private fun ProfileForm(a:MainActivity,id:String,close:()->Unit){
    val create=id.isEmpty()
    val t:(String,String)->String={zh,en->if(a.english)en else zh}
    var name by remember{mutableStateOf(if(create)"" else a.nickname(id))}
    var color by remember{mutableIntStateOf(if(create)a.people.size%5 else a.options(id).getInt("avatar",0))}
    var protect by remember{mutableStateOf(create || !runCatching{a.vault(id).direct()}.getOrDefault(false))}
    var p by remember{mutableStateOf("")}
    var again by remember{mutableStateOf("")}
    var deleting by remember{mutableStateOf(false)}
    Column(Modifier.fillMaxSize().padding(horizontal=18.dp)){
        Row(verticalAlignment=Alignment.CenterVertically){
            TextButton(close,enabled=!a.busy){Text(t("返回","Back"))}
            Text(if(create)t("创建用户","Create user") else t("管理用户","Manage user"),style=MaterialTheme.typography.titleLarge)
        }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical=14.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
        input(t("用户名","User name"),name){name=it}
        Text(t("头像颜色","Avatar color"))
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){
            colors.forEachIndexed{i,c->Surface({color=i},Modifier.size(44.dp),shape=androidx.compose.foundation.shape.CircleShape,color=c){
                Box(contentAlignment=Alignment.Center){if(i==color)Text("✓",color=Color.White)}
            }}
        }
        if(create)Row(verticalAlignment=Alignment.CenterVertically){
            Text(t("主密码保护","Master password"),Modifier.weight(1f))
            Switch(protect,{protect=it;p="";again=""})
        }
        if(protect){
            input("主密码",p,true){p=it}
            if(create){
                input("确认主密码",again,true){again=it}
                Text(t("至少 8 位。请牢记密码，遗忘后无法找回。","At least 8 characters. Lost passwords cannot be recovered."))
            }
        }else Text(t("任何能操作此设备的人都可以进入此保险库。","Anyone using this device can open this vault."),color=MaterialTheme.colorScheme.error)
        Button({
            if(!create)a.manage(id,p,false,name,color,close)
            else if(protect && (p.isBlank()||p.length<8||p!=again))a.message("请检查密码长度和两次输入")
            else {a.create(name,color,if(protect)p else "");if(a.creating)close()}
        },Modifier.fillMaxWidth(),enabled=!a.busy){Text(if(create)t("创建保险库","Create vault") else t("保存","Save"))}
        if(!create)TextButton({deleting=true},enabled=!a.busy){Text(t("删除用户","Delete user"),color=MaterialTheme.colorScheme.error)}
    }
    }
    if(deleting)AlertDialog({deleting=false},title={Text(a.nickname(id))},text={
        Text(t("将永久删除此用户的全部本地数据，无法撤销。请先确认已有可用备份。","Permanently delete this user's local vault? Check your backup first. This cannot be undone."))
    },confirmButton={TextButton({deleting=false;a.manage(id,p,true,name,color,close)}){Text(t("确认删除","Delete permanently"))}},
        dismissButton={TextButton({deleting=false}){Text(t("取消","Cancel"))}})
}

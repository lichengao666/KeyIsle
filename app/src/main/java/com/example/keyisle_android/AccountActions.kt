package com.example.keyisle_android

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.round
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONObject

// Independent of the vault timeout, including when background locking is disabled.
internal val LocalMaskEpoch=compositionLocalOf{0}

internal val cardActionSize = Modifier.size(width=48.dp,height=26.dp)

@Composable internal fun EyeButton(visible:Boolean,modifier:Modifier=Modifier,toggle:()->Unit){
    IconButton(toggle,modifier){
        Icon(painterResource(if(visible) R.drawable.isle_eye_open else R.drawable.isle_eye_closed),
            tr(if(visible)"隐藏密码" else "显示密码"),
            tint=if(visible)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable internal fun CopyButton(label:String,copy:()->Unit){
    IconButton(copy,cardActionSize){
        Icon(painterResource(R.drawable.isle_copy),tr(label),tint=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable internal fun SecretLine(secret:String,onCopy:(()->Unit)?=null,onReveal:()->Unit={}){
    var visible by remember(LocalMaskEpoch.current,secret){mutableStateOf(false)}
    LaunchedEffect(visible,secret){
        if(visible){ delay(10000);visible=false }
    }
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        Text(if(visible)secret else "••••••••",Modifier.weight(1f),
            color=MaterialTheme.colorScheme.onSurface,
            fontFamily=if(visible)FontFamily.Monospace else FontFamily.SansSerif,
            letterSpacing=if(visible)0.sp else 2.sp)
        if(onCopy!=null)CopyButton("复制密码",onCopy)
        EyeButton(visible,if(onCopy!=null)cardActionSize else Modifier){visible=!visible;if(visible)onReveal()}
    }
}

@Composable internal fun AccountPanel(open:()->Unit,menu:(IntOffset)->Unit,grouped:Boolean=false,content:@Composable ColumnScope.()->Unit){
    var press by remember{mutableStateOf(IntOffset.Zero)}
    val shape=RoundedCornerShape(22.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surface)
        .pointerInput(Unit){
            // Observe the down event without consuming child button clicks or scroll gestures.
            awaitEachGesture {
                press=awaitFirstDown(requireUnconsumed=false,pass=PointerEventPass.Initial).position.round()
            }
        }
        .combinedClickable(onClickLabel=tr("编辑账号"),onLongClickLabel=tr("更多操作"),onLongClick={menu(press)},onClick=open)
        .padding(start=if(grouped)32.dp else 16.dp,end=6.dp,top=6.dp,bottom=4.dp),content=content)
}

@Composable internal fun AccountActions(a:MainActivity,item:JSONObject,anchor:IntOffset,dismiss:()->Unit,
    edit:()->Unit,favorite:()->Unit,pin:()->Unit,remove:()->Unit){
    Box(Modifier.offset{anchor}.size(1.dp)){
        DropdownMenu(
            expanded=true,onDismissRequest=dismiss,
            modifier=Modifier.width(148.dp),
            shape=RoundedCornerShape(12.dp),
            containerColor=MaterialTheme.colorScheme.surface,
            shadowElevation=8.dp
        ){
            @Composable fun option(label:String,action:()->Unit){
                DropdownMenuItem(
                    text={Text(tr(label),fontSize=15.sp,color=if(label=="删除")MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)},
                    onClick={dismiss();action()},
                    contentPadding=PaddingValues(horizontal=20.dp)
                )
            }
            if(item.str("user").isNotBlank())option("复制账号"){a.copyAccountField(item,"user")}
            option("复制密码"){a.copyAccountField(item,"pass")}

            option("编辑账号",edit)
            option(if(item.optBoolean("star"))"取消收藏" else "添加收藏",favorite)
            option(if(item.optBoolean("pinned"))"取消置顶" else "置顶",pin)
            option("删除",remove)
        }
    }
}

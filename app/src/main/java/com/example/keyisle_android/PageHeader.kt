package com.example.keyisle_android

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*

private fun type(size:Int,height:Int,weight:FontWeight,spacing:Float)=TextStyle(
    fontFamily=FontFamily.SansSerif,fontWeight=weight,fontSize=size.sp,
    lineHeight=height.sp,letterSpacing=spacing.sp
)

internal val IsleTypography=Typography(
    titleLarge=type(21,30,FontWeight.SemiBold,.6f),
    titleMedium=type(17,25,FontWeight.Medium,.25f),
    bodyLarge=type(16,24,FontWeight.Normal,.15f),
    bodyMedium=type(14,22,FontWeight.Normal,.15f),
    bodySmall=type(13,20,FontWeight.Normal,.1f),
    labelLarge=type(14,20,FontWeight.Medium,.3f),
    labelMedium=type(12,18,FontWeight.Medium,.2f),
    labelSmall=type(11,16,FontWeight.Medium,.2f)
)

@Composable
internal fun PageHeader(
    title:String,main:Boolean,tab:Int,back:()->Unit,batch:()->Unit,lock:()->Unit
){
    val scheme=MaterialTheme.colorScheme
    val ink=if(scheme.background.luminance()<.5f)
        androidx.compose.ui.graphics.Color(0xffedf4ff) else androidx.compose.ui.graphics.Color(0xff152842)
    BoxWithConstraints(Modifier.fillMaxWidth().heightIn(min=52.dp)){
        val scale=LocalDensity.current.fontScale
        val side=if(LocalEnglish.current)86.dp*scale else if(main) 76.dp*scale else 36.dp+32.dp*scale
        val stacked=maxWidth < side*2 + (if(LocalEnglish.current)tr(title).length*12+8 else title.length*22+8).dp*scale
        val hideActions=main && pages[tab]=="设置"
        @Composable fun heading(modifier:Modifier){
            Text(tr(title),modifier,textAlign=TextAlign.Center,color=ink,style=MaterialTheme.typography.titleLarge)
        }
        @Composable fun actions(){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                if(!main){
                    TextButton(back,contentPadding=PaddingValues(horizontal=4.dp),modifier=Modifier.heightIn(min=48.dp)){
                        Box(Modifier.rotate(180f)){Glyph(R.drawable.isle_next,18)}
                        Spacer(Modifier.width(2.dp))
                        Text(tr("返回"))
                    }
                }else if(tab==0){
                    TextButton(batch,contentPadding=PaddingValues(horizontal=4.dp)){Text(tr("批量添加"))}
                }
                Spacer(Modifier.weight(1f))
                if(!hideActions)TextButton(lock,contentPadding=PaddingValues(horizontal=4.dp),modifier=Modifier.heightIn(min=48.dp)){
                    Glyph(R.drawable.isle_lock,16)
                    Spacer(Modifier.width(4.dp))
                    Text(tr("锁定"))
                }
            }
        }
        if(stacked && !hideActions){
            Column{actions();heading(Modifier.fillMaxWidth())}
        }else{
            if(!hideActions)Box(Modifier.align(Alignment.Center)){actions()}
            heading(Modifier.align(Alignment.Center))
        }
    }
}

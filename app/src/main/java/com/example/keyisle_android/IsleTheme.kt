package com.example.keyisle_android

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

@Composable internal fun IsleLogo(size:Int){
    Box(Modifier.size(size.dp).clip(RoundedCornerShape(28)).background(
        Brush.linearGradient(listOf(Color(0xff09afbc),Color(0xff057ec8),Color(0xff0754b5)))
    ),contentAlignment=Alignment.Center){
        Image(painterResource(R.drawable.ic_launcher_foreground),null,
            Modifier.size(size.dp).graphicsLayer{scaleX=1.34f;scaleY=1.34f})
    }
}

internal fun islePalette(seed:Color,dark:Boolean):ColorScheme {
    val surface=if(dark)Color(0xff162632) else Color.White
    val ink=if(dark)Color(0xffe7f4fa) else Color(0xff142f40)
    val muted=if(dark)Color(0xffabc1cf) else Color(0xff516b7a)
    val accent=if(dark)lerp(seed,Color.White,.54f) else seed
    val wash=lerp(surface,accent,if(dark).17f else .10f)
    val base=if(dark)darkColorScheme() else lightColorScheme()
    return base.copy(
        primary=accent,onPrimary=if(dark)Color(0xff092132) else Color.White,
        primaryContainer=wash,onPrimaryContainer=accent,secondary=accent,onSecondary=if(dark)surface else Color.White,
        secondaryContainer=wash,onSecondaryContainer=accent,surfaceTint=accent,
        background=lerp(surface,seed,if(dark).05f else .045f).let{if(dark)Color(0xff0c1821) else it},
        onBackground=ink,surface=surface,onSurface=ink,onSurfaceVariant=muted,
        surfaceVariant=wash,outline=lerp(surface,muted,.52f),outlineVariant=lerp(surface,muted,.18f),
        surfaceContainer=surface,surfaceContainerLow=surface,surfaceContainerHigh=lerp(surface,accent,.055f),
        surfaceContainerHighest=wash
    )
}

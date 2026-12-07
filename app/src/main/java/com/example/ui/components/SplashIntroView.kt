package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DelaGothicOne
import com.example.ui.theme.ForgeTheme
import kotlinx.coroutines.delay

@Composable
fun SplashIntroView(
    isDarkMode: Boolean = MaterialTheme.colorScheme.background == DarkBackground,
    onIntroCompleted: () -> Unit
) {
    val alphaAnim = remember { Animatable(0f) }
    val scaleAnim = remember { Animatable(0.92f) }
    val palette = ForgeTheme.palette

    LaunchedEffect(Unit) {
        alphaAnim.animateTo(1f, animationSpec = tween(500, easing = FastOutSlowInEasing))
        scaleAnim.animateTo(1f, animationSpec = tween(500, easing = FastOutSlowInEasing))
        delay(1200)
        alphaAnim.animateTo(0f, animationSpec = tween(350, easing = FastOutSlowInEasing))
        onIntroCompleted()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "QUIZFORGE",
            maxLines = 1,
            softWrap = false,
            style = TextStyle(
                brush = palette.textGradientBrush,
                fontSize = 40.sp,
                lineHeight = 60.sp,
                letterSpacing = 0.05.em,
                fontFamily = DelaGothicOne,
                fontWeight = FontWeight.Normal,
                platformStyle = PlatformTextStyle(includeFontPadding = true),
                lineHeightStyle = LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.None
                )
            ),
            modifier = Modifier
                .alpha(alphaAnim.value)
                .scale(scaleAnim.value)
        )
    }
}


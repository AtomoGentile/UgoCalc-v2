package com.ugocalc.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ugocalc.app.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(isLoading: Boolean = true) {
    val isDark = isSystemInDarkTheme()
    val density = LocalDensity.current

    val logoProgress = remember { Animatable(0f) }
    val textProgress = remember { Animatable(0f) }
    val infiniteTransition = rememberInfiniteTransition(label = "splash_glow")
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = UgoMotion.FluidDecelerate),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "splash_glow_scale",
    )

    LaunchedEffect(Unit) {
        launch {
            logoProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.74f, stiffness = 340f),
            )
        }
        launch {
            delay(90)
            textProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(360, easing = UgoMotion.FluidDecelerate),
            )
        }
    }

    val backgroundColor = if (isDark) Color(0xFF0B0F14) else Color(0xFFF4F6F8)
    val glowColor = if (isDark) Color(0xFF34D399) else Color(0xFF059669)
    val titleColor = if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val subtitleColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val cardColor = if (isDark) Color(0xFF141A22) else Color(0xFFFFFFFF)
    val borderColor = if (isDark) Color(0xFF25303F) else Color(0xFFE2E8F0)
    val liftPx = with(density) { 16.dp.toPx() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor),
        contentAlignment = Alignment.Center,
    ) {
        // Sottile bagliore smeraldo pulsante dietro il logo
        Box(
            modifier = Modifier
                .size(290.dp)
                .graphicsLayer {
                    val s = glowPulse * (0.75f + 0.25f * logoProgress.value)
                    scaleX = s
                    scaleY = s
                    alpha = logoProgress.value.coerceIn(0f, 1f)
                }
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glowColor.copy(alpha = if (isDark) 0.26f else 0.17f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 32.dp),
        ) {
            Surface(
                modifier = Modifier
                    .size(116.dp)
                    .graphicsLayer {
                        val p = logoProgress.value
                        val s = 0.80f + 0.20f * p
                        scaleX = s
                        scaleY = s
                        alpha = p.coerceIn(0f, 1f)
                    },
                shape = RoundedCornerShape(28.dp),
                color = cardColor,
                shadowElevation = if (isDark) 0.dp else 6.dp,
                border = BorderStroke(1.dp, borderColor),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ugocalc_logo),
                    contentDescription = "UgoCalc",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(28.dp)),
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    val p = textProgress.value
                    alpha = p
                    translationY = liftPx * (1f - p)
                },
            ) {
                Text(
                    text = "UgoCalc",
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    color = titleColor,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Calcolo CHO e Grassi intelligente",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = subtitleColor,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(28.dp))

                if (isLoading) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .size(width = 120.dp, height = 4.dp)
                            .clip(RoundedCornerShape(50)),
                        color = glowColor,
                        trackColor = glowColor.copy(alpha = 0.2f),
                    )
                }
            }
        }
    }
}

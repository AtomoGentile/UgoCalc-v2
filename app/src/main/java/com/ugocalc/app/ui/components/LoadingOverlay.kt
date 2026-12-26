package com.ugocalc.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ugocalc.app.domain.model.LoadingMessages
import kotlinx.coroutines.delay

/**
 * Overlay mostrato durante l'attesa delle chiamate AI con card elevata ad alto contrasto,
 * ingresso elastico su GPU, alone pulsante, cronometro trascorso e messaggi caldi a rotazione.
 */
@Composable
fun LoadingOverlay(
    modifier: Modifier = Modifier,
    statusText: String? = null,
    onCancel: (() -> Unit)? = null,
    cancelLabel: String = "Annulla analisi",
) {
    var isVisible by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf(LoadingMessages.randomMessage()) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    val interactionSource = remember { MutableInteractionSource() }

    val pulseTransition = rememberInfiniteTransition(label = "loading_halo")
    val haloScaleState = pulseTransition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = UgoMotion.FluidDecelerate),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "halo_scale",
    )
    val haloAlphaState = pulseTransition.animateFloat(
        initialValue = 0.24f,
        targetValue = 0.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = UgoMotion.FluidDecelerate),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "halo_alpha",
    )

    LaunchedEffect(Unit) {
        isVisible = true
        while (true) {
            delay(2600)
            var next = LoadingMessages.randomMessage()
            if (LoadingMessages.ALL.size > 1 && next == message) {
                next = LoadingMessages.ALL[(LoadingMessages.ALL.indexOf(message) + 1) % LoadingMessages.ALL.size]
            }
            message = next
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            elapsedSeconds++
        }
    }

    val elapsedText = remember(elapsedSeconds) {
        if (elapsedSeconds < 60) {
            "${elapsedSeconds}s"
        } else {
            val mins = elapsedSeconds / 60
            val secs = elapsedSeconds % 60
            "${mins}m ${secs.toString().padStart(2, '0')}s"
        }
    }

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(animationSpec = tween(240, easing = UgoMotion.FluidDecelerate)),
        exit = fadeOut(animationSpec = tween(180, easing = UgoMotion.FluidExit)),
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {},
                )
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVisibility(
                visible = isVisible,
                enter = scaleIn(
                    initialScale = 0.88f,
                    animationSpec = spring(dampingRatio = 0.80f, stiffness = 420f),
                ) + fadeIn(tween(220, easing = UgoMotion.FluidDecelerate)),
                exit = scaleOut(
                    targetScale = 0.92f,
                    animationSpec = tween(160, easing = UgoMotion.FluidExit),
                ) + fadeOut(tween(150, easing = UgoMotion.FluidExit)),
            ) {
                Surface(
                    modifier = Modifier.widthIn(min = 240.dp, max = 340.dp),
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier.size(64.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .graphicsLayer {
                                        val s = haloScaleState.value
                                        scaleX = s
                                        scaleY = s
                                        alpha = haloAlphaState.value
                                    }
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                            )
                            CircularProgressIndicator(
                                modifier = Modifier.size(44.dp),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                strokeWidth = 4.dp,
                            )
                        }
                        if (!statusText.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            AnimatedContent(
                                targetState = statusText,
                                transitionSpec = { UgoMotion.verticalLabelSwap(upward = true) },
                                label = "loading_status",
                            ) { currentStatus ->
                                Text(
                                    text = currentStatus,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        AnimatedContent(
                            targetState = message,
                            transitionSpec = { UgoMotion.verticalLabelSwap(upward = true) },
                            label = "loading_message",
                        ) { currentMessage ->
                            Text(
                                text = currentMessage,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                        }
                        AnimatedVisibility(
                            visible = elapsedSeconds >= 3,
                            enter = UgoMotion.expandEnter(),
                            exit = UgoMotion.expandExit(),
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Tempo trascorso: $elapsedText",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                        if (onCancel != null) {
                            Spacer(modifier = Modifier.height(18.dp))
                            val cancelInteraction = remember { MutableInteractionSource() }
                            OutlinedButton(
                                onClick = onCancel,
                                interactionSource = cancelInteraction,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .springPressScale(cancelInteraction, pressedScale = 0.96f),
                            ) {
                                Text(
                                    text = cancelLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

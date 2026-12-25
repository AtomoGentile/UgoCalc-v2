package com.ugocalc.app.ui.components

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Motore di animazione fisico unificato per UgoCalc, ispirato alle curve e alle molle
 * di iOS, ColorOS (Aquamorphic Engine) e OriginOS (Atomic Motion):
 * - tutte le micro-interazioni lavorano in `graphicsLayer` (zero relayout, 60-120fps fluidi);
 * - molle fisicamente smorzate e interrompibili senza scatti né rimbalzi eccessivi;
 * - transizioni coerenti per navigazione, pannelli, dialoghi, segmenti e liste.
 */
object UgoMotion {

    /** Decelerazione rapida con coda vellutata (stile iOS / OriginOS). */
    val FluidDecelerate = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    /** Curva enfatizzata standard per transizioni simmetriche (stile ColorOS / M3). */
    val FluidStandard = CubicBezierEasing(0.20f, 0f, 0f, 1f)

    /** Uscita rapida e pulita per elementi che lasciano lo schermo. */
    val FluidExit = CubicBezierEasing(0.32f, 0f, 0.67f, 0f)

    /** Molla scattante per micro-interazioni (tap, chip, icone, switch). */
    fun <T> snappySpring(visibilityThreshold: T? = null): SpringSpec<T> = spring(
        dampingRatio = 0.82f,
        stiffness = 620f,
        visibilityThreshold = visibilityThreshold,
    )

    /** Molla fluida quasi-critica per pannelli, card, pillole e selettori. */
    fun <T> fluidSpring(visibilityThreshold: T? = null): SpringSpec<T> = spring(
        dampingRatio = 0.88f,
        stiffness = 380f,
        visibilityThreshold = visibilityThreshold,
    )

    /** Molla leggermente elastica per badge, stelle preferiti, indicatori attivi. */
    fun <T> bouncySpring(visibilityThreshold: T? = null): SpringSpec<T> = spring(
        dampingRatio = 0.66f,
        stiffness = 460f,
        visibilityThreshold = visibilityThreshold,
    )

    /** Molla morbida per contatori, anelli, grafici e modali. */
    fun <T> gentleSpring(visibilityThreshold: T? = null): SpringSpec<T> = spring(
        dampingRatio = 0.92f,
        stiffness = 240f,
        visibilityThreshold = visibilityThreshold,
    )

    /** Spec per espansione/compressione di dimensioni senza rimbalzo. */
    fun sizeSpring(): SpringSpec<IntSize> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 380f,
    )

    /** Spec per offset fluidi. */
    fun offsetSpring(): SpringSpec<IntOffset> = spring(
        dampingRatio = 0.88f,
        stiffness = 380f,
    )

    fun <T> fluidTween(durationMillis: Int = 280): TweenSpec<T> = tween(
        durationMillis = durationMillis,
        easing = FluidDecelerate,
    )

    fun <T> exitTween(durationMillis: Int = 180): TweenSpec<T> = tween(
        durationMillis = durationMillis,
        easing = FluidExit,
    )

    fun <T> colorTween(durationMillis: Int = 200): TweenSpec<T> = tween(
        durationMillis = durationMillis,
        easing = FluidDecelerate,
    )

    // --- Transizioni riusabili per pannelli, accordions, filtri e menu inline ---

    fun expandEnter(): EnterTransition =
        expandVertically(
            animationSpec = spring(
                dampingRatio = 0.90f,
                stiffness = 380f,
            ),
            expandFrom = Alignment.Top,
        ) + fadeIn(
            animationSpec = tween(durationMillis = 220, easing = FluidDecelerate),
        )

    fun expandExit(): ExitTransition =
        shrinkVertically(
            animationSpec = tween(durationMillis = 190, easing = FluidStandard),
            shrinkTowards = Alignment.Top,
        ) + fadeOut(
            animationSpec = tween(durationMillis = 140, easing = FastOutLinearInEasing),
        )

    /** Transizione verticale morbida per overlay, barra ricerca o banner inline. */
    fun popEnter(): EnterTransition =
        fadeIn(tween(220, easing = FluidDecelerate)) +
            scaleIn(
                initialScale = 0.94f,
                animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f),
            )

    fun popExit(): ExitTransition =
        fadeOut(tween(150, easing = FluidExit)) +
            scaleOut(
                targetScale = 0.95f,
                animationSpec = tween(150, easing = FluidExit),
            )

    /** Transizione orizzontale direzionale per step (es. ManualEntry, BottomSheet pages). */
    fun directionalSlide(forward: Boolean): ContentTransform {
        val dir = if (forward) 1 else -1
        return (
            slideInHorizontally(
                animationSpec = tween(300, easing = FluidDecelerate),
                initialOffsetX = { (it * 0.24f * dir).toInt() },
            ) + fadeIn(tween(220, easing = FluidDecelerate))
            ) togetherWith (
            slideOutHorizontally(
                animationSpec = tween(220, easing = FluidStandard),
                targetOffsetX = { (-it * 0.14f * dir).toInt() },
            ) + fadeOut(tween(150, easing = FluidExit))
            )
    }

    /** Crossfade fluido con leggero lift per cambi di stato schermo (es. Barcode, Search). */
    fun stateCrossfade(): ContentTransform =
        (
            fadeIn(tween(230, easing = FluidDecelerate)) +
                scaleIn(
                    initialScale = 0.985f,
                    animationSpec = tween(240, easing = FluidDecelerate),
                )
            ) togetherWith (
            fadeOut(tween(150, easing = FluidExit)) +
                scaleOut(
                    targetScale = 0.99f,
                    animationSpec = tween(150, easing = FluidExit),
                )
            )

    /** Cambio etichetta verticale compatto (es. Casa ↔ Ristorante, effort label, contatori). */
    fun verticalLabelSwap(upward: Boolean = true): ContentTransform {
        val dir = if (upward) 1 else -1
        return (
            fadeIn(tween(190, easing = FluidDecelerate)) +
                slideInVertically(tween(210, easing = FluidDecelerate)) { (it * 0.35f * dir).toInt() }
            ) togetherWith (
            fadeOut(tween(120, easing = FluidExit)) +
                slideOutVertically(tween(140, easing = FluidExit)) { (-it * 0.30f * dir).toInt() }
            )
    }

    /** Limita lo stagger per mantenere istantanee anche le liste lunghe. */
    fun clampStaggerDelayMs(index: Int, stepMs: Int = 28, maxSteps: Int = 6): Long =
        (index.coerceIn(0, maxSteps) * stepMs).toLong()
}

/**
 * Animazione di pressione GPU-accelerated (scale + leggerissimo softening alpha),
 * zero relayout e risposta immediata con rilascio elastico stile iOS / ColorOS.
 */
fun Modifier.springPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f,
    pressedAlpha: Float = 0.94f,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = if (pressed) {
            spring(dampingRatio = 0.92f, stiffness = 900f)
        } else {
            spring(dampingRatio = 0.68f, stiffness = 480f)
        },
        label = "ugo_press_scale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (pressed) pressedAlpha else 1f,
        animationSpec = tween(durationMillis = if (pressed) 70 else 150, easing = UgoMotion.FluidDecelerate),
        label = "ugo_press_alpha",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
        this.alpha = alpha
    }
}

/**
 * Ingresso staggerato fluido eseguito una sola volta (GPU `graphicsLayer`, zero relayout).
 * L'elemento scorre leggermente verso l'alto e sboccia in scala/opacità con curva OriginOS/iOS.
 */
fun Modifier.fluidReveal(
    index: Int = 0,
    initialOffsetY: Dp = 14.dp,
    initialScale: Float = 0.975f,
): Modifier = composed {
    var revealed by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (revealed) 1f else 0f) }
    val density = LocalDensity.current
    val offsetYPx = with(density) { initialOffsetY.toPx() }

    LaunchedEffect(Unit) {
        if (!revealed) {
            val staggerMs = UgoMotion.clampStaggerDelayMs(index)
            if (staggerMs > 0L) delay(staggerMs)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 320, easing = UgoMotion.FluidDecelerate),
            )
            revealed = true
        }
    }

    this.graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = offsetYPx * (1f - p)
        val s = initialScale + (1f - initialScale) * p
        scaleX = s
        scaleY = s
    }
}

/**
 * Micro-pop elastico su `graphicsLayer` quando cambia [triggerKey] (es. stella preferito,
 * selezione modello, conferma azione).
 */
fun Modifier.fluidPopOnChange(
    triggerKey: Any?,
    popScale: Float = 1.18f,
): Modifier = composed {
    val scale = remember { Animatable(1f) }
    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(triggerKey) {
        if (!initialized) {
            initialized = true
            return@LaunchedEffect
        }
        scale.snapTo(popScale)
        scale.animateTo(
            targetValue = 1f,
            animationSpec = UgoMotion.bouncySpring(),
        )
    }

    this.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/**
 * Contenitore con ingresso fluido stile iOS / ColorOS per dialoghi (scale spring + micro-lift + fade).
 */
@Composable
fun UgoDialogMotion(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    val density = LocalDensity.current
    val liftPx = with(density) { 12.dp.toPx() }

    LaunchedEffect(Unit) {
        launch {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.84f,
                    stiffness = 440f,
                ),
            )
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            val p = progress.value.coerceIn(0f, 1.08f)
            val clampedAlpha = p.coerceIn(0f, 1f)
            alpha = clampedAlpha
            val s = 0.91f + 0.09f * p
            scaleX = s
            scaleY = s
            translationY = liftPx * (1f - clampedAlpha)
            transformOrigin = TransformOrigin.Center
        },
    ) {
        content()
    }
}

/**
 * Controllo segmentato con pillola elastica scorrevole su GPU (stile iOS UISegmentedControl /
 * OriginOS Atomic Pill): zero relayout durante il movimento, feedback aptico e stretch leggero.
 */
@Composable
fun <T> UgoSegmentedControl(
    options: List<T>,
    selectedOption: T,
    onSelect: (T) -> Unit,
    labelFor: (T) -> String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    indicatorColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    selectedContentColor: Color = MaterialTheme.colorScheme.onSurface,
    unselectedContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    height: Dp = 40.dp,
    textStyle: TextStyle = MaterialTheme.typography.labelLarge,
    horizontalItemPadding: Dp = 8.dp,
) {
    if (options.isEmpty()) return
    val haptic = LocalHapticFeedback.current
    val isDark = isDarkSurfaceTheme()
    val selectedIndex = options.indexOf(selectedOption).coerceAtLeast(0)

    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = 440f,
        ),
        label = "segmented_pill_index",
    )

    // Leggero stretch orizzontale durante la corsa della pillola (effetto liquido Aquamorphic/iOS)
    val travelDelta = abs(animatedIndex - selectedIndex.toFloat()).coerceIn(0f, 1f)
    val pillScaleX = 1f + travelDelta * 0.07f
    val pillScaleY = 1f - travelDelta * 0.04f

    BoxWithConstraints(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .padding(3.dp),
    ) {
        val count = options.size
        val slotWidth = maxWidth / count
        val slotWidthPx = with(LocalDensity.current) { slotWidth.toPx() }

        // Pillola attiva GPU-composited
        Surface(
            modifier = Modifier
                .width(slotWidth)
                .fillMaxHeight()
                .graphicsLayer {
                    translationX = animatedIndex * slotWidthPx
                    scaleX = pillScaleX
                    scaleY = pillScaleY
                },
            shape = RoundedCornerShape(50),
            color = indicatorColor,
            shadowElevation = if (isDark) 0.dp else 1.5.dp,
            border = if (isDark) {
                BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            } else {
                null
            },
            content = {},
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { index, option ->
                val isSelected = index == selectedIndex
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) selectedContentColor else unselectedContentColor,
                    animationSpec = UgoMotion.colorTween(180),
                    label = "seg_fg_$index",
                )
                val interaction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .springPressScale(interaction, pressedScale = 0.95f, pressedAlpha = 0.90f)
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                        ) {
                            if (!isSelected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(option)
                            }
                        }
                        .padding(horizontal = horizontalItemPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = labelFor(option),
                        style = textStyle,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Helper per rotazione fluida del chevron su `graphicsLayer` (0° chiuso -> 180° aperto).
 */
fun Modifier.springChevronRotation(expanded: Boolean): Modifier = composed {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = UgoMotion.fluidSpring(),
        label = "ugo_chevron_rot",
    )
    this.graphicsLayer { rotationZ = rotation }
}

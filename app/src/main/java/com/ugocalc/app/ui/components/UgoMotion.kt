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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Motore di animazione fisico unificato per UgoCalc, ispirato alle curve e alle molle
 * di iOS, ColorOS (Aquamorphic Engine) e OriginOS (Atomic Motion):
 * - tutte le micro-interazioni lavorano in `graphicsLayer` (zero relayout, 60-120fps fluidi);
 * - molle fisicamente smorzate e interrompibili senza scatti né rimbalzi eccessivi;
 * - transizioni coerenti per navigazione, pannelli, dialoghi, switch, segmenti e liste.
 */
object UgoMotion {

    /**
     * Decelerazione ultra-vellutata con coda lunghissima per push/pop e fogli modali
     * (stile iOS UINavigationController / OriginOS Atomic Motion).
     */
    val iOSNavCurve = CubicBezierEasing(0.16f, 1f, 0.30f, 1f)

    /** Decelerazione rapida con coda morbida (stile iOS / ColorOS). */
    val FluidDecelerate = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    /** Curva enfatizzata standard per transizioni simmetriche (stile ColorOS / M3). */
    val FluidStandard = CubicBezierEasing(0.20f, 0f, 0f, 1f)

    /** Uscita rapida e pulita per elementi che lasciano lo schermo. */
    val FluidExit = CubicBezierEasing(0.32f, 0f, 0.67f, 0f)

    /** Molla scattante per micro-interazioni (tap, chip, icone, switch). */
    fun <T> snappySpring(visibilityThreshold: T? = null): SpringSpec<T> = spring(
        dampingRatio = 0.78f,
        stiffness = 580f,
        visibilityThreshold = visibilityThreshold,
    )

    /** Molla fluida organica per pannelli, card, pillole e selettori. */
    fun <T> fluidSpring(visibilityThreshold: T? = null): SpringSpec<T> = spring(
        dampingRatio = 0.82f,
        stiffness = 340f,
        visibilityThreshold = visibilityThreshold,
    )

    /** Molla elastica espressiva per badge, stelle preferiti, indicatori attivi e conferme. */
    fun <T> bouncySpring(visibilityThreshold: T? = null): SpringSpec<T> = spring(
        dampingRatio = 0.60f,
        stiffness = 420f,
        visibilityThreshold = visibilityThreshold,
    )

    /** Molla morbida per contatori, anelli, grafici e modali. */
    fun <T> gentleSpring(visibilityThreshold: T? = null): SpringSpec<T> = spring(
        dampingRatio = 0.88f,
        stiffness = 220f,
        visibilityThreshold = visibilityThreshold,
    )

    /** Spec per espansione/compressione di dimensioni senza rimbalzo. */
    fun sizeSpring(): SpringSpec<IntSize> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 340f,
    )

    /** Spec per offset fluidi. */
    fun offsetSpring(): SpringSpec<IntOffset> = spring(
        dampingRatio = 0.82f,
        stiffness = 340f,
    )

    fun <T> fluidTween(durationMillis: Int = 300): TweenSpec<T> = tween(
        durationMillis = durationMillis,
        easing = FluidDecelerate,
    )

    fun <T> exitTween(durationMillis: Int = 180): TweenSpec<T> = tween(
        durationMillis = durationMillis,
        easing = FluidExit,
    )

    fun <T> colorTween(durationMillis: Int = 220): TweenSpec<T> = tween(
        durationMillis = durationMillis,
        easing = FluidDecelerate,
    )

    // --- Transizioni riusabili per pannelli, accordions, filtri e menu inline ---

    fun expandEnter(): EnterTransition =
        expandVertically(
            animationSpec = spring(
                dampingRatio = 0.80f,
                stiffness = 290f,
            ),
            expandFrom = Alignment.Top,
        ) + fadeIn(
            animationSpec = tween(durationMillis = 240, easing = FluidDecelerate),
        )

    fun expandExit(): ExitTransition =
        shrinkVertically(
            animationSpec = tween(durationMillis = 220, easing = FluidStandard),
            shrinkTowards = Alignment.Top,
        ) + fadeOut(
            animationSpec = tween(durationMillis = 160, easing = FastOutLinearInEasing),
        )

    /** Transizione elastica per overlay, barra ricerca o banner inline. */
    fun popEnter(): EnterTransition =
        fadeIn(tween(240, easing = FluidDecelerate)) +
            scaleIn(
                initialScale = 0.90f,
                animationSpec = spring(dampingRatio = 0.76f, stiffness = 360f),
            )

    fun popExit(): ExitTransition =
        fadeOut(tween(170, easing = FluidExit)) +
            scaleOut(
                targetScale = 0.92f,
                animationSpec = tween(170, easing = FluidExit),
            )

    /** Transizione orizzontale direzionale per step (es. ManualEntry, BottomSheet pages). */
    fun directionalSlide(forward: Boolean): ContentTransform {
        val dir = if (forward) 1 else -1
        return (
            slideInHorizontally(
                animationSpec = tween(360, easing = iOSNavCurve),
                initialOffsetX = { (it * 0.45f * dir).toInt() },
            ) + scaleIn(
                initialScale = 0.97f,
                animationSpec = tween(340, easing = iOSNavCurve),
            ) + fadeIn(tween(240, easing = FluidDecelerate))
            ) togetherWith (
            slideOutHorizontally(
                animationSpec = tween(280, easing = FluidStandard),
                targetOffsetX = { (-it * 0.25f * dir).toInt() },
            ) + scaleOut(
                targetScale = 0.97f,
                animationSpec = tween(260, easing = FluidStandard),
            ) + fadeOut(tween(170, easing = FluidExit))
            )
    }

    /** Crossfade fluido con respiro di scala per cambi di stato schermo (es. Barcode, Search). */
    fun stateCrossfade(): ContentTransform =
        (
            fadeIn(tween(260, easing = FluidDecelerate)) +
                scaleIn(
                    initialScale = 0.965f,
                    animationSpec = tween(280, easing = iOSNavCurve),
                )
            ) togetherWith (
            fadeOut(tween(170, easing = FluidExit)) +
                scaleOut(
                    targetScale = 0.98f,
                    animationSpec = tween(170, easing = FluidExit),
                )
            )

    /** Cambio etichetta verticale compatto (es. Casa ↔ Ristorante, effort label, contatori). */
    fun verticalLabelSwap(upward: Boolean = true): ContentTransform {
        val dir = if (upward) 1 else -1
        return (
            fadeIn(tween(220, easing = FluidDecelerate)) +
                slideInVertically(tween(250, easing = iOSNavCurve)) { (it * 0.55f * dir).toInt() }
            ) togetherWith (
            fadeOut(tween(140, easing = FluidExit)) +
                slideOutVertically(tween(160, easing = FluidExit)) { (-it * 0.45f * dir).toInt() }
            )
    }

    /** Limita lo stagger per mantenere istantanee anche le liste lunghe. */
    fun clampStaggerDelayMs(index: Int, stepMs: Int = 42, maxSteps: Int = 6): Long =
        (index.coerceIn(0, maxSteps) * stepMs).toLong()
}

/**
 * Animazione di pressione GPU-accelerated (scale + softening alpha),
 * zero relayout e rilascio elastico vivo stile iOS / ColorOS / OriginOS.
 */
fun Modifier.springPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.94f,
    pressedAlpha: Float = 0.92f,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = if (pressed) {
            spring(dampingRatio = 0.90f, stiffness = 850f)
        } else {
            spring(dampingRatio = 0.62f, stiffness = 440f)
        },
        label = "ugo_press_scale",
    )
    val alphaState = animateFloatAsState(
        targetValue = if (pressed) pressedAlpha else 1f,
        animationSpec = tween(durationMillis = if (pressed) 65 else 150, easing = UgoMotion.FluidDecelerate),
        label = "ugo_press_alpha",
    )
    this.graphicsLayer {
        val s = scaleState.value
        scaleX = s
        scaleY = s
        alpha = alphaState.value
    }
}

/**
 * Ingresso staggerato fluido eseguito una sola volta (GPU `graphicsLayer`, zero relayout).
 * Attende un breve lead (`18ms`) per sbocciare istantaneamente mentre la transizione di pagina
 * si assesta, con molla morbida stile OriginOS / iOS.
 */
fun Modifier.fluidReveal(
    index: Int = 0,
    initialOffsetY: Dp = 16.dp,
    initialScale: Float = 0.965f,
    leadDelayMs: Long = 18L,
): Modifier = composed {
    var revealed by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (revealed) 1f else 0f) }
    val density = LocalDensity.current
    val offsetYPx = with(density) { initialOffsetY.toPx() }

    LaunchedEffect(Unit) {
        if (!revealed) {
            val totalDelayMs = leadDelayMs + UgoMotion.clampStaggerDelayMs(index, stepMs = 30, maxSteps = 5)
            if (totalDelayMs > 0L) delay(totalDelayMs)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = 320f,
                ),
            )
            revealed = true
        }
    }

    this.graphicsLayer {
        val p = progress.value
        val clampedAlpha = p.coerceIn(0f, 1f)
        alpha = clampedAlpha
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
    popScale: Float = 1.20f,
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
 * Contenitore con ingresso elastico deciso stile iOS / ColorOS per dialoghi
 * (scale spring 0.85 -> 1.0 + lift 22dp + fade).
 */
@Composable
fun UgoDialogMotion(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    val density = LocalDensity.current
    val liftPx = with(density) { 22.dp.toPx() }

    LaunchedEffect(Unit) {
        launch {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.74f,
                    stiffness = 350f,
                ),
            )
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            val p = progress.value.coerceIn(0f, 1.08f)
            val clampedAlpha = p.coerceIn(0f, 1f)
            alpha = clampedAlpha
            val s = 0.85f + 0.15f * p
            scaleX = s
            scaleY = s
            translationY = liftPx * (1f - p)
            transformOrigin = TransformOrigin.Center
        },
    ) {
        content()
    }
}

/**
 * Dialogo modale flagship stile iOS / ColorOS / OriginOS (sostituto drop-in di `AlertDialog`):
 * ingresso con molla elastica GPU (`UgoDialogMotion`), larghezza generosa senza tagli,
 * bordi arrotondati `28.dp` e hairline nitido in dark mode.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UgoModalDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    shape: Shape = RoundedCornerShape(28.dp),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    iconContentColor: Color = MaterialTheme.colorScheme.primary,
    titleContentColor: Color = MaterialTheme.colorScheme.onSurface,
    textContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    tonalElevation: Dp = 6.dp,
    properties: DialogProperties = DialogProperties(usePlatformDefaultWidth = false),
) {
    val isDark = isDarkSurfaceTheme()
    val effectiveProperties = remember(properties) {
        DialogProperties(
            dismissOnBackPress = properties.dismissOnBackPress,
            dismissOnClickOutside = properties.dismissOnClickOutside,
            securePolicy = properties.securePolicy,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = properties.decorFitsSystemWindows,
        )
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = effectiveProperties,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            UgoDialogMotion(modifier = Modifier.widthIn(min = 280.dp, max = 420.dp)) {
                Surface(
                    modifier = modifier.fillMaxWidth(),
                    shape = shape,
                    color = containerColor,
                    tonalElevation = tonalElevation,
                    shadowElevation = if (isDark) 0.dp else 12.dp,
                    border = if (isDark) {
                        BorderStroke(
                            0.75.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        )
                    } else {
                        null
                    },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                    ) {
                        if (icon != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CompositionLocalProvider(LocalContentColor provides iconContentColor) {
                                    icon()
                                }
                            }
                        }
                        if (title != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = if (text != null) 14.dp else 20.dp),
                                contentAlignment = if (icon != null) Alignment.Center else Alignment.CenterStart,
                            ) {
                                CompositionLocalProvider(LocalContentColor provides titleContentColor) {
                                    ProvideTextStyle(MaterialTheme.typography.headlineSmall) {
                                        title()
                                    }
                                }
                            }
                        }
                        if (text != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
                                    .padding(bottom = 22.dp),
                            ) {
                                CompositionLocalProvider(LocalContentColor provides textContentColor) {
                                    ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                                        text()
                                    }
                                }
                            }
                        }
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (dismissButton != null) {
                                dismissButton()
                            }
                            confirmButton()
                        }
                    }
                }
            }
        }
    }
}

/**
 * Switch liquido stile iOS / ColorOS Aquamorphic:
 * cursore scorrevole su molla GPU con stretch elastico durante la corsa,
 * espansione tattile alla pressione e feedback aptico immediato.
 */
@Composable
fun UgoSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    checkedTrackColor: Color = MaterialTheme.colorScheme.primary,
    uncheckedTrackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    thumbColor: Color = Color.White,
) {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val density = LocalDensity.current

    val trackWidth = 52.dp
    val trackHeight = 30.dp
    val thumbSize = 24.dp
    val thumbPadding = 3.dp
    val travelPx = with(density) { (trackWidth - thumbSize - thumbPadding * 2).toPx() }

    val progressState = animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = 460f,
        ),
        label = "ugo_switch_progress",
    )

    val pressExpandState = animateFloatAsState(
        targetValue = if (pressed && enabled) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 700f),
        label = "ugo_switch_press",
    )

    val trackColor by animateColorAsState(
        targetValue = if (checked) checkedTrackColor else uncheckedTrackColor,
        animationSpec = UgoMotion.colorTween(220),
        label = "ugo_switch_track",
    )

    val borderColor by animateColorAsState(
        targetValue = if (checked) {
            Color.Transparent
        } else {
            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        },
        animationSpec = UgoMotion.colorTween(200),
        label = "ugo_switch_border",
    )

    Box(
        modifier = modifier
            .size(width = trackWidth, height = trackHeight)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(CircleShape)
            .background(trackColor)
            .border(width = 1.dp, color = borderColor, shape = CircleShape)
            .then(
                if (onCheckedChange != null) {
                    Modifier.toggleable(
                        value = checked,
                        enabled = enabled,
                        role = Role.Switch,
                        interactionSource = interaction,
                        indication = null,
                        onValueChange = { next ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCheckedChange(next)
                        },
                    )
                } else {
                    Modifier
                },
            )
            .padding(thumbPadding),
        contentAlignment = Alignment.CenterStart,
    ) {
        Surface(
            modifier = Modifier
                .size(thumbSize)
                .graphicsLayer {
                    val progress = progressState.value
                    val pressExpand = pressExpandState.value
                    // Stretch liquido orizzontale durante la corsa centrale del cursore (picco a progress = 0.5)
                    val clampedP = progress.coerceIn(0f, 1f)
                    val midTravel = (1f - abs(clampedP * 2f - 1f)).coerceIn(0f, 1f)
                    translationX = progress * travelPx
                    scaleX = 1f + midTravel * 0.24f + pressExpand * 0.14f
                    scaleY = 1f - midTravel * 0.06f
                    transformOrigin = TransformOrigin(if (checked) 0.72f else 0.28f, 0.5f)
                },
            shape = CircleShape,
            color = thumbColor,
            shadowElevation = 2.5.dp,
            content = {},
        )
    }
}

/**
 * Controllo segmentato con pillola elastica scorrevole su GPU (stile iOS UISegmentedControl /
 * OriginOS Atomic Pill): zero relayout e zero ricomposizioni durante il movimento,
 * feedback aptico e stretch liquido.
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

    val animatedIndexState = animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.74f,
            stiffness = 380f,
        ),
        label = "segmented_pill_index",
    )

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

        // Pillola attiva GPU-composited (zero recomposition per frame)
        Surface(
            modifier = Modifier
                .width(slotWidth)
                .fillMaxHeight()
                .graphicsLayer {
                    val animatedIndex = animatedIndexState.value
                    val travelDelta = abs(animatedIndex - selectedIndex.toFloat()).coerceIn(0f, 1f)
                    translationX = animatedIndex * slotWidthPx
                    scaleX = 1f + travelDelta * 0.13f
                    scaleY = 1f - travelDelta * 0.07f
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
                    animationSpec = UgoMotion.colorTween(200),
                    label = "seg_fg_$index",
                )
                val interaction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .springPressScale(interaction, pressedScale = 0.93f, pressedAlpha = 0.88f)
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
    val rotationState = animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = UgoMotion.fluidSpring(),
        label = "ugo_chevron_rot",
    )
    this.graphicsLayer { rotationZ = rotationState.value }
}

package com.ugocalc.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ugocalc.app.domain.glycemic.DailyGlycemicTimeline
import com.ugocalc.app.domain.glycemic.FoodGlycemicBreakdown
import com.ugocalc.app.domain.glycemic.GlycemicCurveCalculator
import com.ugocalc.app.domain.glycemic.GlycemicLoadLevel
import com.ugocalc.app.domain.glycemic.GlycemicSimulationResult
import com.ugocalc.app.domain.glycemic.InsulinBolusBreakdown
import com.ugocalc.app.domain.glycemic.InsulinType
import com.ugocalc.app.ui.theme.UgoSemanticColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Scheda interattiva della curva glicemica stimata post-prandiale (0..4h o 0..6h per profilo diabete),
 * Carico Glicemico, FPU e controllo interattivo del bolo insulinico (ICR automatico o dose manuale).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GlycemicCurveCard(
    simulation: GlycemicSimulationResult,
    targetMaxMgDl: Double,
    onAdjustBaseline: ((Int) -> Unit)? = null,
    onSetBaseline: ((Int) -> Unit)? = null,
    onAdjustInsulin: ((Double) -> Unit)? = null,
    onSetManualInsulin: ((Double?) -> Unit)? = null,
    includeCorrectionBolus: Boolean = true,
    onToggleIncludeCorrection: (() -> Unit)? = null,
    includeFpuBolus: Boolean = true,
    onToggleIncludeFpu: (() -> Unit)? = null,
    splitFpuBolus: Boolean = true,
    onToggleSplitFpu: (() -> Unit)? = null,
    onOpenGlycemicSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    var scrubbedIndex by remember(simulation.points) { mutableStateOf<Int?>(null) }
    var controlsExpanded by remember { mutableStateOf(false) }
    var breakdownExpanded by remember { mutableStateOf(false) }
    var showBaselineDialog by remember { mutableStateOf(false) }
    var showInsulinDialog by remember { mutableStateOf(false) }

    val (glContainer, glContent, glLevelLabel) = when (simulation.glycemicLoadLevel) {
        GlycemicLoadLevel.BASSO -> Triple(
            UgoSemanticColors.successContainer,
            UgoSemanticColors.onSuccessContainer,
            "Basso",
        )
        GlycemicLoadLevel.MEDIO -> Triple(
            UgoSemanticColors.warningContainer,
            UgoSemanticColors.onWarningContainer,
            "Medio",
        )
        GlycemicLoadLevel.ALTO -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            "Alto",
        )
    }

    // Colore della curva basato sull'esito glicemico reale (ipo / in target / sopra target)
    val targetCurveAccent = when {
        simulation.hasHypoRisk -> MaterialTheme.colorScheme.error
        simulation.peakMgDl <= targetMaxMgDl -> UgoSemanticColors.success
        simulation.peakMgDl <= targetMaxMgDl + 40.0 -> UgoSemanticColors.warning
        else -> MaterialTheme.colorScheme.error
    }
    val curveAccent by animateColorAsState(
        targetValue = targetCurveAccent,
        animationSpec = UgoMotion.colorTween(280),
        label = "glycemic_curve_accent",
    )

    val durationHours = (simulation.durationMinutes / 60).coerceAtLeast(4)
    val bolus = simulation.insulinBolus

    UgoCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        borderColor = if (simulation.hasHypoRisk) {
            MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDarkSurfaceTheme()) 0.45f else 0.35f)
        },
        contentPadding = PaddingValues(18.dp),
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(curveAccent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                        contentDescription = null,
                        tint = curveAccent,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = "Curva Glicemica & Carico",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Badges: GL badge, IG medio chip, FPU chip, Insulin badge, Hypo risk badge
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = glContainer,
            ) {
                Text(
                    text = "GL ${"%.1f".format(Locale.ITALIAN, simulation.totalGlycemicLoad)} · $glLevelLabel",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = glContent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            MacroPill(
                label = "IG medio",
                value = "${simulation.effectiveMealGi.roundToInt()}",
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            )
            if (simulation.fpuCount >= 0.5) {
                MacroPill(
                    label = "FPU",
                    value = "%.1f".format(Locale.ITALIAN, simulation.fpuCount),
                    containerColor = UgoSemanticColors.proteinContainer,
                    contentColor = UgoSemanticColors.onProteinContainer,
                )
            }
            if (bolus != null) {
                MacroPill(
                    label = if (bolus.totalUnits <= 0.05) "Insulina" else "Bolo",
                    value = if (bolus.totalUnits <= 0.05) "0 U" else "${formatInsulinUnits(bolus.totalUnits)} U",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            if (simulation.hasHypoRisk) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Text(
                        text = "Rischio ipo · ${simulation.nadirMgDl.roundToInt()} mg/dL",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Live scrub readout pill when user taps/drags on chart
        val activeScrubPoint = scrubbedIndex?.let { simulation.points.getOrNull(it) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val scrubText = if (activeScrubPoint != null) {
                val base = "+${activeScrubPoint.minutesFromMeal} min · ${activeScrubPoint.glucoseMgDl.roundToInt()} mg/dL"
                if (bolus != null && (activeScrubPoint.choDeltaMgDl > 0.5 || activeScrubPoint.fatProteinDeltaMgDl > 0.5 || activeScrubPoint.insulinDeltaMgDl < -0.5)) {
                    val parts = mutableListOf<String>()
                    if (activeScrubPoint.choDeltaMgDl > 0.5) parts += "CHO +${activeScrubPoint.choDeltaMgDl.roundToInt()}"
                    if (activeScrubPoint.fatProteinDeltaMgDl > 0.5) parts += "FPU +${activeScrubPoint.fatProteinDeltaMgDl.roundToInt()}"
                    if (activeScrubPoint.insulinDeltaMgDl < -0.5) parts += "Ins ${activeScrubPoint.insulinDeltaMgDl.roundToInt()}"
                    "$base (${parts.joinToString(" · ")})"
                } else {
                    base
                }
            } else {
                "Tocca o trascina sul grafico per ispezionare"
            }
            Text(
                text = scrubText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (activeScrubPoint != null) FontWeight.Bold else FontWeight.Normal,
                color = if (activeScrubPoint != null) curveAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (activeScrubPoint != null) {
                Text(
                    text = "Ripristina",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { scrubbedIndex = null }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Interactive Canvas Curve (0..240 min or 0..360 min)
        GlycemicMealChartCanvas(
            simulation = simulation,
            targetMaxMgDl = targetMaxMgDl,
            curveColor = curveAccent,
            scrubbedIndex = scrubbedIndex,
            onScrubIndexChange = { idx -> scrubbedIndex = idx },
        )

        // Dynamic Hour axis labels (0h .. 4h or 0h .. 6h)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, start = 4.dp, end = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            (0..durationHours).forEach { hour ->
                Text(
                    text = "${hour}h",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Legend for FPU curve & hypo threshold if applicable
        if (simulation.fpuCount >= 0.5 || simulation.hasHypoRisk) {
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                LegendSwatch(color = curveAccent, label = "Glicemia stimata", dashed = false)
                if (simulation.fpuCount >= 0.5) {
                    LegendSwatch(color = UgoSemanticColors.protein, label = "Quota grassi/proteine (FPU)", dashed = true)
                }
                if (simulation.hasHypoRisk) {
                    LegendSwatch(color = MaterialTheme.colorScheme.error, label = "Soglia ipo (70)", dashed = true)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 4-metric strip
        val returnLabel = simulation.returnToBaselineMinutes?.let { mins ->
            if (mins == 0) "Stabile" else "$mins min"
        } ?: "> ${durationHours}h"

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (simulation.hasHypoRisk) {
                GlycemicMiniMetric(
                    label = "Minimo",
                    value = "${simulation.nadirMgDl.roundToInt()}",
                    unit = "mg/dL",
                    accent = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                )
                GlycemicMiniMetric(
                    label = "Picco",
                    value = "${simulation.peakMgDl.roundToInt()}",
                    unit = "mg/dL",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                GlycemicMiniMetric(
                    label = "A 2 ore",
                    value = "${simulation.glucoseAt120MinMgDl.roundToInt()}",
                    unit = "mg/dL",
                    accent = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                GlycemicMiniMetric(
                    label = "A ${durationHours}h",
                    value = "${simulation.points.last().glucoseMgDl.roundToInt()}",
                    unit = "mg/dL",
                    accent = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            } else {
                GlycemicMiniMetric(
                    label = "Picco",
                    value = "${simulation.peakMgDl.roundToInt()}",
                    unit = "mg/dL",
                    accent = curveAccent,
                    modifier = Modifier.weight(1f),
                )
                GlycemicMiniMetric(
                    label = "Tempo picco",
                    value = "${simulation.peakTimeMinutes}",
                    unit = "min",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                GlycemicMiniMetric(
                    label = "A 2 ore",
                    value = "${simulation.glucoseAt120MinMgDl.roundToInt()}",
                    unit = "mg/dL",
                    accent = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                GlycemicMiniMetric(
                    label = "Rientro",
                    value = returnLabel,
                    unit = "",
                    accent = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Expandable controls & per-food GI breakdown (keeps card clean by default)
        val hasControlsOrBreakdown =
            onAdjustBaseline != null ||
                onOpenGlycemicSettings != null ||
                bolus != null ||
                simulation.perFoodLoads.isNotEmpty()
        if (hasControlsOrBreakdown) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { controlsExpanded = !controlsExpanded }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (bolus != null) "Opzioni bolo, glicemia e dettagli" else "Glicemia pre-pasto e dettagli IG",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (controlsExpanded) "Comprimi opzioni" else "Espandi opzioni",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.springChevronRotation(controlsExpanded),
                )
            }
            AnimatedVisibility(
                visible = controlsExpanded,
                enter = UgoMotion.expandEnter(),
                exit = UgoMotion.expandExit(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onAdjustBaseline != null || onOpenGlycemicSettings != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(enabled = onSetBaseline != null) { showBaselineDialog = true }
                                        .padding(vertical = 2.dp),
                                ) {
                                    Text(
                                        text = if (onSetBaseline != null) "Glicemia pre-pasto (tocca per inserire)" else "Glicemia pre-pasto",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "${simulation.baselineMgDl.roundToInt()} mg/dL",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (onSetBaseline != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (onAdjustBaseline != null) {
                                        BaselineStepButton(
                                            label = "-10",
                                            enabled = simulation.baselineMgDl > 40.0,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onAdjustBaseline(-10)
                                            },
                                        )
                                        BaselineStepButton(
                                            label = "+10",
                                            enabled = simulation.baselineMgDl < 400.0,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onAdjustBaseline(10)
                                            },
                                        )
                                    }
                                    if (onOpenGlycemicSettings != null) {
                                        TextButton(
                                            onClick = onOpenGlycemicSettings,
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Tune,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp),
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Profilo",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (bolus != null) {
                        InsulinBolusInlinePanel(
                            bolus = bolus,
                            fpuCount = simulation.fpuCount,
                            includeCorrectionBolus = includeCorrectionBolus,
                            includeFpuBolus = includeFpuBolus,
                            splitFpuBolus = splitFpuBolus,
                            onOpenManualDialog = if (onSetManualInsulin != null) {
                                { showInsulinDialog = true }
                            } else null,
                            onAdjustInsulin = onAdjustInsulin?.let { adjust ->
                                { delta ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    adjust(delta)
                                }
                            },
                            onResetAuto = onSetManualInsulin?.let { setManual -> { setManual(null) } },
                            onSetZeroBolus = onSetManualInsulin?.let { setManual -> { setManual(0.0) } },
                            onToggleIncludeCorrection = onToggleIncludeCorrection,
                            onToggleIncludeFpu = onToggleIncludeFpu,
                            onToggleSplitFpu = onToggleSplitFpu,
                        )
                    }

                    if (simulation.insightText.isNotBlank()) {
                        Text(
                            text = simulation.insightText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    if (simulation.perFoodLoads.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { breakdownExpanded = !breakdownExpanded }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Dettaglio IG / Carico per alimento (${simulation.perFoodLoads.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = if (breakdownExpanded) "Comprimi" else "Espandi",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.springChevronRotation(breakdownExpanded),
                            )
                        }
                        AnimatedVisibility(
                            visible = breakdownExpanded,
                            enter = UgoMotion.expandEnter(),
                            exit = UgoMotion.expandExit(),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                simulation.perFoodLoads.forEach { food ->
                                    PerFoodGlycemicRow(food)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Concise disclaimer
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Stima educativa (fascia ±${if (simulation.hasEstimatedGiFoods) 22 else 14}%). Non sostituisce glucometro, CGM o indicazioni mediche.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.80f),
        )
    }

    if (showBaselineDialog && onSetBaseline != null) {
        var inputText by remember(simulation.baselineMgDl) {
            mutableStateOf(simulation.baselineMgDl.roundToInt().toString())
        }
        val parsedValue = inputText.trim().toIntOrNull()
        val isValid = parsedValue != null && parsedValue in 40..400
        AlertDialog(
            onDismissRequest = { showBaselineDialog = false },
            shape = RoundedCornerShape(20.dp),
            title = { Text("Glicemia pre-pasto", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Inserisci la glicemia misurata prima di questo pasto (40–400 mg/dL).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { next ->
                            inputText = next.filter { it.isDigit() }.take(3)
                        },
                        label = { Text("mg/dL") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = inputText.isNotEmpty() && !isValid,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (parsedValue != null) {
                            onSetBaseline(parsedValue.coerceIn(40, 400))
                            showBaselineDialog = false
                        }
                    },
                    enabled = isValid,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("Applica")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBaselineDialog = false }) {
                    Text("Annulla")
                }
            },
        )
    }

    if (showInsulinDialog && bolus != null && onSetManualInsulin != null) {
        var inputText by remember(bolus.totalUnits) {
            mutableStateOf(formatInsulinUnits(bolus.totalUnits))
        }
        val parsedUnits = inputText.trim().replace(',', '.').toDoubleOrNull()
        val isValid = parsedUnits != null && parsedUnits in 0.0..100.0
        AlertDialog(
            onDismissRequest = { showInsulinDialog = false },
            shape = RoundedCornerShape(20.dp),
            title = { Text("Insulina da fare", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Inserisci le unità di insulina rapida per questo pasto (0–100 U). Inserisci 0 per simulare senza bolo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { next ->
                            val filtered = next.filter { it.isDigit() || it == '.' || it == ',' }.take(5)
                            inputText = filtered
                        },
                        label = { Text("Unità (U)") },
                        placeholder = { Text("es. 6,5 o 0") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = inputText.isNotEmpty() && !isValid,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (bolus.isManualOverride) {
                        TextButton(
                            onClick = {
                                onSetManualInsulin(null)
                                showInsulinDialog = false
                            },
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                        ) {
                            Text("Torna al calcolo automatico (ICR 1:${formatCompactNumber(bolus.icrUsed)})")
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (parsedUnits != null) {
                            onSetManualInsulin(parsedUnits.coerceIn(0.0, 100.0))
                            showInsulinDialog = false
                        }
                    },
                    enabled = isValid,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("Applica")
                }
            },
            dismissButton = {
                TextButton(onClick = { showInsulinDialog = false }) {
                    Text("Annulla")
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InsulinBolusInlinePanel(
    bolus: InsulinBolusBreakdown,
    fpuCount: Double,
    includeCorrectionBolus: Boolean,
    includeFpuBolus: Boolean,
    splitFpuBolus: Boolean,
    onOpenManualDialog: (() -> Unit)?,
    onAdjustInsulin: ((Double) -> Unit)?,
    onResetAuto: (() -> Unit)?,
    onSetZeroBolus: (() -> Unit)?,
    onToggleIncludeCorrection: (() -> Unit)?,
    onToggleIncludeFpu: (() -> Unit)?,
    onToggleSplitFpu: (() -> Unit)?,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = onOpenManualDialog != null) { onOpenManualDialog?.invoke() }
                        .padding(vertical = 2.dp),
                ) {
                    Text(
                        text = if (bolus.isManualOverride) {
                            "Insulina pasto · Manuale (tocca per modificare)"
                        } else {
                            "Insulina stimata · ICR 1:${formatCompactNumber(bolus.icrUsed)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = if (bolus.totalUnits <= 0.05) {
                            "0 U · Senza bolo"
                        } else {
                            "${formatInsulinUnits(bolus.totalUnits)} U"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (onAdjustInsulin != null) {
                        BaselineStepButton(
                            label = "-0,5",
                            enabled = bolus.totalUnits > 0.0,
                            onClick = { onAdjustInsulin(-0.5) },
                        )
                        BaselineStepButton(
                            label = "+0,5",
                            enabled = bolus.totalUnits < 100.0,
                            onClick = { onAdjustInsulin(0.5) },
                        )
                    }
                    if (bolus.isManualOverride && onResetAuto != null) {
                        TextButton(
                            onClick = onResetAuto,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "Auto",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            // Breakdown line
            val breakdownText = buildString {
                if (bolus.totalUnits <= 0.05) {
                    append("Nessun bolo attivo · ${bolus.insulinType.shortLabel}")
                } else if (bolus.isManualOverride) {
                    if (bolus.extendedUnits >= 0.1) {
                        append("${formatInsulinUnits(bolus.upfrontUnits)} U subito + ${formatInsulinUnits(bolus.extendedUnits)} U a +${formatDelayHours(bolus.extendedDelayMinutes)}")
                    } else {
                        append("Bolo unico al pasto")
                    }
                    append(" · ${bolus.insulinType.shortLabel}")
                } else {
                    val parts = mutableListOf<String>()
                    if (bolus.choUnits >= 0.05) parts += "CHO ${formatInsulinUnits(bolus.choUnits)} U"
                    if (bolus.fpuUnits >= 0.05) {
                        val splitNote = if (bolus.extendedUnits >= 0.1) " (a +${formatDelayHours(bolus.extendedDelayMinutes)})" else ""
                        parts += "FPU +${formatInsulinUnits(bolus.fpuUnits)} U$splitNote"
                    }
                    if (abs(bolus.correctionUnits) >= 0.1) {
                        val sign = if (bolus.correctionUnits > 0) "+" else ""
                        parts += "Corr $sign${formatInsulinUnits(bolus.correctionUnits)} U"
                    }
                    parts += bolus.insulinType.shortLabel
                    append(parts.joinToString(" · "))
                }
            }
            Text(
                text = breakdownText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Quick toggle chips
            val showFpuChip = !bolus.isManualOverride && fpuCount >= GlycemicCurveCalculator.FPU_THRESHOLD && onToggleIncludeFpu != null
            val showSplitChip = fpuCount >= GlycemicCurveCalculator.SPLIT_FPU_THRESHOLD && bolus.totalUnits > 0.05 && onToggleSplitFpu != null
            val showCorrChip = !bolus.isManualOverride && onToggleIncludeCorrection != null &&
                (abs(bolus.correctionUnits) >= 0.1 || !includeCorrectionBolus)
            val showZeroChip = bolus.totalUnits > 0.05 && onSetZeroBolus != null

            if (showFpuChip || showSplitChip || showCorrChip || showZeroChip) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (showFpuChip) {
                        FilterChip(
                            selected = includeFpuBolus,
                            onClick = { onToggleIncludeFpu?.invoke() },
                            label = {
                                Text(
                                    text = "Copri FPU",
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            },
                        )
                    }
                    if (showSplitChip) {
                        val delayLabel = when (bolus.insulinType) {
                            InsulinType.ULTRA_RAPIDA -> "onda +1,75h"
                            InsulinType.RAPIDA -> "onda +1,5h"
                            InsulinType.REGOLARE -> "onda +1,25h"
                        }
                        FilterChip(
                            selected = splitFpuBolus,
                            onClick = { onToggleSplitFpu?.invoke() },
                            label = {
                                Text(
                                    text = "Bolo diviso ($delayLabel)",
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            },
                        )
                    }
                    if (showCorrChip) {
                        FilterChip(
                            selected = includeCorrectionBolus,
                            onClick = { onToggleIncludeCorrection?.invoke() },
                            label = {
                                Text(
                                    text = "Correzione",
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            },
                        )
                    }
                    if (showZeroChip) {
                        FilterChip(
                            selected = false,
                            onClick = { onSetZeroBolus?.invoke() },
                            label = {
                                Text(
                                    text = "Simula 0 U",
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlycemicMealChartCanvas(
    simulation: GlycemicSimulationResult,
    targetMaxMgDl: Double,
    curveColor: Color,
    scrubbedIndex: Int?,
    onScrubIndexChange: (Int?) -> Unit,
) {
    val points = simulation.points
    if (points.size < 2) return

    val durationMin = simulation.durationMinutes.coerceAtLeast(60).toFloat()
    val targetBandColor = UgoSemanticColors.success.copy(alpha = 0.11f)
    val targetLineColor = UgoSemanticColors.success.copy(alpha = 0.65f)
    val hypoLineColor = MaterialTheme.colorScheme.error.copy(
        alpha = if (simulation.hasHypoRisk) 0.85f else 0.35f,
    )
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val fpCurveColor = UgoSemanticColors.protein
    val surfaceColor = MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onSurfaceVariant

    val minY = min(60.0, min(simulation.baselineMgDl, simulation.nadirMgDl) - 12.0).coerceAtLeast(35.0)
    val rawMaxY = max(targetMaxMgDl + 20.0, simulation.peakMgDl + 18.0)
    val maxY = max(rawMaxY, minY + 70.0)
    val ySpan = (maxY - minY).coerceAtLeast(1.0)
    val durationHours = (simulation.durationMinutes / 60).coerceAtLeast(4)

    var canvasWidthPx by remember { mutableStateOf(1f) }
    val curveReveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        curveReveal.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 720, easing = UgoMotion.FluidDecelerate),
        )
    }

    fun indexForOffsetX(x: Float): Int {
        val fraction = (x / canvasWidthPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
        return (fraction * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(178.dp)
                .onSizeChanged { canvasWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        onScrubIndexChange(indexForOffsetX(offset.x))
                    }
                }
                .pointerInput(points) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        onScrubIndexChange(indexForOffsetX(change.position.x))
                    }
                },
        ) {
            val revealFraction = curveReveal.value
            val padTop = 12.dp.toPx()
            val padBottom = 10.dp.toPx()
            val padHoriz = 6.dp.toPx()
            val chartW = (size.width - padHoriz * 2).coerceAtLeast(1f)
            val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)

            fun xForMin(minutes: Int): Float =
                padHoriz + (minutes.toFloat() / durationMin).coerceIn(0f, 1f) * chartW

            fun yForGlucose(mgDl: Double): Float {
                val norm = ((mgDl - minY) / ySpan).toFloat().coerceIn(0f, 1f)
                return padTop + chartH * (1f - norm)
            }

            // Target range shaded band (70 .. targetMaxMgDl)
            val bandTopY = yForGlucose(targetMaxMgDl)
            val bandBottomY = yForGlucose(70.0)
            if (bandBottomY > bandTopY) {
                drawRect(
                    color = targetBandColor,
                    topLeft = Offset(padHoriz, bandTopY),
                    size = Size(chartW, bandBottomY - bandTopY),
                )
            }

            // Hour grid lines (0h .. durationHours)
            (0..durationHours).forEach { hour ->
                val gx = xForMin(hour * 60)
                drawLine(
                    color = gridColor,
                    start = Offset(gx, padTop),
                    end = Offset(gx, padTop + chartH),
                    strokeWidth = 1.dp.toPx(),
                )
            }

            // Dashed upper threshold line (targetMaxMgDl)
            drawLine(
                color = targetLineColor,
                start = Offset(padHoriz, bandTopY),
                end = Offset(padHoriz + chartW, bandTopY),
                strokeWidth = 1.2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
            )

            // Dashed hypo threshold line (70 mg/dL)
            if (simulation.hasHypoRisk || simulation.nadirMgDl < 85.0 || simulation.insulinBolus != null) {
                drawLine(
                    color = hypoLineColor,
                    start = Offset(padHoriz, bandBottomY),
                    end = Offset(padHoriz + chartW, bandBottomY),
                    strokeWidth = if (simulation.hasHypoRisk) 1.4.dp.toPx() else 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
                )
            }

            val mainOffsets = points.map { pt ->
                Offset(xForMin(pt.minutesFromMeal), yForGlucose(pt.glucoseMgDl))
            }

            clipRect(right = size.width * revealFraction) {
                // Secondary dotted FPU curve (baseline + fatProteinDeltaMgDl) when fpuCount >= 0.5
                if (simulation.fpuCount >= 0.5) {
                    val fpOffsets = points.map { pt ->
                        Offset(xForMin(pt.minutesFromMeal), yForGlucose(simulation.baselineMgDl + pt.fatProteinDeltaMgDl))
                    }
                    val fpPath = buildSmoothCurvePath(fpOffsets)
                    drawPath(
                        path = fpPath,
                        color = fpCurveColor.copy(alpha = 0.85f),
                        style = Stroke(
                            width = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
                        ),
                    )
                }

                // Main smooth cubic Bézier glucose curve + honest variability band (±14% noto, ±22% stimato)
                val spreadFraction = if (simulation.hasEstimatedGiFoods) 0.22 else 0.14
                val upperOffsets = points.map { pt ->
                    val delta = pt.glucoseMgDl - simulation.baselineMgDl
                    val bandMgDl = if (abs(delta) < 1.0) pt.glucoseMgDl else pt.glucoseMgDl + abs(delta) * spreadFraction
                    Offset(xForMin(pt.minutesFromMeal), yForGlucose(bandMgDl))
                }
                val lowerOffsets = points.map { pt ->
                    val delta = pt.glucoseMgDl - simulation.baselineMgDl
                    val bandMgDl = if (abs(delta) < 1.0) pt.glucoseMgDl else (pt.glucoseMgDl - abs(delta) * spreadFraction).coerceAtLeast(40.0)
                    Offset(xForMin(pt.minutesFromMeal), yForGlucose(bandMgDl))
                }
                val bandPath = Path().apply {
                    val topCurve = buildSmoothCurvePath(upperOffsets)
                    addPath(topCurve)
                    for (i in lowerOffsets.lastIndex downTo 0) {
                        lineTo(lowerOffsets[i].x, lowerOffsets[i].y)
                    }
                    close()
                }
                drawPath(
                    path = bandPath,
                    color = curveColor.copy(alpha = 0.13f),
                )
                val linePath = buildSmoothCurvePath(mainOffsets)
                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(mainOffsets.last().x, padTop + chartH)
                    lineTo(mainOffsets.first().x, padTop + chartH)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(curveColor.copy(alpha = 0.18f), curveColor.copy(alpha = 0.01f)),
                        startY = padTop,
                        endY = padTop + chartH,
                    ),
                )
                drawPath(
                    path = linePath,
                    color = curveColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )

                // Peak marker dot
                val peakOffset = Offset(xForMin(simulation.peakTimeMinutes), yForGlucose(simulation.peakMgDl))
                drawCircle(color = surfaceColor, radius = 6.dp.toPx(), center = peakOffset)
                drawCircle(color = curveColor, radius = 4.dp.toPx(), center = peakOffset)

                // Nadir hypo marker dot when hypoglycemia risk exists
                if (simulation.hasHypoRisk) {
                    val nadirOffset = Offset(xForMin(simulation.nadirTimeMinutes), yForGlucose(simulation.nadirMgDl))
                    drawCircle(color = surfaceColor, radius = 6.dp.toPx(), center = nadirOffset)
                    drawCircle(color = hypoLineColor.copy(alpha = 1f), radius = 4.dp.toPx(), center = nadirOffset)
                }
            }

            // Interactive scrub indicator line & active dot
            if (scrubbedIndex != null && scrubbedIndex in mainOffsets.indices) {
                val scrubOffset = mainOffsets[scrubbedIndex]
                drawLine(
                    color = curveColor.copy(alpha = 0.7f),
                    start = Offset(scrubOffset.x, padTop),
                    end = Offset(scrubOffset.x, padTop + chartH),
                    strokeWidth = 1.5.dp.toPx(),
                )
                drawCircle(color = surfaceColor, radius = 7.dp.toPx(), center = scrubOffset)
                drawCircle(color = curveColor, radius = 5.dp.toPx(), center = scrubOffset)
            }
        }

        // Subtle target label inside top-right corner of chart
        Text(
            text = "Target 70–${targetMaxMgDl.roundToInt()}",
            style = MaterialTheme.typography.labelSmall,
            color = textColor.copy(alpha = 0.8f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 6.dp, top = 2.dp),
        )
    }
}

/**
 * Scheda compatta della timeline glicemica giornaliera multi-pasto per Cronologia.
 */
@Composable
fun DailyGlycemicTimelineCard(
    timeline: DailyGlycemicTimeline,
    onOpenSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    if (timeline.points.size < 2) return

    var scrubbedIndex by remember(timeline.points) { mutableStateOf<Int?>(null) }
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.ITALIAN) }
    val overTarget = timeline.peakMgDl > timeline.targetMaxMgDl
    val curveColor = when {
        timeline.hasHypoRisk -> MaterialTheme.colorScheme.error
        overTarget -> UgoSemanticColors.warning
        else -> UgoSemanticColors.success
    }

    UgoCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = curveColor.copy(alpha = 0.25f),
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Timeline glicemica di oggi",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Picco ${timeline.peakMgDl.roundToInt()} mg/dL · GL totale ${"%.1f".format(Locale.ITALIAN, timeline.totalDailyGl)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (onOpenSettings != null) {
                TextButton(
                    onClick = onOpenSettings,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text("Profilo")
                }
            }
        }

        val activePoint = scrubbedIndex?.let { timeline.points.getOrNull(it) }
        if (activePoint != null) {
            Text(
                text = "${timeFormat.format(Date(activePoint.epochMillis))} · ${activePoint.glucoseMgDl.roundToInt()} mg/dL",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = curveColor,
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        val points = timeline.points
        val startMs = points.first().epochMillis
        val endMs = points.last().epochMillis
        val spanMs = (endMs - startMs).coerceAtLeast(1L).toDouble()
        val minY = min(60.0, points.minOf { it.glucoseMgDl } - 10.0).coerceAtLeast(35.0)
        val maxY = max(timeline.targetMaxMgDl + 20.0, timeline.peakMgDl + 15.0)
        val ySpan = (maxY - minY).coerceAtLeast(1.0)

        val targetBandColor = UgoSemanticColors.success.copy(alpha = 0.11f)
        val targetLineColor = UgoSemanticColors.success.copy(alpha = 0.6f)
        val hypoLineColor = MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
        val markerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
        val surfaceColor = MaterialTheme.colorScheme.surface
        var canvasWidthPx by remember { mutableStateOf(1f) }
        val timelineReveal = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            timelineReveal.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 720, easing = UgoMotion.FluidDecelerate),
            )
        }

        fun indexForOffsetX(x: Float): Int {
            val fraction = (x / canvasWidthPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
            return (fraction * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .onSizeChanged { canvasWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        scrubbedIndex = indexForOffsetX(offset.x)
                    }
                }
                .pointerInput(points) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        scrubbedIndex = indexForOffsetX(change.position.x)
                    }
                },
        ) {
            val revealFraction = timelineReveal.value
            val padTop = 8.dp.toPx()
            val padBottom = 6.dp.toPx()
            val padHoriz = 6.dp.toPx()
            val chartW = (size.width - padHoriz * 2).coerceAtLeast(1f)
            val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)

            fun xForEpoch(epochMillis: Long): Float =
                padHoriz + (((epochMillis - startMs) / spanMs).toFloat().coerceIn(0f, 1f)) * chartW

            fun yForGlucose(mgDl: Double): Float {
                val norm = ((mgDl - minY) / ySpan).toFloat().coerceIn(0f, 1f)
                return padTop + chartH * (1f - norm)
            }

            val bandTopY = yForGlucose(timeline.targetMaxMgDl)
            val bandBottomY = yForGlucose(70.0)
            if (bandBottomY > bandTopY) {
                drawRect(
                    color = targetBandColor,
                    topLeft = Offset(padHoriz, bandTopY),
                    size = Size(chartW, bandBottomY - bandTopY),
                )
            }
            drawLine(
                color = targetLineColor,
                start = Offset(padHoriz, bandTopY),
                end = Offset(padHoriz + chartW, bandTopY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
            )
            if (timeline.hasHypoRisk) {
                drawLine(
                    color = hypoLineColor,
                    start = Offset(padHoriz, bandBottomY),
                    end = Offset(padHoriz + chartW, bandBottomY),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
                )
            }

            // Meal time vertical markers
            timeline.mealMarkers.forEach { (mealEpoch, _) ->
                val mx = xForEpoch(mealEpoch)
                drawLine(
                    color = markerColor,
                    start = Offset(mx, padTop),
                    end = Offset(mx, padTop + chartH),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f)),
                )
            }

            val offsets = points.map { pt -> Offset(xForEpoch(pt.epochMillis), yForGlucose(pt.glucoseMgDl)) }
            clipRect(right = size.width * revealFraction) {
                val linePath = buildSmoothCurvePath(offsets)
                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(offsets.last().x, padTop + chartH)
                    lineTo(offsets.first().x, padTop + chartH)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(curveColor.copy(alpha = 0.25f), curveColor.copy(alpha = 0.02f)),
                        startY = padTop,
                        endY = padTop + chartH,
                    ),
                )
                drawPath(
                    path = linePath,
                    color = curveColor,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            scrubbedIndex?.let { idx ->
                if (idx in offsets.indices) {
                    val scrubOffset = offsets[idx]
                    drawLine(
                        color = curveColor.copy(alpha = 0.7f),
                        start = Offset(scrubOffset.x, padTop),
                        end = Offset(scrubOffset.x, padTop + chartH),
                        strokeWidth = 1.5.dp.toPx(),
                    )
                    drawCircle(color = surfaceColor, radius = 6.dp.toPx(), center = scrubOffset)
                    drawCircle(color = curveColor, radius = 4.dp.toPx(), center = scrubOffset)
                }
            }
        }

        // Meal markers summary row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = timeFormat.format(Date(startMs)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${timeline.mealMarkers.size} ${if (timeline.mealMarkers.size == 1) "pasto" else "pasti"} oggi",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = timeFormat.format(Date(endMs)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun formatInsulinUnits(units: Double): String = "%.1f".format(Locale.ITALIAN, units)

private fun formatCompactNumber(value: Double): String =
    if (abs(value - value.roundToInt()) < 0.05) value.roundToInt().toString()
    else "%.1f".format(Locale.ITALIAN, value)

private fun formatDelayHours(minutes: Int): String =
    if (minutes % 60 == 0) "${minutes / 60}h" else "%.1fh".format(Locale.ITALIAN, minutes / 60.0)

private fun buildSmoothCurvePath(points: List<Offset>): Path = Path().apply {
    if (points.isEmpty()) return@apply
    moveTo(points.first().x, points.first().y)
    for (i in 0 until points.lastIndex) {
        val p0 = points[i]
        val p1 = points[i + 1]
        val midX = (p0.x + p1.x) / 2f
        cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
    }
}

@Composable
private fun GlycemicMiniMetric(
    label: String,
    value: String,
    unit: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (unit.isNotBlank()) "$value $unit" else value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BaselineStepButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        color = if (enabled) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (enabled) 0.75f else 0.3f),
        ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun PerFoodGlycemicRow(item: FoodGlycemicBreakdown) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = item.foodName,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${item.weightG.roundToInt()} g · CHO ${"%.1f".format(Locale.ITALIAN, item.choG)} g",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Text(
                    text = if (item.isGiEstimated) "IG ${item.gi} · stimato" else "IG ${item.gi}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            ) {
                Text(
                    text = "GL ${"%.1f".format(Locale.ITALIAN, item.glycemicLoad)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
}

@Composable
private fun LegendSwatch(
    color: Color,
    label: String,
    dashed: Boolean,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (dashed) {
            Canvas(modifier = Modifier.width(14.dp).height(4.dp)) {
                drawLine(
                    color = color,
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 3f)),
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

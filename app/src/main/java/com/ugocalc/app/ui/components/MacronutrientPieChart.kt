package com.ugocalc.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ugocalc.app.ui.theme.UgoSemanticColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MacronutrientPieChart(
    choPercent: Double,
    grassiPercent: Double,
    modifier: Modifier = Modifier,
    choGrams: Double = 0.0,
    grassiGrams: Double? = null,
    proteinePercent: Double = 0.0,
    proteineGrams: Double? = null,
) {
    val safeCho = choPercent.coerceIn(0.0, 100.0)
    val safeGrassi = grassiPercent.coerceIn(0.0, 100.0)
    val safeProteine = proteinePercent.coerceIn(0.0, 100.0)
    val total = safeCho + safeGrassi + safeProteine
    val hasData = total > 0.0

    var targetProgress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(hasData) {
        targetProgress = if (hasData) 1f else 0f
    }
    val sweepProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 640, easing = FastOutSlowInEasing),
        label = "apple_health_macro_ring",
    )

    val choColor = UgoSemanticColors.cho
    val grassiColor = UgoSemanticColors.fat
    val proteineColor = UgoSemanticColors.protein
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    val normCho = if (hasData) safeCho / total * 100.0 else 0.0
    val normProt = if (hasData) safeProteine / total * 100.0 else 0.0
    val normGrassi = if (hasData) safeGrassi / total * 100.0 else 0.0

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(152.dp),
        ) {
            Canvas(modifier = Modifier.size(152.dp)) {
                val strokeWidth = 17.dp.toPx()
                val inset = strokeWidth / 2f + 4.dp.toPx()
                val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                val topLeft = Offset(inset, inset)

                // Anello di base Apple Health sempre visibile
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )

                if (hasData && sweepProgress > 0.01f) {
                    val choFraction = (safeCho / total).toFloat().coerceIn(0f, 1f)
                    val proteineFraction = (safeProteine / total).toFloat().coerceIn(0f, 1f)
                    val grassiFraction = (safeGrassi / total).toFloat().coerceIn(0f, 1f)
                    val segments = buildList {
                        if (choFraction > 0.005f) add(choFraction to choColor)
                        if (proteineFraction > 0.005f) add(proteineFraction to proteineColor)
                        if (grassiFraction > 0.005f) add(grassiFraction to grassiColor)
                    }
                    val totalSweep = 360f * sweepProgress
                    val gap = if (segments.size > 1) 5f else 0f
                    val cap = if (segments.size == 1) StrokeCap.Round else StrokeCap.Butt
                    var currentStart = -90f
                    segments.forEach { (fraction, color) ->
                        val rawSweep = fraction * totalSweep
                        val drawSweep = (rawSweep - gap).coerceAtLeast(1.5f)
                        drawArc(
                            color = color,
                            startAngle = currentStart + gap / 2f,
                            sweepAngle = drawSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = cap),
                        )
                        currentStart += rawSweep
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (hasData) {
                    Text(
                        text = "${"%.0f".format(normCho)}%",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = if (choGrams > 0.0) "${formatCompactGrams(choGrams)} CHO" else "CHO",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = choColor,
                        textAlign = TextAlign.Center,
                    )
                } else {
                    Text(
                        text = "—",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppleHealthMacroLegendItem(
                label = "CHO",
                percent = normCho,
                grams = choGrams.takeIf { it > 0.0 },
                color = choColor,
                modifier = Modifier.weight(1f),
            )
            if (safeProteine > 0.0 || proteineGrams != null) {
                AppleHealthMacroLegendItem(
                    label = "Proteine",
                    percent = normProt,
                    grams = proteineGrams?.takeIf { it > 0.0 },
                    color = proteineColor,
                    modifier = Modifier.weight(1f),
                )
            }
            AppleHealthMacroLegendItem(
                label = "Grassi",
                percent = normGrassi,
                grams = grassiGrams?.takeIf { it > 0.0 },
                color = grassiColor,
                modifier = Modifier.weight(1f),
            )
        }

        if (!hasData) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Nessun dato disponibile",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AppleHealthMacroLegendItem(
    label: String,
    percent: Double,
    grams: Double?,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Text(
            text = "${"%.0f".format(percent)}%",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        if (grams != null) {
            Text(
                text = formatCompactGrams(grams),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

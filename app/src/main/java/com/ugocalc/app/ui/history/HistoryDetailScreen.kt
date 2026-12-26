package com.ugocalc.app.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ugocalc.app.domain.glycemic.GlycemicIndexResolver
import com.ugocalc.app.domain.inference.model.SessionMode
import com.ugocalc.app.domain.model.CalculatedFoodLine
import com.ugocalc.app.ui.components.AnimatedMetricValue
import com.ugocalc.app.ui.components.BannerTone
import com.ugocalc.app.ui.components.CompactMacroSummaryRow
import com.ugocalc.app.ui.components.EditorialDetailScaffold
import com.ugocalc.app.ui.components.FloatingCircleIconButton
import com.ugocalc.app.ui.components.FloatingSplitPillActions
import com.ugocalc.app.ui.components.GlycemicCurveCard
import com.ugocalc.app.ui.components.MacroProgressBarRow
import com.ugocalc.app.ui.components.MacroProgressRing
import com.ugocalc.app.ui.components.StatusBanner
import com.ugocalc.app.ui.components.UgoCard
import com.ugocalc.app.ui.components.UgoConfirmDialog
import com.ugocalc.app.ui.components.UgoSectionHeader
import com.ugocalc.app.ui.components.fluidReveal
import com.ugocalc.app.ui.components.formatMealShareSummary
import com.ugocalc.app.ui.components.isDarkSurfaceTheme
import com.ugocalc.app.ui.components.shareText
import com.ugocalc.app.ui.theme.UgoSemanticColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val detailDateFormat = SimpleDateFormat("d MMM yyyy · HH:mm", Locale.ITALIAN)

/** Dettaglio espandibile per ciascun alimento (§2.4 punto 6), riaperto da una voce di Cronologia. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HistoryDetailScreen(
    onBack: () -> Unit,
    onOpenV2Details: (Long) -> Unit,
    onOpenGlycemicSettings: () -> Unit = {},
    viewModel: HistoryDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val macroSum = uiState.totalChoG + uiState.totalProteineG + uiState.totalGrassiG
    val hasData = macroSum > 0.0
    val totalMacroEnergy = (uiState.totalChoG * 4.0 + uiState.totalProteineG * 4.0 + uiState.totalGrassiG * 9.0).coerceAtLeast(1.0)
    val choPercent = if (hasData) uiState.totalChoG / macroSum * 100.0 else 0.0
    val proteinePercent = if (hasData) uiState.totalProteineG / macroSum * 100.0 else 0.0
    val grassiPercent = if (hasData) (100.0 - choPercent - proteinePercent).coerceIn(0.0, 100.0) else 0.0
    val kcalEstimate = (uiState.totalChoG * 4.0 + uiState.totalGrassiG * 9.0 + uiState.totalProteineG * 4.0).roundToInt()
    val isRistorante = uiState.sessionMode == SessionMode.RISTORANTE.name
    val resolvedGl = uiState.glycemicSimulation?.totalGlycemicLoad
        ?: uiState.glycemicLoad.takeIf { it > 0.0 }
    val canShare = uiState.lines.isNotEmpty() || uiState.foodTitle.isNotBlank() ||
        uiState.totalChoG > 0.0 || uiState.totalGrassiG > 0.0 || uiState.totalProteineG > 0.0

    EditorialDetailScaffold(
        title = uiState.foodTitle.ifBlank { "Dettaglio pasto" },
        onBack = onBack,
        trailing = {
            val onShare: () -> Unit = {
                val mealTitle = uiState.foodTitle.ifBlank { "Pasto UgoCalc" }
                val dateText = uiState.analyzedAtEpochMillis?.let { detailDateFormat.format(Date(it)) }
                val modeText = uiState.sessionMode.takeIf { it.isNotBlank() }?.let {
                    if (isRistorante) "Ristorante" else "Casa"
                }
                val summary = formatMealShareSummary(
                    title = mealTitle,
                    totalChoG = uiState.totalChoG,
                    totalGrassiG = uiState.totalGrassiG,
                    lines = uiState.lines,
                    totalProteineG = uiState.totalProteineG,
                    estimatedKcal = kcalEstimate,
                    glycemicLoad = resolvedGl,
                    sessionModeLabel = modeText,
                    dateLabel = dateText,
                )
                shareText(context, mealTitle, summary)
            }
            if (canShare) {
                FloatingSplitPillActions(
                    leftIcon = Icons.Default.Share,
                    leftDescription = "Condividi riepilogo pasto",
                    onLeftClick = onShare,
                    rightIcon = Icons.Default.Delete,
                    rightDescription = "Elimina analisi",
                    onRightClick = { showDeleteConfirm = true },
                    rightActive = true,
                    activeColor = MaterialTheme.colorScheme.error,
                )
            } else {
                FloatingCircleIconButton(
                    icon = Icons.Default.Delete,
                    contentDescription = "Elimina analisi",
                    onClick = { showDeleteConfirm = true },
                    contentColor = MaterialTheme.colorScheme.error,
                    size = 40.dp,
                )
            }
        },
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "hero_nutrition") {
                UgoCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fluidReveal(index = 0),
                    shape = RoundedCornerShape(26.dp),
                    contentPadding = PaddingValues(20.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        uiState.analyzedAtEpochMillis?.let { millis ->
                            Text(
                                text = detailDateFormat.format(Date(millis)),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (uiState.sessionMode.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isRistorante) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isRistorante) Icons.Default.Restaurant else Icons.Default.Home,
                                        contentDescription = null,
                                        tint = if (isRistorante) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = if (isRistorante) "Ristorante" else "Casa",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isRistorante) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "CARBOIDRATI TOTALI",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                AnimatedMetricValue(
                                    targetValue = uiState.totalChoG.toFloat(),
                                    decimals = 1,
                                    style = MaterialTheme.typography.displayMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "g",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = UgoSemanticColors.cho,
                                    modifier = Modifier.padding(bottom = 6.dp),
                                )
                            }
                            Text(
                                text = buildString {
                                    append("~$kcalEstimate kcal")
                                    if (resolvedGl != null && resolvedGl > 0.0) {
                                        append(" · GL ${"%.1f".format(Locale.ITALIAN, resolvedGl)}")
                                    }
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }

                        MacroProgressRing(
                            choG = uiState.totalChoG,
                            grassiG = uiState.totalGrassiG,
                            proteineG = uiState.totalProteineG,
                            estimatedKcal = kcalEstimate,
                            dailyKcalTarget = kcalEstimate.coerceAtLeast(1),
                            size = 90.dp,
                            strokeWidth = 9.dp,
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        MacroProgressBarRow(
                            label = "Carboidrati",
                            grams = uiState.totalChoG,
                            decimals = 1,
                            fraction = if (hasData) ((uiState.totalChoG * 4.0) / totalMacroEnergy).toFloat() else 0f,
                            percentLabel = if (hasData) "${choPercent.roundToInt()}%" else null,
                            accentColor = UgoSemanticColors.cho,
                            delayMillis = 0,
                        )
                        MacroProgressBarRow(
                            label = "Proteine",
                            grams = uiState.totalProteineG,
                            decimals = 1,
                            fraction = if (hasData) ((uiState.totalProteineG * 4.0) / totalMacroEnergy).toFloat() else 0f,
                            percentLabel = if (hasData) "${proteinePercent.roundToInt()}%" else null,
                            accentColor = UgoSemanticColors.protein,
                            delayMillis = 80,
                        )
                        MacroProgressBarRow(
                            label = "Grassi",
                            grams = uiState.totalGrassiG,
                            decimals = 1,
                            fraction = if (hasData) ((uiState.totalGrassiG * 9.0) / totalMacroEnergy).toFloat() else 0f,
                            percentLabel = if (hasData) "${grassiPercent.roundToInt()}%" else null,
                            accentColor = UgoSemanticColors.fat,
                            delayMillis = 160,
                        )
                    }

                    if (uiState.modelNames.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            uiState.modelNames.forEach { modelName ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                ) {
                                    Text(
                                        text = modelName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }

                    uiState.v2Record?.let { record ->
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = { onOpenV2Details(record.id) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Science,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("Mostra analisi V2 (Shadow)", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            uiState.glycemicSimulation?.let { simulation ->
                item(key = "glycemic_curve") {
                    Box(modifier = Modifier.fluidReveal(index = 1)) {
                        GlycemicCurveCard(
                            simulation = simulation,
                            targetMaxMgDl = uiState.targetPostPrandialMaxMgDl,
                            onAdjustBaseline = viewModel::adjustBaselineBy,
                            onSetBaseline = viewModel::setPreMealGlucose,
                            onAdjustInsulin = viewModel::adjustInsulinBy,
                            onSetManualInsulin = viewModel::setManualInsulinUnits,
                            includeCorrectionBolus = uiState.includeCorrectionBolus,
                            onToggleIncludeCorrection = viewModel::toggleIncludeCorrectionBolus,
                            includeFpuBolus = uiState.includeFpuBolus,
                            onToggleIncludeFpu = viewModel::toggleIncludeFpuBolus,
                            splitFpuBolus = uiState.splitFpuBolus,
                            onToggleSplitFpu = viewModel::toggleSplitFpuBolus,
                            onOpenGlycemicSettings = onOpenGlycemicSettings,
                        )
                    }
                }
            }

            item(key = "breakdown_header") {
                UgoSectionHeader(
                    title = "Dettaglio alimenti (${uiState.lines.size})",
                    subtitle = if (uiState.lines.size == 1) "1 elemento analizzato" else "${uiState.lines.size} elementi analizzati",
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            itemsIndexed(uiState.lines, key = { idx, line -> "${idx}_${line.recognizedFood.nome}" }) { idx, line ->
                Box(
                    modifier = Modifier
                        .animateItem()
                        .fluidReveal(index = (idx + 2).coerceAtMost(5)),
                ) {
                    HistoryFoodLineCard(line = line)
                }
            }
        }
    }

    if (showDeleteConfirm) {
        UgoConfirmDialog(
            title = "Elimina analisi",
            message = "Vuoi eliminare \"${uiState.foodTitle.ifBlank { "questa analisi" }}\" dalla cronologia?",
            confirmLabel = "Elimina",
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteEntry(onDeleted = onBack)
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}

@Composable
private fun HistoryFoodLineCard(line: CalculatedFoodLine) {
    UgoCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        borderColor = if (line.isExcluded) {
            MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDarkSurfaceTheme()) 0.45f else 0.35f)
        },
        contentPadding = PaddingValues(15.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = line.recognizedFood.nome,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Text(
                    text = if (line.recognizedFood.isTrascurabile) {
                        "trascurabile"
                    } else {
                        "${line.recognizedFood.pesoStimatoG.roundToInt()} g"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        if (line.isExcluded) {
            Spacer(modifier = Modifier.height(8.dp))
            StatusBanner(
                icon = Icons.Default.Warning,
                title = "Escluso dal totale",
                subtitle = "Nessuna corrispondenza trovata in tabella",
                tone = BannerTone.ERROR,
            )
        } else {
            Spacer(modifier = Modifier.height(8.dp))
            val lineGl = line.tableEntry?.takeIf { line.choContributionG > 0.0 }?.let { entry ->
                GlycemicIndexResolver.resolve(entry).gi * line.choContributionG / 100.0
            }
            CompactMacroSummaryRow(
                choG = line.choContributionG,
                proteineG = line.proteineContributionG,
                grassiG = line.grassiContributionG,
                glycemicLoad = lineGl,
                showDecimals = true,
            )
            line.tableEntry?.nome?.takeIf { !it.equals(line.recognizedFood.nome, ignoreCase = true) }?.let { matchedName ->
                Text(
                    text = "Tabella: $matchedName",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

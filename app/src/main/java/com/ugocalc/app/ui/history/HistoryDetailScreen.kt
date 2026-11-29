package com.ugocalc.app.ui.history

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ugocalc.app.domain.glycemic.GlycemicIndexResolver
import com.ugocalc.app.domain.inference.model.SessionMode
import com.ugocalc.app.domain.model.CalculatedFoodLine
import com.ugocalc.app.domain.model.NormalizedFoodEntry
import com.ugocalc.app.ui.components.BannerTone
import com.ugocalc.app.ui.components.EditorialDetailScaffold
import com.ugocalc.app.ui.components.FloatingCircleIconButton
import com.ugocalc.app.ui.components.FloatingSplitPillActions
import com.ugocalc.app.ui.components.FoodSearchPicker
import com.ugocalc.app.ui.components.GlycemicCurveCard
import com.ugocalc.app.ui.components.MacroMetricTile
import com.ugocalc.app.ui.components.MacroPill
import com.ugocalc.app.ui.components.MacronutrientPieChart
import com.ugocalc.app.ui.components.StatusBanner
import com.ugocalc.app.ui.components.UgoCard
import com.ugocalc.app.ui.components.UgoConfirmDialog
import com.ugocalc.app.ui.components.UgoSectionHeader
import com.ugocalc.app.ui.components.formatMealShareSummary
import com.ugocalc.app.ui.components.shareText
import com.ugocalc.app.ui.theme.UgoSemanticColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val detailDateFormat = SimpleDateFormat("d MMM yyyy · HH:mm", Locale.ITALIAN)

/** Dettaglio pasto stile Apple Health con riabbinamento 1-tap, picker inline ed etichetta crudo. */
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
    var expandedPickerIndex by remember { mutableStateOf<Int?>(null) }

    val macroSum = uiState.totalChoG + uiState.totalProteineG + uiState.totalGrassiG
    val choPercent = if (macroSum > 0) uiState.totalChoG / macroSum * 100.0 else 0.0
    val proteinePercent = if (macroSum > 0) uiState.totalProteineG / macroSum * 100.0 else 0.0
    val grassiPercent = if (macroSum > 0) (100.0 - choPercent - proteinePercent).coerceIn(0.0, 100.0) else 0.0
    val kcalEstimate = (uiState.totalChoG * 4.0 + uiState.totalGrassiG * 9.0 + uiState.totalProteineG * 4.0).roundToInt()
    val isRistorante = uiState.sessionMode == SessionMode.RISTORANTE.name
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
                    glycemicLoad = uiState.glycemicSimulation?.totalGlycemicLoad
                        ?: uiState.glycemicLoad.takeIf { it > 0.0 },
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
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "hero_nutrition") {
                UgoCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(18.dp),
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
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (uiState.sessionMode.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isRistorante) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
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
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = if (isRistorante) "Ristorante" else "Casa",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isRistorante) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    MacronutrientPieChart(
                        choPercent = choPercent,
                        grassiPercent = grassiPercent,
                        proteinePercent = proteinePercent,
                        choGrams = uiState.totalChoG,
                        grassiGrams = uiState.totalGrassiG,
                        proteineGrams = uiState.totalProteineG,
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MacroMetricTile(
                            label = "CHO",
                            value = "%.1f".format(uiState.totalChoG),
                            unit = "g",
                            accentColor = UgoSemanticColors.cho,
                            modifier = Modifier.weight(1f),
                        )
                        MacroMetricTile(
                            label = "Proteine",
                            value = "%.1f".format(uiState.totalProteineG),
                            unit = "g",
                            accentColor = UgoSemanticColors.protein,
                            modifier = Modifier.weight(1f),
                        )
                        MacroMetricTile(
                            label = "Grassi",
                            value = "%.1f".format(uiState.totalGrassiG),
                            unit = "g",
                            accentColor = UgoSemanticColors.fat,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        MacroPill(
                            label = "Energia",
                            value = "~$kcalEstimate kcal",
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        )
                        val glValue = uiState.glycemicSimulation?.totalGlycemicLoad
                            ?: uiState.glycemicLoad.takeIf { it > 0.0 }
                        if (glValue != null && glValue > 0.0) {
                            MacroPill(
                                label = "GL",
                                value = "%.1f".format(Locale.ITALIAN, glValue),
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    if (uiState.modelNames.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            uiState.modelNames.forEach { modelName ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                ) {
                                    Text(
                                        text = modelName,
                                        style = MaterialTheme.typography.labelSmall,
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
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Science,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("Mostra analisi V2 (Shadow)")
                        }
                    }
                }
            }

            uiState.glycemicSimulation?.let { simulation ->
                item(key = "glycemic_curve") {
                    GlycemicCurveCard(
                        simulation = simulation,
                        targetMaxMgDl = uiState.targetPostPrandialMaxMgDl,
                        onAdjustBaseline = viewModel::adjustBaselineBy,
                        onOpenGlycemicSettings = onOpenGlycemicSettings,
                    )
                }
            }

            uiState.rematchFeedback?.let { feedback ->
                item(key = "rematch_feedback") {
                    StatusBanner(
                        icon = Icons.Default.CheckCircle,
                        title = feedback,
                        subtitle = "",
                        tone = BannerTone.SUCCESS,
                        actionLabel = "OK",
                        onAction = viewModel::dismissRematchFeedback,
                    )
                }
            }

            if (uiState.excludedCount > 0) {
                item(key = "rematch_excluded_banner") {
                    UgoCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = UgoSemanticColors.warning.copy(alpha = 0.35f),
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = UgoSemanticColors.warning,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (uiState.excludedCount == 1) {
                                        "1 alimento escluso dal totale"
                                    } else {
                                        "${uiState.excludedCount} alimenti esclusi dal totale"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Riabbina in 1 tocco con la Tabella CREA e gli alias italiani oppure scegli inline.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { viewModel.rematchAllExcluded() },
                            enabled = !uiState.isRematching,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (uiState.isRematching) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Riabbinamento in corso…")
                            } else {
                                Icon(
                                    imageVector = Icons.Default.AutoFixHigh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Riabbina automaticamente (1-tap)")
                            }
                        }
                    }
                }
            }

            item(key = "breakdown_header") {
                UgoSectionHeader(
                    title = "Dettaglio alimenti",
                    subtitle = "${uiState.lines.size} elementi analizzati",
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp),
                )
            }

            itemsIndexed(uiState.lines, key = { idx, line -> "${idx}_${line.recognizedFood.nome}" }) { index, line ->
                HistoryFoodLineCard(
                    line = line,
                    isRematching = uiState.isRematching,
                    isPickerExpanded = expandedPickerIndex == index,
                    onRematchOneTap = { viewModel.rematchSingleLine(index) },
                    onTogglePicker = {
                        expandedPickerIndex = if (expandedPickerIndex == index) null else index
                    },
                    onSelectEntry = { selected ->
                        viewModel.applyManualMatch(index, selected)
                        expandedPickerIndex = null
                    },
                )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HistoryFoodLineCard(
    line: CalculatedFoodLine,
    isRematching: Boolean,
    isPickerExpanded: Boolean,
    onRematchOneTap: () -> Unit,
    onTogglePicker: () -> Unit,
    onSelectEntry: (NormalizedFoodEntry) -> Unit,
) {
    val isRawWeight = line.isRawWeightBasis && !line.recognizedFood.isTrascurabile
    val weightText = if (line.recognizedFood.isTrascurabile) {
        "trascurabile"
    } else if (isRawWeight) {
        "${line.recognizedFood.pesoStimatoG.roundToInt()} g crudo"
    } else {
        "${line.recognizedFood.pesoStimatoG.roundToInt()} g"
    }

    UgoCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (line.isExcluded) {
            MaterialTheme.colorScheme.error.copy(alpha = 0.40f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        },
        contentPadding = PaddingValues(14.dp),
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
                modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isRawWeight) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
            ) {
                Text(
                    text = weightText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isRawWeight) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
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
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = onRematchOneTap,
                    enabled = !isRematching,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoFixHigh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Riabbina", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onTogglePicker,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isPickerExpanded) "Chiudi picker" else "Scegli in tabella", maxLines = 1)
                }
            }
        } else {
            line.tableEntry?.nome?.takeIf { !it.equals(line.recognizedFood.nome, ignoreCase = true) }?.let { matchedName ->
                Text(
                    text = "Tabella: $matchedName",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MacroPill(
                    label = "CHO",
                    value = "${"%.1f".format(line.choContributionG)} g",
                    containerColor = UgoSemanticColors.choContainer,
                    contentColor = UgoSemanticColors.onChoContainer,
                )
                MacroPill(
                    label = "Prot",
                    value = "${"%.1f".format(line.proteineContributionG)} g",
                    containerColor = UgoSemanticColors.proteinContainer,
                    contentColor = UgoSemanticColors.onProteinContainer,
                )
                MacroPill(
                    label = "Grassi",
                    value = "${"%.1f".format(line.grassiContributionG)} g",
                    containerColor = UgoSemanticColors.fatContainer,
                    contentColor = UgoSemanticColors.onFatContainer,
                )
                line.tableEntry?.takeIf { line.choContributionG > 0.0 }?.let { entry ->
                    val resolvedGi = GlycemicIndexResolver.resolve(entry)
                    val lineGl = resolvedGi.gi * line.choContributionG / 100.0
                    MacroPill(
                        label = "GL",
                        value = "%.1f".format(Locale.ITALIAN, lineGl),
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = onTogglePicker,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isPickerExpanded) "Chiudi ricerca" else "Cambia abbinamento",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = isPickerExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
            ) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Abbina \"${line.recognizedFood.nome}\"",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = onTogglePicker,
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Chiudi picker inline",
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        FoodSearchPicker(
                            onSelect = onSelectEntry,
                            initialQuery = line.recognizedFood.nome,
                        )
                    }
                }
            }
        }
    }
}

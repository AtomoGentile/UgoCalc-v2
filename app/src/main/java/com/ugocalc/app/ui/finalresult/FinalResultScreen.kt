package com.ugocalc.app.ui.finalresult

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ugocalc.app.domain.glycemic.GlycemicIndexResolver
import com.ugocalc.app.domain.model.AnalysisTotals
import com.ugocalc.app.domain.model.CalculatedFoodLine
import com.ugocalc.app.domain.model.NormalizedFoodEntry
import com.ugocalc.app.domain.model.OnlineFoodResearchResult
import com.ugocalc.app.domain.model.OnlineResearchReliability
import com.ugocalc.app.ui.components.AnimatedMetricValue
import com.ugocalc.app.ui.components.BannerTone
import com.ugocalc.app.ui.components.CompactMacroSummaryRow
import com.ugocalc.app.ui.components.EditorialDetailScaffold
import com.ugocalc.app.ui.components.FloatingCircleIconButton
import com.ugocalc.app.ui.components.FloatingSplitPillActions
import com.ugocalc.app.ui.components.FoodSearchPicker
import com.ugocalc.app.ui.components.GlycemicCurveCard
import com.ugocalc.app.ui.components.MacroPill
import com.ugocalc.app.ui.components.MacroProgressBarRow
import com.ugocalc.app.ui.components.MacroProgressRing
import com.ugocalc.app.ui.components.StatusBanner
import com.ugocalc.app.ui.components.UgoCard
import com.ugocalc.app.ui.components.UgoModalDialog
import com.ugocalc.app.ui.components.UgoMotion
import com.ugocalc.app.ui.components.UgoSectionHeader
import com.ugocalc.app.ui.components.fluidReveal
import com.ugocalc.app.ui.components.formatMealShareSummary
import com.ugocalc.app.ui.components.isDarkSurfaceTheme
import com.ugocalc.app.ui.components.shareText
import com.ugocalc.app.ui.components.springPressScale
import com.ugocalc.app.ui.theme.UgoSemanticColors
import com.ugocalc.app.util.parsePositiveLocaleDoubleOrNull
import java.util.Locale
import kotlin.math.roundToInt

private val QUICK_PORTIONS_G = listOf(50, 80, 100, 150, 200)

/** Schermata finale: riepilogo nutrizionale, dettaglio modificabile e salvataggio sicuro (§2.4 punti 6-7). */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FinalResultScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onRegisterGroundTruth: () -> Unit,
    onRegisterBenchmarkGroundTruth: () -> Unit,
    onOpenGlycemicSettings: () -> Unit = {},
    viewModel: FinalResultViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var correctingLineIndex by remember { mutableStateOf<Int?>(null) }
    var editingLineIndex by remember { mutableStateOf<Int?>(null) }
    var editingNameText by remember { mutableStateOf("") }
    var editingGramsText by remember { mutableStateOf("") }
    var addingManualFood by remember { mutableStateOf(false) }
    var pendingManualEntry by remember { mutableStateOf<NormalizedFoodEntry?>(null) }
    var pendingManualGramsText by remember { mutableStateOf("") }

    LaunchedEffect(uiState.saved) {
        if (uiState.saved) onSaved()
    }

    EditorialDetailScaffold(
        title = "Risultato",
        onBack = onBack,
        trailing = {
            val shareTotals = uiState.totals
            val onShare: () -> Unit = {
                if (shareTotals != null) {
                    val mealTitle = uiState.foodTitle.ifBlank { "Pasto UgoCalc" }
                    val summary = formatMealShareSummary(
                        title = mealTitle,
                        totalChoG = shareTotals.totalChoG,
                        totalGrassiG = shareTotals.totalGrassiG,
                        lines = shareTotals.lines,
                        totalProteineG = shareTotals.totalProteineG,
                        estimatedKcal = shareTotals.estimatedKcal.roundToInt(),
                        glycemicLoad = uiState.glycemicSimulation?.totalGlycemicLoad,
                    )
                    shareText(context, mealTitle, summary)
                }
            }
            if (shareTotals != null) {
                FloatingSplitPillActions(
                    leftIcon = Icons.Filled.Share,
                    leftDescription = "Condividi riepilogo pasto",
                    onLeftClick = onShare,
                    rightIcon = if (uiState.favoriteRequested) Icons.Filled.Star else Icons.Filled.StarBorder,
                    rightDescription = if (uiState.favoriteRequested) "Rimuovi dai preferiti" else "Aggiungi ai preferiti",
                    onRightClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.toggleFavoriteRequested()
                    },
                    rightActive = uiState.favoriteRequested,
                    activeColor = MaterialTheme.colorScheme.tertiary,
                )
            } else {
                FloatingCircleIconButton(
                    icon = if (uiState.favoriteRequested) Icons.Filled.Star else Icons.Filled.StarBorder,
                    contentDescription = if (uiState.favoriteRequested) "Rimuovi dai preferiti" else "Aggiungi ai preferiti",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.toggleFavoriteRequested()
                    },
                    contentColor = if (uiState.favoriteRequested) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
                    size = 40.dp,
                )
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 0.dp,
                shadowElevation = 6.dp,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val addInteraction = remember { MutableInteractionSource() }
                        FilledTonalButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                addingManualFood = true
                            },
                            interactionSource = addInteraction,
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            modifier = Modifier
                                .height(50.dp)
                                .springPressScale(addInteraction, pressedScale = 0.94f),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Alimento", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        }

                        val finishInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.finish()
                            },
                            interactionSource = finishInteraction,
                            enabled = !uiState.isFinishing,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .springPressScale(finishInteraction, pressedScale = 0.965f),
                        ) {
                            AnimatedContent(
                                targetState = uiState.isFinishing,
                                transitionSpec = { UgoMotion.stateCrossfade() },
                                label = "final_save_cta",
                            ) { finishing ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (finishing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text("Salvataggio...", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    } else {
                                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Fatto", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
    ) {
        val totals = uiState.totals
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "__title_field__") {
                InlineMealTitleBar(
                    title = uiState.foodTitle,
                    onTitleChange = viewModel::setFoodTitle,
                    modifier = Modifier.fluidReveal(index = 0),
                )
            }

            if (totals != null) {
                item(key = "__hero_card__") {
                    Box(
                        modifier = Modifier
                            .animateItem()
                            .fluidReveal(index = 1),
                    ) {
                        HeroNutritionCard(
                            totals = totals,
                            modelNames = uiState.modelNames,
                            glycemicLoad = uiState.glycemicSimulation?.totalGlycemicLoad,
                            isSaving = uiState.isSaving,
                            hasSavedSnapshot = uiState.hasSavedSnapshot,
                        )
                    }
                }

                uiState.glycemicSimulation?.let { simulation ->
                    item(key = "__glycemic_curve_card__") {
                        Box(
                            modifier = Modifier
                                .animateItem()
                                .fluidReveal(index = 2),
                        ) {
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

                if (totals.excludedCount > 0) {
                    item(key = "__excluded_banner__") {
                        StatusBanner(
                            icon = Icons.Filled.Warning,
                            title = if (totals.excludedCount == 1) {
                                "1 alimento escluso dal totale"
                            } else {
                                "${totals.excludedCount} alimenti esclusi dal totale"
                            },
                            subtitle = "Abbina l'alimento alle tabelle locali o cercalo online per includerlo nei totali.",
                            tone = BannerTone.WARNING,
                            modifier = Modifier.animateItem(),
                        )
                    }
                }

                item(key = "__detail_header__") {
                    UgoSectionHeader(
                        title = "Dettaglio alimenti (${totals.lines.size})",
                        subtitle = "Usa − / + o tocca il peso per correggere la porzione",
                        actionLabel = "+ Aggiungi",
                        onAction = { addingManualFood = true },
                        modifier = Modifier.animateItem(),
                    )
                }

                itemsIndexed(totals.lines) { index, line ->
                    Box(
                        modifier = Modifier
                            .animateItem()
                            .fluidReveal(index = (index + 3).coerceAtMost(5)),
                    ) {
                        FoodLineCard(
                            line = line,
                            onlineResearchState = uiState.onlineResearch[index],
                            onAdjustWeight = { deltaGrams ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.adjustWeightBy(index, deltaGrams)
                            },
                            onEdit = {
                                editingNameText = line.recognizedFood.nome
                                editingGramsText = formatEditableGrams(line.recognizedFood.pesoStimatoG)
                                editingLineIndex = index
                            },
                            onRemove = { viewModel.removeLine(index) },
                            onMatchManually = { correctingLineIndex = index },
                            onSearchOnline = { viewModel.searchOnline(index) },
                            onAddOnlineToDb = { viewModel.addOnlineResultToDatabase(index) },
                            onDismissOnline = { viewModel.dismissOnlineResult(index) },
                        )
                    }
                }
            }

            if (uiState.showGroundTruthCta || uiState.showBenchmarkGroundTruthCta) {
                item(key = "__ground_truth__") {
                    Box(modifier = Modifier.animateItem()) {
                        GroundTruthPromptCard(
                            showGroundTruth = uiState.showGroundTruthCta,
                            showBenchmark = uiState.showBenchmarkGroundTruthCta,
                            onRegisterGroundTruth = onRegisterGroundTruth,
                            onRegisterBenchmarkGroundTruth = onRegisterBenchmarkGroundTruth,
                        )
                    }
                }
            }
        }
    }

    val lineIndex = correctingLineIndex
    if (lineIndex != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { correctingLineIndex = null },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 4.dp)
                        .size(width = 36.dp, height = 4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.outlineVariant),
                )
            },
        ) {
            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Text(
                    text = "Abbina alimento dalle tabelle",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                FoodSearchPicker(
                    onSelect = { entry ->
                        viewModel.applyManualMatch(lineIndex, entry)
                        correctingLineIndex = null
                    },
                )
            }
        }
    }

    val editIndex = editingLineIndex
    if (editIndex != null) {
        val parsedEditGrams = editingGramsText.parsePositiveLocaleDoubleOrNull()
        val isGramsError = editingGramsText.isNotBlank() && parsedEditGrams == null
        val canSaveEdit = editingNameText.isNotBlank() && parsedEditGrams != null

        UgoModalDialog(
            onDismissRequest = { editingLineIndex = null },
            title = {
                Text(
                    text = "Correggi l'alimento",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editingNameText,
                        onValueChange = { editingNameText = it },
                        label = { Text("Nome") },
                        singleLine = true,
                        isError = editingNameText.isBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = editingGramsText,
                        onValueChange = { editingGramsText = it },
                        label = { Text("Grammi") },
                        placeholder = { Text("es. 80 o 80,5") },
                        singleLine = true,
                        isError = isGramsError,
                        supportingText = if (isGramsError) {
                            { Text("Inserisci un valore positivo (es. 80 o 80,5)") }
                        } else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        QUICK_PORTIONS_G.forEach { grams ->
                            val selected = parsedEditGrams == grams.toDouble()
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    editingGramsText = grams.toString()
                                },
                                label = { Text("${grams}g") },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = canSaveEdit,
                    onClick = {
                        viewModel.correctRecognizedFood(editIndex, editingNameText, parsedEditGrams)
                        editingLineIndex = null
                    },
                    shape = RoundedCornerShape(50),
                ) {
                    Text("Salva")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingLineIndex = null }) {
                    Text("Annulla")
                }
            },
        )
    }

    if (addingManualFood) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { addingManualFood = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 4.dp)
                        .size(width = 36.dp, height = 4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.outlineVariant),
                )
            },
        ) {
            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Text(
                    text = "Aggiungi alimento al pasto",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                FoodSearchPicker(
                    onSelect = { entry ->
                        pendingManualEntry = entry
                        pendingManualGramsText = "100"
                        addingManualFood = false
                    },
                )
            }
        }
    }

    val manualEntry = pendingManualEntry
    if (manualEntry != null) {
        val parsedManualGrams = pendingManualGramsText.parsePositiveLocaleDoubleOrNull()
        val isManualGramsError = pendingManualGramsText.isNotBlank() && parsedManualGrams == null

        UgoModalDialog(
            onDismissRequest = { pendingManualEntry = null },
            title = {
                Text(
                    text = "Quanti grammi di ${manualEntry.nome}?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pendingManualGramsText,
                        onValueChange = { pendingManualGramsText = it },
                        label = { Text("Grammi") },
                        placeholder = { Text("es. 100 o 75,5") },
                        singleLine = true,
                        isError = isManualGramsError,
                        supportingText = if (isManualGramsError) {
                            { Text("Inserisci una quantità positiva") }
                        } else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        QUICK_PORTIONS_G.forEach { grams ->
                            val selected = parsedManualGrams == grams.toDouble()
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    pendingManualGramsText = grams.toString()
                                },
                                label = { Text("${grams}g") },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = parsedManualGrams != null,
                    onClick = {
                        parsedManualGrams?.let { grams -> viewModel.addManualFood(manualEntry, grams) }
                        pendingManualEntry = null
                    },
                    shape = RoundedCornerShape(50),
                ) {
                    Text("Aggiungi")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingManualEntry = null }) {
                    Text("Annulla")
                }
            },
        )
    }
}

@Composable
private fun InlineMealTitleBar(
    title: String,
    onTitleChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    UgoCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp),
                )
            }
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (title.isEmpty()) {
                    Text(
                        text = "Nome del piatto…",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = title,
                    onValueChange = onTitleChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (title.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Cancella nome",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .clickable { onTitleChange("") },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroNutritionCard(
    totals: AnalysisTotals,
    modelNames: List<String>,
    glycemicLoad: Double?,
    isSaving: Boolean,
    hasSavedSnapshot: Boolean,
) {
    val estimatedKcal = totals.estimatedKcal.roundToInt()
    val totalMacroEnergy = (totals.totalChoG * 4.0 + totals.totalProteineG * 4.0 + totals.totalGrassiG * 9.0).coerceAtLeast(1.0)
    val hasData = (totals.totalChoG + totals.totalProteineG + totals.totalGrassiG) > 0.0
    val choPct = totals.choPercentOfMacros
    val protPct = totals.proteinePercentOfMacros
    val fatPct = totals.grassiPercentOfMacros

    UgoCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        contentPadding = PaddingValues(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "CARBOIDRATI TOTALI",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (isSaving || hasSavedSnapshot) {
                        AnimatedContent(
                            targetState = isSaving,
                            transitionSpec = { UgoMotion.stateCrossfade() },
                            label = "hero_save_badge",
                        ) { saving ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (saving) {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                } else {
                                    UgoSemanticColors.successContainer
                                },
                            ) {
                                Text(
                                    text = if (saving) "Salvataggio..." else "Salvato ✓",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (saving) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        UgoSemanticColors.onSuccessContainer
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    AnimatedMetricValue(
                        targetValue = totals.totalChoG.toFloat(),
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
                        append("~$estimatedKcal kcal")
                        if (glycemicLoad != null && glycemicLoad > 0.0) {
                            append(" · GL ${"%.1f".format(Locale.ITALIAN, glycemicLoad)}")
                        }
                        if (totals.fpuCount >= 0.5) {
                            append(" · FPU ${"%.1f".format(Locale.ITALIAN, totals.fpuCount)}")
                        }
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            MacroProgressRing(
                choG = totals.totalChoG,
                grassiG = totals.totalGrassiG,
                proteineG = totals.totalProteineG,
                estimatedKcal = estimatedKcal,
                dailyKcalTarget = estimatedKcal.coerceAtLeast(1),
                size = 90.dp,
                strokeWidth = 9.dp,
            )
        }

        Spacer(Modifier.height(18.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MacroProgressBarRow(
                label = "Carboidrati",
                grams = totals.totalChoG,
                decimals = 1,
                fraction = if (hasData) ((totals.totalChoG * 4.0) / totalMacroEnergy).toFloat() else 0f,
                percentLabel = if (hasData) "${choPct.roundToInt()}%" else null,
                accentColor = UgoSemanticColors.cho,
                delayMillis = 0,
            )
            MacroProgressBarRow(
                label = "Proteine",
                grams = totals.totalProteineG,
                decimals = 1,
                fraction = if (hasData) ((totals.totalProteineG * 4.0) / totalMacroEnergy).toFloat() else 0f,
                percentLabel = if (hasData) "${protPct.roundToInt()}%" else null,
                accentColor = UgoSemanticColors.protein,
                delayMillis = 80,
            )
            MacroProgressBarRow(
                label = "Grassi",
                grams = totals.totalGrassiG,
                decimals = 1,
                fraction = if (hasData) ((totals.totalGrassiG * 9.0) / totalMacroEnergy).toFloat() else 0f,
                percentLabel = if (hasData) "${fatPct.roundToInt()}%" else null,
                accentColor = UgoSemanticColors.fat,
                delayMillis = 160,
            )
        }

        if (modelNames.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                modelNames.forEach { name ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FoodLineCard(
    line: CalculatedFoodLine,
    onlineResearchState: OnlineResearchUiState?,
    onAdjustWeight: (Float) -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    onMatchManually: () -> Unit,
    onSearchOnline: () -> Unit,
    onAddOnlineToDb: () -> Unit,
    onDismissOnline: () -> Unit,
) {
    val minusInteraction = remember { MutableInteractionSource() }
    val plusInteraction = remember { MutableInteractionSource() }
    val changeInteraction = remember { MutableInteractionSource() }
    UgoCard(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = UgoMotion.sizeSpring()),
        shape = RoundedCornerShape(20.dp),
        borderColor = if (line.isExcluded) {
            MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDarkSurfaceTheme()) 0.45f else 0.35f)
        },
        contentPadding = PaddingValues(15.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = line.recognizedFood.nome,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (line.recognizedFood.isTrascurabile) {
                    Text(
                        text = "Porzione trascurabile",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        ) {
                            Surface(
                                onClick = { if (line.recognizedFood.pesoStimatoG > 5.0) onAdjustWeight(-10f) },
                                enabled = line.recognizedFood.pesoStimatoG > 5.0,
                                interactionSource = minusInteraction,
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier.springPressScale(minusInteraction, pressedScale = 0.88f),
                            ) {
                                Text(
                                    text = "−",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (line.recognizedFood.pesoStimatoG > 5.0) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                )
                            }
                            Text(
                                text = "${formatEditableGrams(line.recognizedFood.pesoStimatoG)} g",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(onClick = onEdit)
                                    .padding(horizontal = 10.dp, vertical = 3.dp),
                            )
                            Surface(
                                onClick = { onAdjustWeight(10f) },
                                interactionSource = plusInteraction,
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier.springPressScale(plusInteraction, pressedScale = 0.88f),
                            ) {
                                Text(
                                    text = "+",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "Correggi nome o peso di ${line.recognizedFood.nome}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Rimuovi ${line.recognizedFood.nome}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (line.isExcluded) {
            Text(
                text = "Nessuna corrispondenza in tabella: escluso dal totale",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilledTonalButton(
                    onClick = onMatchManually,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Cerca o crea")
                }
                if (onlineResearchState == null) {
                    OutlinedButton(
                        onClick = onSearchOnline,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Filled.TravelExplore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Cerca online")
                    }
                }
            }

            if (onlineResearchState != null) {
                Spacer(Modifier.height(8.dp))
                OnlineResearchSection(
                    state = onlineResearchState,
                    onSearch = onSearchOnline,
                    onAdd = onAddOnlineToDb,
                    onDismiss = onDismissOnline,
                )
            }
        } else {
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
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Tabella: ${line.match?.voceTabellaAbbinata}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    onClick = onMatchManually,
                    interactionSource = changeInteraction,
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.springPressScale(changeInteraction, pressedScale = 0.92f),
                ) {
                    Text(
                        text = "Cambia",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun GroundTruthPromptCard(
    showGroundTruth: Boolean,
    showBenchmark: Boolean,
    onRegisterGroundTruth: () -> Unit,
    onRegisterBenchmarkGroundTruth: () -> Unit,
) {
    UgoCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f),
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Scale,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Aiuta UgoCalc a migliorare",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Se hai pesato il piatto con la bilancia, registra il peso reale per calibrare le stime future.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        if (showGroundTruth) {
            OutlinedButton(
                onClick = onRegisterGroundTruth,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Registra il peso vero di questa analisi")
            }
        }
        if (showBenchmark) {
            if (showGroundTruth) Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = onRegisterBenchmarkGroundTruth,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Benchmark: registra il peso vero")
            }
        }
    }
}

/**
 * Azione "Cerca online" (§Pezzo E) per un alimento senza corrispondenza.
 */
@Composable
private fun OnlineResearchSection(
    state: OnlineResearchUiState?,
    onSearch: () -> Unit,
    onAdd: () -> Unit,
    onDismiss: () -> Unit,
) {
    AnimatedContent(
        targetState = state,
        contentKey = { it?.let { it::class } ?: "null" },
        transitionSpec = { UgoMotion.stateCrossfade() },
        label = "online_research_state",
    ) { currentState ->
        when (currentState) {
            null -> {
                TextButton(onClick = onSearch) {
                    Text("Ricerca online la pietanza mancante")
                }
            }
            OnlineResearchUiState.Loading -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text(
                        text = "Ricerca nutrizionale in corso...",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
            is OnlineResearchUiState.Error -> {
                StatusBanner(
                    icon = Icons.Filled.Warning,
                    title = "Ricerca non riuscita",
                    subtitle = currentState.message,
                    tone = BannerTone.ERROR,
                    actionLabel = "Chiudi",
                    onAction = onDismiss,
                )
            }
            is OnlineResearchUiState.Result -> {
                OnlineResearchResultCard(result = currentState.result, onAdd = onAdd, onDismiss = onDismiss)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnlineResearchResultCard(
    result: OnlineFoodResearchResult,
    onAdd: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    UgoCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
        contentPadding = PaddingValues(12.dp),
    ) {
        Text(
            text = result.alimento,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = when (result.affidabilita) {
                OnlineResearchReliability.SICURA -> "Affidabilità: sicura (fonte ufficiale)"
                OnlineResearchReliability.BUONA -> "Affidabilità: buona (fonte autorevole)"
                OnlineResearchReliability.ERRORE_DATI -> "Dati non affidabili"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp),
        )
        if (result.haDatiUtilizzabili) {
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MacroPill(
                    label = "CHO/100g",
                    value = "${"%.1f".format(result.choPer100g)} g",
                    containerColor = UgoSemanticColors.choContainer,
                    contentColor = UgoSemanticColors.onChoContainer,
                )
                result.proteinePer100g?.let { prot ->
                    MacroPill(
                        label = "Prot/100g",
                        value = "${"%.1f".format(prot)} g",
                        containerColor = UgoSemanticColors.proteinContainer,
                        contentColor = UgoSemanticColors.onProteinContainer,
                    )
                }
                MacroPill(
                    label = "Grassi/100g",
                    value = "${"%.1f".format(result.grassiPer100g)} g",
                    containerColor = UgoSemanticColors.fatContainer,
                    contentColor = UgoSemanticColors.onFatContainer,
                )
                result.indiceGlicemico?.let { gi ->
                    MacroPill(
                        label = "IG",
                        value = "$gi",
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            if (result.fonteNome.isNotBlank()) {
                Text(
                    text = "Fonte: ${result.fonteNome}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .clickable(enabled = result.fonteUrl.isNotBlank()) {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(result.fonteUrl)))
                            }
                        },
                )
            }
        } else {
            Text(
                text = result.motivoErrore.ifBlank { "Nessun dato affidabile trovato." },
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (result.haDatiUtilizzabili) {
                Button(
                    onClick = onAdd,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Aggiungi al database")
                }
            }
            TextButton(onClick = onDismiss) {
                Text("Ignora")
            }
        }
    }
}

private fun formatEditableGrams(grams: Double): String =
    if (grams == grams.toLong().toDouble()) {
        grams.toLong().toString()
    } else {
        "%.1f".format(grams)
    }

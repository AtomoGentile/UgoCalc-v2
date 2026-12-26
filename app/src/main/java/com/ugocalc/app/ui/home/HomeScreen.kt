package com.ugocalc.app.ui.home

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.ugocalc.app.data.local.db.entity.AnalysisHistoryEntity
import com.ugocalc.app.domain.glycemic.GlycemicCurveCalculator
import com.ugocalc.app.domain.glycemic.GlycemicLoadLevel
import com.ugocalc.app.domain.inference.model.SessionMode
import com.ugocalc.app.domain.model.AiEffort
import com.ugocalc.app.domain.model.AiModel
import com.ugocalc.app.domain.model.effectiveEffort
import com.ugocalc.app.domain.model.effortLabel
import com.ugocalc.app.domain.model.supportedEfforts
import com.ugocalc.app.ui.components.AddComboFavoriteDialog
import com.ugocalc.app.ui.components.AnimatedMetricValue
import com.ugocalc.app.ui.components.BannerTone
import com.ugocalc.app.ui.components.CompactMacroSummaryRow
import com.ugocalc.app.ui.components.EditorialCanvasShell
import com.ugocalc.app.ui.components.EditorialSearchBarRow
import com.ugocalc.app.ui.components.EditorialSectionLabel
import com.ugocalc.app.ui.components.EditorialTopBar
import com.ugocalc.app.ui.components.EffortDotsIndicator
import com.ugocalc.app.ui.components.FloatingCircleIconButton
import com.ugocalc.app.ui.components.FramelessListRow
import com.ugocalc.app.ui.components.MacroProgressBarRow
import com.ugocalc.app.ui.components.MacroProgressRing
import com.ugocalc.app.ui.components.ModelEffortBottomSheet
import com.ugocalc.app.ui.components.ModelLogoBox
import com.ugocalc.app.ui.components.ModelSheetPage
import com.ugocalc.app.ui.components.StatusBanner
import com.ugocalc.app.ui.components.UgoCard
import com.ugocalc.app.ui.components.UgoMotion
import com.ugocalc.app.ui.components.animatedPressScale
import com.ugocalc.app.ui.components.buildHighlightedMatchText
import com.ugocalc.app.ui.components.fluidReveal
import com.ugocalc.app.ui.components.formatCompactGrams
import com.ugocalc.app.ui.components.formatMealDisplayTitle
import com.ugocalc.app.ui.components.isDarkSurfaceTheme
import com.ugocalc.app.ui.components.springPressScale
import com.ugocalc.app.ui.theme.UgoSemanticColors
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    onNavigateToModelSelection: () -> Unit,
    onNavigateDirectlyToCamera: (modelIds: List<String>) -> Unit,
    onNavigateToManualEntry: () -> Unit,
    onNavigateToBarcodeScan: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onOpenHistoryEntry: (Long) -> Unit,
    onNavigateToApiSettings: () -> Unit,
    onNavigateToTables: () -> Unit,
    /** Preferito con peso già noto: il totale è già calcolato, si va dritti al risultato. */
    onFavoriteReadyForResult: () -> Unit,
    /** Preferito legato a cronologia o senza peso fissato: apre il passo Quantità. */
    onFavoriteNeedsQuantity: () -> Unit,
    /** Ripete un pasto recente precaricandolo come bozza nel passo Quantità. */
    onRepeatHistoryMeal: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var showAddFavoriteDialog by remember { mutableStateOf(false) }
    var showAiSetupDialog by remember { mutableStateOf(false) }
    var showOfflineAiDialog by remember { mutableStateOf(false) }
    var activeModelSheetPage by remember { mutableStateOf<ModelSheetPage?>(null) }
    var isSearchActive by rememberSaveable { mutableStateOf(false) }
    var quickSearchQuery by rememberSaveable { mutableStateOf("") }
    var quickActionsExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refresh()
    }

    BackHandler(enabled = isSearchActive || quickActionsExpanded) {
        if (quickActionsExpanded) {
            quickActionsExpanded = false
        } else {
            isSearchActive = false
            quickSearchQuery = ""
        }
    }

    val onLaunchPhotoAi: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        quickActionsExpanded = false
        val modelsToRun = uiState.activeModels
        when {
            uiState.tableCount == 0 -> onNavigateToTables()
            !uiState.hasAnyAiKey -> showAiSetupDialog = true
            !uiState.isOnline -> showOfflineAiDialog = true
            modelsToRun.isNotEmpty() -> {
                viewModel.startAnalysisWithPreferredModels()
                onNavigateDirectlyToCamera(modelsToRun.map { it.uid })
            }
            else -> {
                viewModel.startNewAnalysis()
                onNavigateToModelSelection()
            }
        }
    }

    val onLaunchManual: () -> Unit = {
        quickActionsExpanded = false
        if (uiState.tableCount == 0) {
            onNavigateToTables()
        } else {
            viewModel.startNewAnalysis()
            onNavigateToManualEntry()
        }
    }

    val onLaunchBarcode: () -> Unit = {
        quickActionsExpanded = false
        if (uiState.tableCount == 0) {
            onNavigateToTables()
        } else {
            onNavigateToBarcodeScan()
        }
    }

    val onFavoriteClick: (FavoriteDisplay) -> Unit = { favorite ->
        if (favorite.comboGrams != null) {
            viewModel.useComboFavoriteDirectly(favorite)
            onFavoriteReadyForResult()
        } else {
            scope.launch {
                viewModel.openFavoriteForQuantityEntry(favorite)
                onFavoriteNeedsQuantity()
            }
        }
    }

    val onRepeatMealClick: (Long) -> Unit = { historyId ->
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch {
            if (viewModel.repeatHistoryMeal(historyId)) {
                onRepeatHistoryMeal()
            }
        }
    }

    val onToggleSessionMode: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val next = if (uiState.sessionMode == SessionMode.CASA) {
            SessionMode.RISTORANTE
        } else {
            SessionMode.CASA
        }
        viewModel.setSessionMode(next)
    }

    val openSheetOrGuard: (ModelSheetPage) -> Unit = { page ->
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        quickActionsExpanded = false
        when {
            !uiState.hasAnyAiKey -> showAiSetupDialog = true
            !uiState.isOnline -> showOfflineAiDialog = true
            else -> activeModelSheetPage = page
        }
    }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    EditorialCanvasShell(
        topBar = {
            AnimatedContent(
                targetState = isSearchActive,
                transitionSpec = {
                    (fadeIn(tween(220, easing = UgoMotion.FluidDecelerate)) +
                        slideInVertically(tween(240, easing = UgoMotion.FluidDecelerate)) { -it / 4 }) togetherWith
                        (fadeOut(tween(140, easing = UgoMotion.FluidExit)) +
                            slideOutVertically(tween(150, easing = UgoMotion.FluidExit)) { -it / 4 })
                },
                label = "home_topbar_mode",
            ) { searching ->
                if (searching) {
                    EditorialSearchBarRow(
                        query = quickSearchQuery,
                        onQueryChange = { quickSearchQuery = it },
                        placeholder = "Cerca pasti o preferiti…",
                        onBack = {
                            isSearchActive = false
                            quickSearchQuery = ""
                        },
                        modifier = Modifier
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                } else {
                    HomeEditorialTopBar(
                        sessionMode = uiState.sessionMode,
                        onOpenSearch = {
                            quickActionsExpanded = false
                            isSearchActive = true
                        },
                        onToggleMode = onToggleSessionMode,
                    )
                }
            }
        },
    ) {
        AnimatedContent(
            targetState = isSearchActive,
            transitionSpec = { UgoMotion.stateCrossfade() },
            label = "home_canvas_mode",
        ) { searching ->
            if (searching) {
                HomeQuickSearchContent(
                    query = quickSearchQuery,
                    favorites = uiState.favorites,
                    meals = uiState.searchableMeals,
                    bottomPadding = navBarBottom + 104.dp,
                    onFavoriteClick = { fav ->
                        isSearchActive = false
                        quickSearchQuery = ""
                        onFavoriteClick(fav)
                    },
                    onMealClick = { id ->
                        isSearchActive = false
                        quickSearchQuery = ""
                        onOpenHistoryEntry(id)
                    },
                )
            } else if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentPadding = PaddingValues(top = 8.dp, bottom = navBarBottom + 100.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        if (shouldShowHomeBanner(uiState)) {
                            item(key = "status_banner") {
                                Box(modifier = Modifier.animateItem().fluidReveal(index = 0)) {
                                    HomeStatusBanner(
                                        uiState = uiState,
                                        onOpenApiSettings = onNavigateToApiSettings,
                                        onOpenTables = onNavigateToTables,
                                    )
                                }
                            }
                        }
                        item(key = "today_summary") {
                            Box(modifier = Modifier.animateItem().fluidReveal(index = 0)) {
                                TodayNutritionCard(
                                    mealsCount = uiState.todayMealsCount,
                                    choG = uiState.todayChoG,
                                    proteineG = uiState.todayProteineG,
                                    grassiG = uiState.todayGrassiG,
                                    glycemicLoad = uiState.todayGlycemicLoad,
                                    onClick = onNavigateToHistory,
                                )
                            }
                        }
                        item(key = "primary_actions") {
                            Box(modifier = Modifier.animateItem().fluidReveal(index = 1)) {
                                HomePrimaryActionsBento(
                                    uiState = uiState,
                                    quickActionsExpanded = quickActionsExpanded,
                                    onToggleQuickActions = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        quickActionsExpanded = !quickActionsExpanded
                                    },
                                    onPromptNoteChange = viewModel::setPromptNote,
                                    onManualClick = onLaunchManual,
                                    onBarcodeClick = onLaunchBarcode,
                                    onOpenModelPicker = { openSheetOrGuard(ModelSheetPage.MODEL) },
                                    onOpenEffortPicker = { openSheetOrGuard(ModelSheetPage.EFFORT) },
                                    onPhotoAiClick = onLaunchPhotoAi,
                                )
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentPadding = PaddingValues(top = 8.dp, bottom = navBarBottom + 100.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        if (uiState.favoritesEnabled) {
                            item(key = "favorites_section") {
                                Box(modifier = Modifier.animateItem().fluidReveal(index = 2)) {
                                    FavoritesSection(
                                        favorites = uiState.favorites,
                                        onAddClick = { showAddFavoriteDialog = true },
                                        onFavoriteClick = onFavoriteClick,
                                    )
                                }
                            }
                        }
                        item(key = "recent_meals_section") {
                            Box(modifier = Modifier.animateItem().fluidReveal(index = 3)) {
                                RecentMealsSection(
                                    recentMeals = uiState.recentMeals,
                                    onSeeAllClick = onNavigateToHistory,
                                    onMealClick = onOpenHistoryEntry,
                                    onRepeatClick = onRepeatMealClick,
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = navBarBottom + 104.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    if (shouldShowHomeBanner(uiState)) {
                        item(key = "status_banner") {
                            Box(modifier = Modifier.animateItem().fluidReveal(index = 0)) {
                                HomeStatusBanner(
                                    uiState = uiState,
                                    onOpenApiSettings = onNavigateToApiSettings,
                                    onOpenTables = onNavigateToTables,
                                )
                            }
                        }
                    }

                    item(key = "today_summary") {
                        Box(modifier = Modifier.animateItem().fluidReveal(index = 0)) {
                            TodayNutritionCard(
                                mealsCount = uiState.todayMealsCount,
                                choG = uiState.todayChoG,
                                proteineG = uiState.todayProteineG,
                                grassiG = uiState.todayGrassiG,
                                glycemicLoad = uiState.todayGlycemicLoad,
                                onClick = onNavigateToHistory,
                            )
                        }
                    }

                    item(key = "primary_actions") {
                        Box(modifier = Modifier.animateItem().fluidReveal(index = 1)) {
                            HomePrimaryActionsBento(
                                uiState = uiState,
                                quickActionsExpanded = quickActionsExpanded,
                                onToggleQuickActions = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    quickActionsExpanded = !quickActionsExpanded
                                },
                                onPromptNoteChange = viewModel::setPromptNote,
                                onManualClick = onLaunchManual,
                                onBarcodeClick = onLaunchBarcode,
                                onOpenModelPicker = { openSheetOrGuard(ModelSheetPage.MODEL) },
                                onOpenEffortPicker = { openSheetOrGuard(ModelSheetPage.EFFORT) },
                                onPhotoAiClick = onLaunchPhotoAi,
                            )
                        }
                    }

                    if (uiState.favoritesEnabled) {
                        item(key = "favorites_section") {
                            Box(modifier = Modifier.animateItem().fluidReveal(index = 2)) {
                                FavoritesSection(
                                    favorites = uiState.favorites,
                                    onAddClick = { showAddFavoriteDialog = true },
                                    onFavoriteClick = onFavoriteClick,
                                )
                            }
                        }
                    }

                    item(key = "recent_meals_section") {
                        Box(modifier = Modifier.animateItem().fluidReveal(index = 3)) {
                            RecentMealsSection(
                                recentMeals = uiState.recentMeals,
                                onSeeAllClick = onNavigateToHistory,
                                onMealClick = onOpenHistoryEntry,
                                onRepeatClick = onRepeatMealClick,
                            )
                        }
                    }
                }
            }
        }
    }

    activeModelSheetPage?.let { initialPage ->
        ModelEffortBottomSheet(
            availableModels = uiState.availableModels,
            selectedModels = uiState.activeModels,
            currentEffort = uiState.aiEffort,
            onSelectSingleModel = { model -> viewModel.selectQuickModel(model) },
            onToggleMultiModel = { model -> viewModel.toggleQuickModel(model) },
            onSelectEffort = { effort -> viewModel.setAiEffort(effort) },
            onOpenFullModelPicker = {
                viewModel.startNewAnalysis()
                onNavigateToModelSelection()
            },
            onOpenApiSettings = onNavigateToApiSettings,
            onDismiss = { activeModelSheetPage = null },
            initialPage = initialPage,
        )
    }

    if (showAddFavoriteDialog) {
        AddComboFavoriteDialog(
            onDismiss = { showAddFavoriteDialog = false },
            onConfirm = { _, _, _, _ -> },
            onConfirmFull = { foodName, grams, cho, grassi, prot, gi ->
                viewModel.addComboFavorite(foodName, grams, cho, grassi, prot, gi)
                showAddFavoriteDialog = false
            },
        )
    }

    if (showAiSetupDialog) {
        com.ugocalc.app.ui.components.UgoModalDialog(
            onDismissRequest = { showAiSetupDialog = false },
            icon = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            },
            title = {
                Text(
                    text = "Configura una chiave AI",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = "Per riconoscere i piatti dalle foto serve almeno una chiave API (es. Google Gemini su AI Studio, gratuita per uso personale). In alternativa puoi usare subito l'inserimento manuale con i ${uiState.totalFoodCount} alimenti già disponibili offline.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAiSetupDialog = false
                        onNavigateToApiSettings()
                    },
                    shape = RoundedCornerShape(50),
                ) {
                    Text("Vai alle API")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilledTonalButton(
                        onClick = {
                            showAiSetupDialog = false
                            onLaunchManual()
                        },
                        shape = RoundedCornerShape(50),
                    ) {
                        Text("Usa Manuale")
                    }
                    TextButton(onClick = { showAiSetupDialog = false }) {
                        Text("Chiudi")
                    }
                }
            },
        )
    }

    if (showOfflineAiDialog) {
        com.ugocalc.app.ui.components.UgoModalDialog(
            onDismissRequest = { showOfflineAiDialog = false },
            icon = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(UgoSemanticColors.warningContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = UgoSemanticColors.warning,
                    )
                }
            },
            title = {
                Text(
                    text = "Connessione assente",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = "L'analisi foto AI richiede una connessione internet. Puoi comunque calcolare subito CHO e Grassi con l'inserimento manuale e i tuoi preferiti offline.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showOfflineAiDialog = false
                        onLaunchManual()
                    },
                    shape = RoundedCornerShape(50),
                ) {
                    Text("Usa Manuale")
                }
            },
            dismissButton = {
                TextButton(onClick = { showOfflineAiDialog = false }) {
                    Text("Chiudi")
                }
            },
        )
    }
}

@Composable
private fun HomeEditorialTopBar(
    sessionMode: SessionMode,
    onOpenSearch: () -> Unit,
    onToggleMode: () -> Unit,
) {
    val isDark = isDarkSurfaceTheme()
    val isRistorante = sessionMode == SessionMode.RISTORANTE
    val dateLabel = remember {
        SimpleDateFormat("EEE d MMM", Locale.ITALIAN)
            .format(Date())
            .replace(".", "")
            .replaceFirstChar { it.titlecase(Locale.ITALIAN) }
    }

    EditorialTopBar(
        leading = {
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "Oggi",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val modeInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = onToggleMode,
                    interactionSource = modeInteraction,
                    modifier = Modifier
                        .height(38.dp)
                        .animatedPressScale(modeInteraction, pressedScale = 0.94f),
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(
                        width = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.45f),
                    ),
                    shadowElevation = if (isDark) 0.dp else 1.5.dp,
                ) {
                    AnimatedContent(
                        targetState = isRistorante,
                        transitionSpec = { UgoMotion.verticalLabelSwap(upward = targetState) },
                        label = "home_mode_pill_swap",
                    ) { ristorante ->
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (ristorante) Icons.Rounded.Restaurant else Icons.Rounded.Home,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (ristorante) "Ristorante" else "Casa",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
                FloatingCircleIconButton(
                    icon = Icons.Rounded.Search,
                    contentDescription = "Cerca pasti e preferiti",
                    onClick = onOpenSearch,
                    size = 38.dp,
                    iconSize = 19.dp,
                )
            }
        },
    )
}

/**
 * Griglia di azioni principali ispirata a Cal AI / Lifesum:
 * - CTA primaria "Scansiona piatto" con sottotitolo modello/effort e switch rapido inline.
 * - Riga opzionale pulita per "Effort" e "Nota AI" (campo testo visibile solo quando attivato).
 * - Due card affiancate elevate: "Manuale" e "Barcode".
 */
@Composable
private fun HomePrimaryActionsBento(
    uiState: HomeUiState,
    quickActionsExpanded: Boolean,
    onToggleQuickActions: () -> Unit,
    onPromptNoteChange: (String) -> Unit,
    onManualClick: () -> Unit,
    onBarcodeClick: () -> Unit,
    onOpenModelPicker: () -> Unit,
    onOpenEffortPicker: () -> Unit,
    onPhotoAiClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isDarkSurfaceTheme()
    var isFocused by remember { mutableStateOf(false) }
    val showNoteField = quickActionsExpanded || isFocused

    val activeModels = uiState.activeModels
    val primaryModel: AiModel? = activeModels.firstOrNull()
    val supportedEfforts = remember(activeModels) {
        val union = activeModels.flatMap { it.supportedEfforts() }.toSet()
        AiEffort.entries.filter { it in union }
    }
    val effectiveEffort: AiEffort? = remember(primaryModel, uiState.aiEffort, supportedEfforts) {
        if (supportedEfforts.isEmpty()) null
        else primaryModel?.effectiveEffort(uiState.aiEffort) ?: supportedEfforts.getOrNull(supportedEfforts.size / 2)
    }
    val realEffortLabel = remember(primaryModel, effectiveEffort) {
        if (effectiveEffort == null) null
        else primaryModel?.effortLabel(effectiveEffort) ?: effectiveEffort.label
    }

    val scanSubtitle = when {
        uiState.tableCount == 0 -> "Ripristina le tabelle per iniziare"
        !uiState.hasAnyAiKey -> "Collega una chiave API per attivare l'AI"
        !uiState.isOnline -> "Modalità offline · usa Manuale"
        else -> "Scatta o importa una foto del pasto"
    }

    val modelChipLabel = when {
        !uiState.hasAnyAiKey -> "Configura AI"
        activeModels.size > 1 -> "${activeModels.size} modelli"
        primaryModel != null -> primaryModel.displayName
        else -> "Scegli modello"
    }

    val hasNote = uiState.promptNote.isNotBlank()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = UgoMotion.sizeSpring()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Hero CTA: Scansiona piatto (stile Cal AI / Apple Health)
        val scanInteraction = remember { MutableInteractionSource() }
        Surface(
            onClick = onPhotoAiClick,
            interactionSource = scanInteraction,
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shadowElevation = if (isDark) 0.dp else 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .springPressScale(scanInteraction, pressedScale = 0.96f),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoCamera,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(23.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Scansiona piatto",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxLines = 1,
                    )
                    Text(
                        text = scanSubtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.86f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // Riga 2: Barra rapida Modello AI + Effort + Nota AI (1 tocco, subito leggibile)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val modelInteraction = remember { MutableInteractionSource() }
            Surface(
                onClick = onOpenModelPicker,
                interactionSource = modelInteraction,
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(
                    width = 0.75.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.45f),
                ),
                shadowElevation = if (isDark) 0.dp else 1.dp,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .springPressScale(modelInteraction, pressedScale = 0.95f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (primaryModel?.logoRes != null && activeModels.size <= 1) {
                        Surface(
                            modifier = Modifier.size(18.dp),
                            shape = CircleShape,
                            color = Color.White,
                        ) {
                            ModelLogoBox(
                                logoRes = primaryModel.logoRes,
                                displayName = primaryModel.displayName,
                                subtitle = primaryModel.subtitle,
                                modifier = Modifier.padding(2.dp),
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    Text(
                        text = modelChipLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Cambia modello AI",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            if (effectiveEffort != null && realEffortLabel != null && uiState.hasAnyAiKey && uiState.isOnline) {
                val effortInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = onOpenEffortPicker,
                    interactionSource = effortInteraction,
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(
                        width = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.45f),
                    ),
                    shadowElevation = if (isDark) 0.dp else 1.dp,
                    modifier = Modifier.springPressScale(effortInteraction, pressedScale = 0.94f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        EffortDotsIndicator(
                            efforts = supportedEfforts,
                            selectedEffort = effectiveEffort,
                            activeColor = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = realEffortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }

            val noteActive = hasNote || showNoteField
            val noteBg by animateColorAsState(
                targetValue = if (noteActive) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                },
                animationSpec = UgoMotion.colorTween(180),
                label = "note_pill_bg",
            )
            val noteFg by animateColorAsState(
                targetValue = if (noteActive) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = UgoMotion.colorTween(180),
                label = "note_pill_fg",
            )
            val noteInteraction = remember { MutableInteractionSource() }
            Surface(
                onClick = onToggleQuickActions,
                interactionSource = noteInteraction,
                shape = RoundedCornerShape(50),
                color = noteBg,
                border = BorderStroke(
                    width = 0.75.dp,
                    color = if (noteActive) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.45f)
                    },
                ),
                shadowElevation = if (isDark) 0.dp else 1.dp,
                modifier = Modifier.springPressScale(noteInteraction, pressedScale = 0.94f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                        tint = noteFg,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = if (hasNote) "Nota ✓" else "Nota",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = noteFg,
                        maxLines = 1,
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showNoteField,
            enter = UgoMotion.expandEnter(),
            exit = UgoMotion.expandExit(),
        ) {
            UgoCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (uiState.promptNote.isEmpty()) {
                            Text(
                                text = "Nota per l'AI (es. integrale, poco olio)…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = uiState.promptNote,
                            onValueChange = onPromptNoteChange,
                            maxLines = 3,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { isFocused = it.isFocused },
                        )
                    }
                    if (hasNote) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cancella nota",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .clickable { onPromptNoteChange("") },
                        )
                    }
                }
            }
        }

        // Riga 3: Azioni secondarie pulite e simmetriche (Manuale + Barcode)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HomeQuickTileCard(
                icon = Icons.Rounded.EditNote,
                title = "Manuale",
                subtitle = "${uiState.totalFoodCount} alimenti",
                accent = UgoSemanticColors.protein,
                onClick = onManualClick,
                modifier = Modifier.weight(1f),
            )
            HomeQuickTileCard(
                icon = Icons.Rounded.QrCodeScanner,
                title = "Barcode",
                subtitle = "Etichetta rapida",
                accent = UgoSemanticColors.fat,
                onClick = onBarcodeClick,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun HomeQuickTileCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isDarkSurfaceTheme()
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            width = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.35f),
        ),
        shadowElevation = if (isDark) 0.dp else 1.5.dp,
        modifier = modifier.animatedPressScale(interaction, pressedScale = 0.96f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun HomeQuickSearchContent(
    query: String,
    favorites: List<FavoriteDisplay>,
    meals: List<AnalysisHistoryEntity>,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onFavoriteClick: (FavoriteDisplay) -> Unit,
    onMealClick: (Long) -> Unit,
) {
    val trimmed = query.trim()
    val matchedFavorites = remember(favorites, trimmed) {
        if (trimmed.isEmpty()) favorites.take(4)
        else favorites.filter { it.label.contains(trimmed, ignoreCase = true) }
    }
    val matchedMeals = remember(meals, trimmed) {
        if (trimmed.isEmpty()) meals.take(15)
        else meals.filter { it.foodTitle.contains(trimmed, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = bottomPadding),
    ) {
        if (matchedFavorites.isNotEmpty()) {
            item(key = "qs_fav_header") {
                EditorialSectionLabel(
                    title = "In evidenza · Preferiti",
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
            itemsIndexed(matchedFavorites, key = { _, fav -> "qs_fav_${fav.id}" }) { index, fav ->
                FramelessListRow(
                    onClick = { onFavoriteClick(fav) },
                    modifier = Modifier.animateItem(),
                    showDivider = index < matchedFavorites.lastIndex,
                    leading = {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    trailing = {
                        Text(
                            text = "${formatCompactGrams(fav.choG)} CHO",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = UgoSemanticColors.cho,
                        )
                    },
                ) {
                    Text(
                        text = buildHighlightedMatchText(
                            text = fav.label,
                            query = trimmed,
                            highlightColor = MaterialTheme.colorScheme.onSurface,
                            baseColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (trimmed.isEmpty()) 0.92f else 0.72f),
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            item(key = "qs_spacer") { Spacer(modifier = Modifier.height(16.dp)) }
        }

        if (matchedMeals.isNotEmpty()) {
            item(key = "qs_meals_header") {
                EditorialSectionLabel(
                    title = if (trimmed.isEmpty()) "Pasti recenti" else "Risultati (${matchedMeals.size})",
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
            itemsIndexed(matchedMeals, key = { _, meal -> "qs_meal_${meal.id}" }) { index, meal ->
                val isRistorante = meal.sessionMode == SessionMode.RISTORANTE.name
                val compactTime = remember(meal.analyzedAtEpochMillis) {
                    formatCompactRelativeTime(meal.analyzedAtEpochMillis)
                }
                FramelessListRow(
                    onClick = { onMealClick(meal.id) },
                    modifier = Modifier.animateItem(),
                    showDivider = index < matchedMeals.lastIndex,
                    trailing = {
                        Icon(
                            imageVector = if (isRistorante) Icons.Rounded.Restaurant else Icons.Rounded.Home,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = compactTime,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                ) {
                    Text(
                        text = buildHighlightedMatchText(
                            text = formatMealDisplayTitle(meal.foodTitle),
                            query = trimmed,
                            highlightColor = MaterialTheme.colorScheme.onSurface,
                            baseColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (trimmed.isEmpty()) 0.92f else 0.72f),
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "CHO ${formatCompactGrams(meal.totalChoG)} · Grassi ${formatCompactGrams(meal.totalGrassiG)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else if (matchedFavorites.isEmpty()) {
            item(key = "qs_empty") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Nessun risultato per \"$trimmed\"",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Prova con un altro nome di pasto o preferito.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun TodayNutritionCard(
    mealsCount: Int,
    choG: Double,
    proteineG: Double,
    grassiG: Double,
    glycemicLoad: Double,
    onClick: () -> Unit,
) {
    val estimatedKcal = (choG * 4.0 + grassiG * 9.0 + proteineG * 4.0).roundToInt()
    val totalMacroEnergy = (choG * 4.0 + proteineG * 4.0 + grassiG * 9.0).coerceAtLeast(1.0)
    val hasData = (choG + proteineG + grassiG) > 0.0
    val choFrac = if (hasData) ((choG * 4.0) / totalMacroEnergy).toFloat() else 0f
    val protFrac = if (hasData) ((proteineG * 4.0) / totalMacroEnergy).toFloat() else 0f
    val fatFrac = if (hasData) ((grassiG * 9.0) / totalMacroEnergy).toFloat() else 0f

    UgoCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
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
                Text(
                    text = "CARBOIDRATI OGGI",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val choDecimals = if (choG >= 100.0 || kotlin.math.abs(choG - kotlin.math.round(choG)) < 0.05) 0 else 1
                    AnimatedMetricValue(
                        targetValue = choG.toFloat(),
                        decimals = choDecimals,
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
                    text = if (mealsCount == 0) {
                        "Nessun pasto oggi · inizia ora"
                    } else {
                        buildString {
                            append(if (mealsCount == 1) "1 pasto" else "$mealsCount pasti")
                            if (glycemicLoad > 0.0) {
                                append(" · GL ${"%.1f".format(Locale.ITALIAN, glycemicLoad)}")
                            }
                        }
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }

            MacroProgressRing(
                choG = choG,
                grassiG = grassiG,
                proteineG = proteineG,
                estimatedKcal = estimatedKcal,
                size = 86.dp,
                strokeWidth = 9.dp,
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            MacroProgressBarRow(
                label = "CHO",
                grams = choG,
                fraction = choFrac,
                accentColor = UgoSemanticColors.cho,
                delayMillis = 0,
                modifier = Modifier.weight(1f),
            )
            MacroProgressBarRow(
                label = "Proteine",
                grams = proteineG,
                fraction = protFrac,
                accentColor = UgoSemanticColors.protein,
                delayMillis = 90,
                modifier = Modifier.weight(1f),
            )
            MacroProgressBarRow(
                label = "Grassi",
                grams = grassiG,
                fraction = fatFrac,
                accentColor = UgoSemanticColors.fat,
                delayMillis = 180,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private fun shouldShowHomeBanner(uiState: HomeUiState): Boolean =
    uiState.tableCount == 0 || !uiState.isOnline || !uiState.hasAnyAiKey

@Composable
private fun HomeStatusBanner(
    uiState: HomeUiState,
    onOpenApiSettings: () -> Unit,
    onOpenTables: () -> Unit,
) {
    when {
        uiState.tableCount == 0 -> StatusBanner(
            icon = Icons.Rounded.TableChart,
            title = "Nessuna tabella nutrizionale",
            subtitle = "Ripristina la tabella base CREA o importane una per iniziare i calcoli.",
            tone = BannerTone.WARNING,
            actionLabel = "Tabelle",
            onAction = onOpenTables,
        )
        !uiState.isOnline -> StatusBanner(
            icon = Icons.Rounded.CloudOff,
            title = "Sei offline",
            subtitle = "Manuale, preferiti e tabelle locali funzionano normalmente; la foto AI richiede rete.",
            tone = BannerTone.WARNING,
        )
        !uiState.hasAnyAiKey -> StatusBanner(
            icon = Icons.Rounded.AutoAwesome,
            title = "Foto AI non ancora configurata",
            subtitle = "Collega una chiave API (es. Gemini gratuito) per stimare i piatti da foto.",
            tone = BannerTone.INFO,
            actionLabel = "Configura",
            onAction = onOpenApiSettings,
        )
    }
}

@Composable
private fun FavoritesSection(
    favorites: List<FavoriteDisplay>,
    onAddClick: () -> Unit,
    onFavoriteClick: (FavoriteDisplay) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        EditorialSectionLabel(
            title = "Preferiti rapidi",
            actionLabel = "+ Aggiungi",
            onAction = onAddClick,
        )

        if (favorites.isEmpty()) {
            FramelessListRow(
                onClick = onAddClick,
                showDivider = false,
                leading = {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerLow),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.StarOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                },
                trailing = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Aggiungi preferito",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                },
            ) {
                Text(
                    text = "Salva i tuoi piatti ricorrenti",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Un tocco per calcolare subito le porzioni abituali.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
            ) {
                items(favorites, key = { it.id }) { favorite ->
                    FavoriteQuickCard(
                        favorite = favorite,
                        onClick = { onFavoriteClick(favorite) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteQuickCard(
    favorite: FavoriteDisplay,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isDarkSurfaceTheme()
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        modifier = modifier
            .widthIn(min = 156.dp, max = 216.dp)
            .animatedPressScale(interaction, pressedScale = 0.96f),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.35f),
        ),
        shadowElevation = if (isDark) 0.dp else 1.5.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = favorite.label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${formatCompactGrams(favorite.choG)} CHO",
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.ExtraBold,
                color = UgoSemanticColors.cho,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = buildString {
                    when {
                        favorite.comboGrams != null -> append("${favorite.comboGrams.toInt()}g")
                        favorite.isPerHundredGrams -> append("per 100g")
                        else -> append("storico")
                    }
                    if (favorite.proteineG > 0.0) append(" · P ${formatCompactGrams(favorite.proteineG)}")
                    append(" · G ${formatCompactGrams(favorite.grassiG)}")
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun RecentMealsSection(
    recentMeals: List<AnalysisHistoryEntity>,
    onSeeAllClick: () -> Unit,
    onMealClick: (Long) -> Unit,
    onRepeatClick: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        EditorialSectionLabel(
            title = "Ultimi pasti",
            actionLabel = if (recentMeals.isNotEmpty()) "Vedi tutti" else null,
            onAction = if (recentMeals.isNotEmpty()) onSeeAllClick else null,
        )

        UgoCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        ) {
            if (recentMeals.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerLow),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Nessun pasto registrato",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "I tuoi pasti salvati appariranno qui.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                Column {
                    recentMeals.forEachIndexed { index, meal ->
                        RecentMealEditorialRow(
                            meal = meal,
                            showDivider = index < recentMeals.lastIndex,
                            onClick = { onMealClick(meal.id) },
                            onRepeatClick = { onRepeatClick(meal.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentMealEditorialRow(
    meal: AnalysisHistoryEntity,
    showDivider: Boolean,
    onClick: () -> Unit,
    onRepeatClick: () -> Unit,
) {
    val isRistorante = meal.sessionMode == SessionMode.RISTORANTE.name
    val compactTime = remember(meal.analyzedAtEpochMillis) {
        formatCompactRelativeTime(meal.analyzedAtEpochMillis)
    }

    FramelessListRow(
        onClick = onClick,
        showDivider = showDivider,
        dividerStartPadding = 44.dp,
        leading = {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isRistorante) Icons.Rounded.Restaurant else Icons.Rounded.Home,
                    contentDescription = if (isRistorante) "Ristorante" else "Casa",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        },
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = compactTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val repeatInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = onRepeatClick,
                    interactionSource = repeatInteraction,
                    modifier = Modifier
                        .size(32.dp)
                        .animatedPressScale(repeatInteraction, pressedScale = 0.90f),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = "Ripeti pasto",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        },
    ) {
        Text(
            text = formatMealDisplayTitle(meal.foodTitle),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        CompactMacroSummaryRow(
            choG = meal.totalChoG,
            proteineG = meal.totalProteineG,
            grassiG = meal.totalGrassiG,
            glycemicLoad = meal.glycemicLoad.takeIf { it > 0.0 },
            modifier = Modifier.padding(top = 3.dp),
        )
    }
}

private fun formatCompactRelativeTime(epochMillis: Long): String {
    val diffMs = (System.currentTimeMillis() - epochMillis).coerceAtLeast(0L)
    val minutes = diffMs / 60_000L
    val hours = diffMs / 3_600_000L
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = epochMillis }
    val sameYear = now.get(Calendar.YEAR) == target.get(Calendar.YEAR)
    val dayDiff = now.get(Calendar.DAY_OF_YEAR) - target.get(Calendar.DAY_OF_YEAR)

    return when {
        minutes < 60 -> "${minutes.coerceAtLeast(1)}m"
        sameYear && dayDiff == 0 -> SimpleDateFormat("HH:mm", Locale.ITALIAN).format(Date(epochMillis))
        sameYear && dayDiff == 1 -> "Ieri"
        hours < 7 * 24 -> "${(hours / 24).coerceAtLeast(1)}g"
        else -> SimpleDateFormat("d MMM", Locale.ITALIAN).format(Date(epochMillis))
    }
}

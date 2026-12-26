package com.ugocalc.app.ui.modelselect

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ugocalc.app.R
import com.ugocalc.app.domain.model.AiEffort
import com.ugocalc.app.domain.model.AiModel
import com.ugocalc.app.domain.model.AiModelTier
import com.ugocalc.app.domain.model.effectiveEffort
import com.ugocalc.app.domain.model.effortDescription
import com.ugocalc.app.domain.model.effortLabel
import com.ugocalc.app.domain.model.recommendedTier
import com.ugocalc.app.domain.model.supportedEfforts
import com.ugocalc.app.ui.components.BannerTone
import com.ugocalc.app.ui.components.BrandFilterRow
import com.ugocalc.app.ui.components.EditorialDetailScaffold
import com.ugocalc.app.ui.components.EditorialSearchBarRow
import com.ugocalc.app.ui.components.EmptyStateMessage
import com.ugocalc.app.ui.components.ModelLogoBox
import com.ugocalc.app.ui.components.StatusBanner
import com.ugocalc.app.ui.components.TactilePillEffortSlider
import com.ugocalc.app.ui.components.UgoCard
import com.ugocalc.app.ui.components.UgoMotion
import com.ugocalc.app.ui.components.fluidPopOnChange
import com.ugocalc.app.ui.components.springPressScale
import com.ugocalc.app.ui.theme.UgoSemanticColors

/** Schermata di selezione modello ed effort AI: lista guidata con badge Consigliato / Veloce / Preciso. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelSelectionScreen(
    onNext: (modelIds: List<String>) -> Unit,
    onBack: () -> Unit,
    onOpenApiSettings: () -> Unit = {},
    viewModel: ModelSelectionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val isSavingCredentials by viewModel.isSavingCredentials.collectAsState()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedBrand by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { viewModel.refresh() }

    val groupedByBrand = remember(uiState.availableModels) {
        uiState.availableModels.groupBy { modelBrand(it) }
    }
    val activeBrands = remember(groupedByBrand) {
        groupedByBrand.keys.sortedBy { brandOrder(it) }
    }
    val brandCounts = remember(groupedByBrand) {
        groupedByBrand.mapValues { it.value.size }
    }

    LaunchedEffect(activeBrands) {
        if (selectedBrand != null && selectedBrand !in activeBrands) {
            selectedBrand = null
        }
    }

    val filteredModels = remember(uiState.availableModels, selectedBrand, searchQuery) {
        val brandPool = if (selectedBrand == null) {
            uiState.availableModels
        } else {
            uiState.availableModels.filter { modelBrand(it) == selectedBrand }
        }
        val query = searchQuery.trim()
        if (query.isEmpty()) {
            brandPool
        } else {
            brandPool.filter {
                it.displayName.contains(query, ignoreCase = true) ||
                    it.id.contains(query, ignoreCase = true) ||
                    it.subtitle.contains(query, ignoreCase = true)
            }
        }
    }

    val selectedCount = uiState.selectedModelUids.size
    val selectedModels = remember(uiState.availableModels, uiState.selectedModelUids) {
        uiState.availableModels.filter { it.uid in uiState.selectedModelUids }
    }
    val supportedEfforts = remember(selectedModels, uiState.availableModels) {
        val pool = selectedModels.ifEmpty { uiState.availableModels }
        val union = pool.flatMap { it.supportedEfforts() }.toSet()
        AiEffort.entries.filter { it in union }
    }
    val canProceed = selectedCount > 0 && !isSavingCredentials && !uiState.isOffline

    EditorialDetailScaffold(
        title = "Modello ed Effort AI",
        onBack = onBack,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 0.dp,
                shadowElevation = 6.dp,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    val proceedInteraction = remember { MutableInteractionSource() }
                    val proceedHaptic = LocalHapticFeedback.current
                    Button(
                        enabled = canProceed,
                        onClick = {
                            proceedHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onNext(viewModel.confirmSelectionAndProceed())
                        },
                        interactionSource = proceedInteraction,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .height(52.dp)
                            .springPressScale(proceedInteraction, pressedScale = 0.965f),
                    ) {
                        val ctaLabel = when {
                            selectedCount == 0 -> "Seleziona almeno 1 modello"
                            supportedEfforts.isEmpty() -> if (selectedCount == 1) "Continua" else "Continua ($selectedCount modelli)"
                            selectedCount == 1 -> "Continua · ${selectedModels.firstOrNull()?.effectiveEffort(uiState.effort)?.label ?: uiState.effort.label}"
                            else -> "Continua ($selectedCount modelli) · ${uiState.effort.label}"
                        }
                        AnimatedContent(
                            targetState = ctaLabel,
                            transitionSpec = { UgoMotion.verticalLabelSwap(upward = true) },
                            label = "model_select_cta",
                        ) { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            if (uiState.isRefreshing) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                )
            }

            if (uiState.isOffline) {
                StatusBanner(
                    icon = Icons.Filled.WifiOff,
                    title = "Sei offline",
                    subtitle = "Connettiti a Internet per selezionare e utilizzare i modelli AI.",
                    tone = BannerTone.WARNING,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                EmptyStateMessage(
                    icon = Icons.Filled.WifiOff,
                    title = "Connessione assente",
                    message = "Puoi comunque usare l'inserimento manuale o lo scanner codici a barre dalla Home.",
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (uiState.availableModels.isEmpty()) {
                EmptyStateMessage(
                    icon = Icons.Filled.Key,
                    title = "Nessun modello disponibile",
                    message = "Configura una chiave API o credenziale provider per avviare l'analisi fotografica.",
                    actionLabel = "Configura API",
                    onAction = onOpenApiSettings,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                AiEffortSelectorCard(
                    effort = uiState.effort,
                    supportedEfforts = supportedEfforts,
                    onSelectEffort = viewModel::setEffort,
                    referenceModel = selectedModels.firstOrNull(),
                )

                Spacer(Modifier.height(10.dp))

                if (uiState.availableModels.size > 5) {
                    EditorialSearchBarRow(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Cerca modello o provider…",
                    )
                    Spacer(Modifier.height(10.dp))
                }

                if (activeBrands.size > 1) {
                    BrandFilterRow(
                        brands = activeBrands,
                        selectedBrand = selectedBrand,
                        counts = brandCounts,
                        onSelect = { selectedBrand = it },
                    )
                    Spacer(Modifier.height(6.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (selectedCount == 1) "1 modello attivo" else "$selectedCount modelli attivi",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = { viewModel.selectRecommended() },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Consigliato")
                        }
                        if (uiState.availableModels.size > 1) {
                            TextButton(
                                onClick = { viewModel.selectAll() },
                                enabled = selectedCount < uiState.availableModels.size,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Text("Tutti")
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                if (filteredModels.isEmpty()) {
                    EmptyStateMessage(
                        icon = Icons.Filled.SearchOff,
                        title = "Nessun modello trovato",
                        message = "Nessun modello corrisponde ai filtri attuali.",
                        actionLabel = "Azzera filtri",
                        onAction = {
                            searchQuery = ""
                            selectedBrand = null
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 12.dp),
                    ) {
                        items(filteredModels, key = { it.uid }, contentType = { "model_row" }) { model ->
                            val onClick = remember(model.uid) { { viewModel.toggleModel(model.uid) } }
                            ModelGuidanceRow(
                                model = model,
                                isSelected = model.uid in uiState.selectedModelUids,
                                onClick = onClick,
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AiEffortSelectorCard(
    effort: AiEffort,
    onSelectEffort: (AiEffort) -> Unit,
    supportedEfforts: List<AiEffort> = AiEffort.entries,
    modifier: Modifier = Modifier,
    referenceModel: AiModel? = null,
) {
    val haptic = LocalHapticFeedback.current
    if (supportedEfforts.isEmpty()) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "I modelli selezionati non supportano la regolazione dell'effort.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }

    val activeEffort = if (effort in supportedEfforts) {
        effort
    } else when (effort) {
        AiEffort.OFF, AiEffort.LOW -> supportedEfforts.first()
        AiEffort.HIGH, AiEffort.MAX -> supportedEfforts.last()
        AiEffort.MEDIUM -> supportedEfforts[supportedEfforts.size / 2]
    }

    UgoCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Effort AI",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = referenceModel?.effortLabel(activeEffort) ?: activeEffort.label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.height(10.dp))
        TactilePillEffortSlider(
            efforts = supportedEfforts,
            selectedEffort = activeEffort,
            onSelectEffort = onSelectEffort,
            showHeaderLabel = false,
            showDescription = true,
            labelForEffort = { eff -> referenceModel?.effortLabel(eff) ?: eff.label },
            descriptionForEffort = { eff -> referenceModel?.effortDescription(eff) ?: eff.description },
        )
    }
}

@Composable
fun ModelGuidanceRow(
    model: AiModel,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val tier = remember(model.id) { model.recommendedTier() }
    val efforts = remember(model.id, model.provider) { model.supportedEfforts() }
    val effortHint = remember(efforts) {
        if (efforts.isEmpty()) null else "Effort: ${efforts.first().label}–${efforts.last().label}"
    }
    val (badgeBg, badgeFg) = when (tier) {
        AiModelTier.RECOMMENDED -> UgoSemanticColors.successContainer to UgoSemanticColors.onSuccessContainer
        AiModelTier.FAST -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        AiModelTier.ACCURATE -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        AiModelTier.STANDARD -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
    }
    val interaction = remember { MutableInteractionSource() }
    val cardBg by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        animationSpec = UgoMotion.colorTween(200),
        label = "model_row_bg_${model.uid}",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        },
        animationSpec = UgoMotion.colorTween(200),
        label = "model_row_border_${model.uid}",
    )
    val checkBg by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = UgoMotion.colorTween(200),
        label = "model_check_bg_${model.uid}",
    )
    val checkBorder by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
        },
        animationSpec = UgoMotion.colorTween(200),
        label = "model_check_border_${model.uid}",
    )

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        interactionSource = interaction,
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 0.75.dp,
            color = borderColor,
        ),
        modifier = modifier
            .fillMaxWidth()
            .springPressScale(interaction, pressedScale = 0.97f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(11.dp),
                color = Color.White,
                border = BorderStroke(0.5.dp, Color.Black.copy(alpha = 0.08f)),
            ) {
                ModelLogoBox(
                    logoRes = model.logoRes,
                    displayName = model.displayName,
                    subtitle = model.subtitle,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(5.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = model.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (tier != AiModelTier.STANDARD) {
                        Surface(shape = RoundedCornerShape(50), color = badgeBg) {
                            Text(
                                text = tier.badge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = badgeFg,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = buildString {
                            if (model.subtitle.isNotBlank()) {
                                append(model.subtitle)
                                append(" · ")
                            }
                            append(tier.hint)
                            if (effortHint != null) {
                                append(" · ")
                                append(effortHint)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Surface(
                modifier = Modifier
                    .size(24.dp)
                    .fluidPopOnChange(isSelected, popScale = 1.24f),
                shape = CircleShape,
                color = checkBg,
                border = BorderStroke(1.5.dp, checkBorder),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isSelected,
                        enter = UgoMotion.popEnter(),
                        exit = UgoMotion.popExit(),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Selezionato",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun modelBrand(model: AiModel): String = when (model.logoRes) {
    R.drawable.gpt -> "GPT"
    R.drawable.logoclaude -> "Claude"
    R.drawable.logogemini -> "Gemini"
    R.drawable.kimi_ai_logo_hd -> "Kimi"
    R.drawable.deepseek_logo -> "DeepSeek"
    R.drawable.nova -> "Amazon Nova"
    R.drawable.facebook_llama_logo_3dcc -> "Llama"
    R.drawable.mistral -> "Mistral"
    R.drawable.qwen_logo_png_seeklogo_611723 -> "Qwen"
    R.drawable.gemma -> "Gemma"
    R.drawable.cohere_logo_png_seeklogo_513871 -> "Cohere"
    R.drawable.ai21_labs_logo -> "AI21"
    R.drawable.nvidialogo -> "Nvidia"
    R.drawable.minimax -> "MiniMax"
    R.drawable.writer -> "Writer"
    R.drawable.zai -> "Zhipu"
    R.drawable.twelvelabs -> "TwelveLabs"
    else -> "Altro"
}

private fun brandOrder(brand: String): Int = when (brand) {
    "GPT" -> 0
    "Claude" -> 1
    "Gemini" -> 2
    "Kimi" -> 3
    "DeepSeek" -> 4
    "Amazon Nova" -> 5
    "Llama" -> 6
    "Mistral" -> 7
    "Qwen" -> 8
    "Gemma" -> 9
    "Cohere" -> 10
    "AI21" -> 11
    "Nvidia" -> 12
    "MiniMax" -> 13
    "Writer" -> 14
    "Zhipu" -> 15
    "TwelveLabs" -> 16
    else -> 999
}

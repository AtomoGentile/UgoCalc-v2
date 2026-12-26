package com.ugocalc.app.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ugocalc.app.domain.model.AiEffort
import com.ugocalc.app.domain.model.AiModel
import com.ugocalc.app.domain.model.AiModelTier
import com.ugocalc.app.domain.model.AiStage
import com.ugocalc.app.domain.model.effortLabel
import com.ugocalc.app.domain.model.recommendedTier
import com.ugocalc.app.domain.model.supportedEfforts
import com.ugocalc.app.ui.components.BannerTone
import com.ugocalc.app.ui.components.BrandFilterRow
import com.ugocalc.app.ui.components.EditorialDetailScaffold
import com.ugocalc.app.ui.components.EditorialSearchBarRow
import com.ugocalc.app.ui.components.ModelLogoBox
import com.ugocalc.app.ui.components.StatusBanner
import com.ugocalc.app.ui.components.UgoCard
import com.ugocalc.app.ui.components.UgoMotion
import com.ugocalc.app.ui.components.fluidReveal
import com.ugocalc.app.ui.components.isDarkSurfaceTheme
import com.ugocalc.app.ui.components.springPressScale
import com.ugocalc.app.ui.modelselect.ModelGuidanceRow
import com.ugocalc.app.ui.theme.UgoSemanticColors

/**
 * Impostazioni > Modello & effort per passaggio: permette di scegliere, per ogni passaggio della
 * pipeline AI, modello ed effort indipendenti tramite foglio modale dedicato e pillole tattili.
 * "Predefinito" = comportamento standard dell'app (con cap Low su matching/normalizzazione).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StageModelSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val availableModels by viewModel.availableModels.collectAsState()
    val settings = state.userSettings
    val haptic = LocalHapticFeedback.current
    var pickingModelForStage by remember { mutableStateOf<AiStage?>(null) }

    val overrideCount = settings.stageModelUids.size + settings.stageEfforts.size

    EditorialDetailScaffold(
        title = "Modello & effort per passaggio",
        onBack = onBack,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "__stage_summary__") {
                StatusBanner(
                    icon = Icons.Rounded.Layers,
                    title = if (overrideCount == 0) {
                        "Pipeline su configurazione predefinita"
                    } else if (overrideCount == 1) {
                        "1 personalizzazione attiva"
                    } else {
                        "$overrideCount personalizzazioni attive"
                    },
                    subtitle = "Imposta modello ed effort per ciascun passaggio. Matching e normalizzazione usano cap Low di default per ridurre tempi e costi.",
                    tone = if (overrideCount == 0) BannerTone.INFO else BannerTone.SUCCESS,
                    actionLabel = if (overrideCount > 0) "Ripristina" else null,
                    onAction = if (overrideCount > 0) {
                        {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            AiStage.entries.forEach { stage ->
                                if (stage.name in settings.stageModelUids) {
                                    viewModel.setStageModel(stage, null)
                                }
                                if (stage.name in settings.stageEfforts) {
                                    viewModel.setStageEffort(stage, null)
                                }
                            }
                        }
                    } else null,
                    modifier = Modifier.fluidReveal(index = 0),
                )
            }

            itemsIndexed(AiStage.entries.toList(), key = { _, stage -> stage.name }) { index, stage ->
                StageCard(
                    stage = stage,
                    models = availableModels,
                    selectedModelUid = settings.stageModelUids[stage.name],
                    selectedEffort = settings.stageEfforts[stage.name],
                    onOpenModelPicker = { pickingModelForStage = stage },
                    onEffort = { viewModel.setStageEffort(stage, it) },
                    modifier = Modifier.fluidReveal(index = (index + 1).coerceAtMost(5)),
                )
            }
        }
    }

    pickingModelForStage?.let { stage ->
        StageModelPickerSheet(
            stage = stage,
            models = availableModels,
            selectedModelUid = settings.stageModelUids[stage.name],
            onSelectModel = { uid ->
                viewModel.setStageModel(stage, uid)
                pickingModelForStage = null
            },
            onDismiss = { pickingModelForStage = null },
        )
    }
}

@Composable
private fun StageCard(
    stage: AiStage,
    models: List<AiModel>,
    selectedModelUid: String?,
    selectedEffort: AiEffort?,
    onOpenModelPicker: () -> Unit,
    onEffort: (AiEffort?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val isDark = isDarkSurfaceTheme()
    val currentModel = remember(models, selectedModelUid) {
        models.firstOrNull { it.uid == selectedModelUid }
    }
    val hasCustomOverride = selectedModelUid != null || selectedEffort != null
    val stageIcon = stageIcon(stage)
    val stageAccent = stageAccentColor(stage)

    val effortChoices = remember(currentModel) {
        val supported = currentModel?.supportedEfforts().orEmpty()
        if (supported.isNotEmpty()) supported else AiEffort.entries
    }
    val defaultEffortLabel = remember(stage) {
        stage.defaultEffortCap?.let { "Auto (${it.label})" } ?: "Auto"
    }

    UgoCard(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = UgoMotion.sizeSpring()),
        shape = RoundedCornerShape(22.dp),
        borderColor = if (hasCustomOverride) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.35f)
        },
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(stageAccent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = stageIcon,
                    contentDescription = null,
                    tint = stageAccent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stage.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stage.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = if (hasCustomOverride) {
                    UgoSemanticColors.successContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
            ) {
                Text(
                    text = if (hasCustomOverride) "Personalizzato" else "Auto",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (hasCustomOverride) {
                        UgoSemanticColors.onSuccessContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (stage.supportsModelOverride) {
            val selectorInteraction = remember { MutableInteractionSource() }
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenModelPicker()
                },
                interactionSource = selectorInteraction,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    width = 0.75.dp,
                    color = if (selectedModelUid != null) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .springPressScale(selectorInteraction, pressedScale = 0.975f),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (currentModel != null) {
                        Surface(
                            modifier = Modifier.size(28.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White,
                        ) {
                            ModelLogoBox(
                                logoRes = currentModel.logoRes,
                                displayName = currentModel.displayName,
                                subtitle = currentModel.subtitle,
                                modifier = Modifier.padding(3.dp),
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Modello",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = currentModel?.displayName
                                ?: selectedModelUid?.substringAfter("::")
                                ?: "Predefinito (globale)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Scegli modello",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = when (stage) {
                        AiStage.PERCEPTION -> "Modello scelto prima dell'analisi (Home o Modelli preferiti)"
                        else -> "Modello configurato in Avanzate > Modelli per normalizzazione"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Effort",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 6.dp),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            StageEffortPill(
                label = defaultEffortLabel,
                selected = selectedEffort == null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onEffort(null)
                },
            )
            effortChoices.forEach { effort ->
                val effLabel = currentModel?.effortLabel(effort) ?: effort.label
                StageEffortPill(
                    label = effLabel,
                    selected = selectedEffort == effort,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onEffort(effort)
                    },
                )
            }
        }
    }
}

@Composable
private fun StageEffortPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = UgoMotion.colorTween(160),
        label = "stage_eff_bg_$label",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = UgoMotion.colorTween(160),
        label = "stage_eff_fg_$label",
    )
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(50),
        color = bg,
        border = if (!selected) {
            BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        } else null,
        modifier = Modifier.springPressScale(interaction, pressedScale = 0.93f),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StageModelPickerSheet(
    stage: AiStage,
    models: List<AiModel>,
    selectedModelUid: String?,
    onSelectModel: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptic = LocalHapticFeedback.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedBrand by remember { mutableStateOf<String?>(null) }

    val groupedByBrand = remember(models) { models.groupBy { modelBrand(it) } }
    val activeBrands = remember(groupedByBrand) { groupedByBrand.keys.sortedBy { brandOrder(it) } }
    val brandCounts = remember(groupedByBrand) { groupedByBrand.mapValues { it.value.size } }

    val filteredModels = remember(models, selectedBrand, searchQuery) {
        val base = if (selectedBrand == null) models else groupedByBrand[selectedBrand].orEmpty()
        base.filter { modelMatchesQuery(it, searchQuery) }
            .sortedBy {
                when (it.recommendedTier()) {
                    AiModelTier.RECOMMENDED -> 0
                    AiModelTier.FAST -> 1
                    AiModelTier.ACCURATE -> 2
                    AiModelTier.STANDARD -> 3
                }
            }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                .fillMaxWidth()
                .fillMaxHeight(0.78f)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
        ) {
            Text(
                text = stage.label,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stage.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
            )

            // Opzione Predefinito (globale) sempre raggiungibile in 1 tocco
            val isDefaultSelected = selectedModelUid == null
            val defaultInteraction = remember { MutableInteractionSource() }
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectModel(null)
                },
                interactionSource = defaultInteraction,
                shape = RoundedCornerShape(18.dp),
                color = if (isDefaultSelected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                    width = if (isDefaultSelected) 1.5.dp else 1.dp,
                    color = if (isDefaultSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .springPressScale(defaultInteraction, pressedScale = 0.97f),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Predefinito (globale)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Usa automaticamente il modello principale dell'app",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (isDefaultSelected) {
                        Surface(
                            modifier = Modifier.size(24.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selezionato",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (models.size > 5) {
                EditorialSearchBarRow(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Cerca modello o provider…",
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (activeBrands.size > 1) {
                BrandFilterRow(
                    brands = activeBrands,
                    selectedBrand = selectedBrand,
                    counts = brandCounts,
                    onSelect = { selectedBrand = it },
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(top = 2.dp, bottom = 12.dp),
            ) {
                items(filteredModels, key = { it.uid }, contentType = { "stage_model_row" }) { model ->
                    ModelGuidanceRow(
                        model = model,
                        isSelected = model.uid == selectedModelUid,
                        onClick = { onSelectModel(model.uid) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

private fun stageIcon(stage: AiStage): ImageVector = when (stage) {
    AiStage.PERCEPTION -> Icons.Rounded.PhotoCamera
    AiStage.ARBITRATION -> Icons.Rounded.Psychology
    AiStage.MATCHING -> Icons.Rounded.TableChart
    AiStage.NORMALIZATION -> Icons.Rounded.Tune
    AiStage.ONLINE_RESEARCH -> Icons.Rounded.TravelExplore
}

@Composable
private fun stageAccentColor(stage: AiStage): Color = when (stage) {
    AiStage.PERCEPTION -> MaterialTheme.colorScheme.primary
    AiStage.ARBITRATION -> MaterialTheme.colorScheme.tertiary
    AiStage.MATCHING -> UgoSemanticColors.protein
    AiStage.NORMALIZATION -> MaterialTheme.colorScheme.secondary
    AiStage.ONLINE_RESEARCH -> UgoSemanticColors.cho
}

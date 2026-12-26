package com.ugocalc.app.ui.results

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ugocalc.app.domain.model.Confidence
import com.ugocalc.app.domain.model.ConfidenceScore
import com.ugocalc.app.domain.model.ModelVisionOutcome
import com.ugocalc.app.ui.components.BannerTone
import com.ugocalc.app.ui.components.ConfidenceBadge
import com.ugocalc.app.ui.components.EditorialDetailScaffold
import com.ugocalc.app.ui.components.LoadingOverlay
import com.ugocalc.app.ui.components.MacroPill
import com.ugocalc.app.ui.components.ModelLogoBox
import com.ugocalc.app.ui.components.StatusBanner
import com.ugocalc.app.ui.components.UgoCard
import com.ugocalc.app.ui.components.UgoMotion
import com.ugocalc.app.ui.components.UgoSectionHeader
import com.ugocalc.app.ui.components.fluidPopOnChange
import com.ugocalc.app.ui.components.fluidReveal
import com.ugocalc.app.ui.components.springChevronRotation
import com.ugocalc.app.ui.components.springPressScale
import com.ugocalc.app.ui.theme.UgoSemanticColors

/** Visualizzazione dei risultati del Passaggio 1, separati per modello (§2.4 punto 4). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisionResultsScreen(
    onBack: () -> Unit,
    onChoReceived: () -> Unit,
    onRetry: () -> Unit,
    onNavigateToV2Details: () -> Unit = {},
    onNavigateToAmbiguity: () -> Unit = {},
    onOpenApiSettings: () -> Unit = {},
    viewModel: VisionResultsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(uiState.matchingDone) {
        if (uiState.matchingDone) {
            onChoReceived()
            viewModel.onMatchingDoneConsumed()
        }
    }

    EditorialDetailScaffold(
        title = "Risultati analisi",
        onBack = onBack,
        bottomBar = {
            if (!uiState.allFailed && uiState.successfulOutcomes.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 0.dp,
                    shadowElevation = 6.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            val ctaInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.receiveCho()
                                },
                                interactionSource = ctaInteraction,
                                enabled = !uiState.isMatching,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .springPressScale(ctaInteraction, pressedScale = 0.965f),
                            ) {
                                Text(
                                    text = "Calcola CHO e Grassi",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            if (!uiState.usingV2Engine) {
                                TextButton(
                                    onClick = { viewModel.saveWeightsOnly() },
                                    enabled = !uiState.isMatching,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "Salva solo pesi (senza CHO)",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            androidx.compose.animation.AnimatedContent(
                targetState = uiState.allFailed,
                transitionSpec = { UgoMotion.stateCrossfade() },
                label = "vision_results_state",
            ) { allFailed ->
                if (allFailed) {
                    AllModelsFailedView(
                        outcomes = uiState.outcomes.filterIsInstance<ModelVisionOutcome.Failure>(),
                        onRetry = {
                            viewModel.retryAnalysis()
                            onRetry()
                        },
                        onOpenApiSettings = onOpenApiSettings,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (uiState.matchingError != null) {
                            item(key = "__matching_error__") {
                                StatusBanner(
                                    icon = Icons.Filled.ErrorOutline,
                                    title = "Abbinamento non riuscito",
                                    subtitle = uiState.matchingError.orEmpty(),
                                    tone = BannerTone.ERROR,
                                    actionLabel = "Chiudi",
                                    onAction = viewModel::dismissMatchingError,
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }

                        val telemetrySummary = uiState.photoTelemetrySummary
                        if (!telemetrySummary.isNullOrBlank()) {
                            item(key = "__photo_telemetry__") {
                                PhotoTelemetryCard(
                                    summary = telemetrySummary,
                                    modifier = Modifier
                                        .animateItem()
                                        .fluidReveal(index = 0),
                                )
                            }
                        }

                        items(uiState.outcomes.indices.toList(), key = { uiState.outcomes[it].model.uid }) { idx ->
                            val outcome = uiState.outcomes[idx]
                            val successModel = (outcome as? ModelVisionOutcome.Success)?.model
                            val isSelectedAsReference = successModel != null && (
                                successModel.uid == uiState.referenceModelId ||
                                    (uiState.referenceModelId?.contains("::") != true && successModel.id == uiState.referenceModelId)
                                )
                            ModelResultCard(
                                outcome = outcome,
                                isSelectedAsReference = isSelectedAsReference,
                                showReferencePicker = uiState.successfulOutcomes.size > 1,
                                onSelectAsReference = { viewModel.selectReferenceModel(outcome.model.uid) },
                                confidenceIndicatorEnabled = uiState.confidenceIndicatorEnabled,
                                confidenceAlertThresholdPercent = uiState.confidenceAlertThresholdPercent,
                                modifier = Modifier
                                    .animateItem()
                                    .fluidReveal(index = idx + 1),
                            )
                        }

                        if (uiState.usingV2Engine) {
                            item(key = "__v2_details__") {
                                Button(
                                    onClick = onNavigateToV2Details,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem(),
                                ) {
                                    Text("Vedi dettagli tecnici V2")
                                }
                            }
                        }

                        if (uiState.v2AmbiguitaRisolte.isNotEmpty()) {
                            item(key = "__v2_ambiguita__") {
                                Button(
                                    onClick = onNavigateToAmbiguity,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem(),
                                ) {
                                    Text("Ambiguità risolte (${uiState.v2AmbiguitaRisolte.size})")
                                }
                            }
                        }

                        if (uiState.shadowV2Results.isNotEmpty()) {
                            item(key = "__v2_shadow__") {
                                Button(
                                    onClick = onNavigateToV2Details,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem(),
                                ) {
                                    Text("Vedi V2 (${uiState.shadowV2Results.size})")
                                }
                            }
                        }
                    }
                }
            }

            if (uiState.isMatching) {
                LoadingOverlay(
                    statusText = "Abbinamento tabelle nutrizionali...",
                    onCancel = viewModel::cancelMatching,
                    cancelLabel = "Annulla calcolo",
                )
            }
        }
    }
}

private fun formatEditableSummaryTokens(summary: String): List<String> =
    summary.split("·", "\n")
        .map { it.trim() }
        .filter { it.isNotBlank() }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhotoTelemetryCard(
    summary: String,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable(summary) { mutableStateOf(false) }
    val tokens = formatEditableSummaryTokens(summary)

    UgoCard(
        onClick = { expanded = !expanded },
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                modifier = Modifier.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.CenterFocusStrong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CameraX · Telemetria attiva",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                AnimatedVisibility(
                    visible = !expanded,
                    enter = UgoMotion.expandEnter(),
                    exit = UgoMotion.expandExit(),
                ) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Icon(
                imageVector = Icons.Filled.ExpandMore,
                contentDescription = if (expanded) "Comprimi telemetria" else "Espandi telemetria",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.springChevronRotation(expanded),
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = UgoMotion.expandEnter(),
            exit = UgoMotion.expandExit(),
        ) {
            Column(
                modifier = Modifier.padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
                if (tokens.size > 1) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        tokens.forEach { token ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            ) {
                                Text(
                                    text = token,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AllModelsFailedView(
    outcomes: List<ModelVisionOutcome.Failure>,
    onRetry: () -> Unit,
    onOpenApiSettings: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "__header_error__") {
            StatusBanner(
                icon = Icons.Filled.ErrorOutline,
                title = "Analisi non riuscita",
                subtitle = "Nessuno dei modelli selezionati ha completato l'analisi fotografica. Verifica i dettagli qui sotto.",
                tone = BannerTone.ERROR,
            )
        }

        item(key = "__section_title__") {
            UgoSectionHeader(
                title = "Dettaglio errori (${outcomes.size})",
                subtitle = "Motivo segnalato da ciascun provider",
            )
        }

        items(outcomes, key = { it.model.uid }) { failure ->
            UgoCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.45f),
                contentPadding = PaddingValues(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        border = BorderStroke(0.5.dp, Color.Black.copy(alpha = 0.08f)),
                    ) {
                        ModelLogoBox(
                            logoRes = failure.model.logoRes,
                            displayName = failure.model.displayName,
                            subtitle = failure.model.subtitle,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = failure.model.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        if (failure.model.subtitle.isNotBlank()) {
                            Text(
                                text = failure.model.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = failure.reason.ifBlank { "Errore sconosciuto durante l'analisi." },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        item(key = "__actions__") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Riprova analisi", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onOpenApiSettings,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Key,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Controlla API")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ModelResultCard(
    outcome: ModelVisionOutcome,
    isSelectedAsReference: Boolean,
    showReferencePicker: Boolean,
    onSelectAsReference: () -> Unit,
    confidenceIndicatorEnabled: Boolean = false,
    confidenceAlertThresholdPercent: Int = ConfidenceScore.DEFAULT_ALERT_THRESHOLD_PERCENT,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val isSelectedHighlight = showReferencePicker && isSelectedAsReference && outcome is ModelVisionOutcome.Success
    var showReasoning by rememberSaveable(outcome.model.uid) { mutableStateOf(false) }
    val animatedBorderColor by animateColorAsState(
        targetValue = when {
            outcome is ModelVisionOutcome.Failure -> MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
            isSelectedHighlight -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        },
        animationSpec = UgoMotion.colorTween(220),
        label = "model_result_border_${outcome.model.uid}",
    )

    UgoCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = animatedBorderColor,
        elevation = if (isSelectedHighlight) 3.dp else 1.dp,
        contentPadding = PaddingValues(15.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (showReferencePicker && outcome is ModelVisionOutcome.Success) {
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectAsReference()
                            }
                    } else {
                        Modifier
                    },
                ),
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(10.dp),
                color = Color.White,
                border = BorderStroke(0.5.dp, Color.Black.copy(alpha = 0.08f)),
            ) {
                ModelLogoBox(
                    logoRes = outcome.model.logoRes,
                    displayName = outcome.model.displayName,
                    subtitle = outcome.model.subtitle,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = outcome.model.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (outcome.model.subtitle.isNotBlank()) {
                    Text(
                        text = outcome.model.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (showReferencePicker && outcome is ModelVisionOutcome.Success) {
                val pillBg by animateColorAsState(
                    targetValue = if (isSelectedAsReference) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    animationSpec = UgoMotion.colorTween(180),
                    label = "ref_pill_bg_${outcome.model.uid}",
                )
                val pillFg by animateColorAsState(
                    targetValue = if (isSelectedAsReference) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = UgoMotion.colorTween(180),
                    label = "ref_pill_fg_${outcome.model.uid}",
                )
                val refInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectAsReference()
                    },
                    interactionSource = refInteraction,
                    shape = RoundedCornerShape(50),
                    color = pillBg,
                    modifier = Modifier
                        .springPressScale(refInteraction, pressedScale = 0.92f)
                        .fluidPopOnChange(isSelectedAsReference, popScale = 1.10f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (isSelectedAsReference) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = pillFg,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Text(
                            text = if (isSelectedAsReference) "Attivo" else "Usa",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = pillFg,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        when (outcome) {
            is ModelVisionOutcome.Failure -> {
                StatusBanner(
                    icon = Icons.Filled.ErrorOutline,
                    title = "Analisi non riuscita",
                    subtitle = outcome.reason.ifBlank { "Errore durante l'analisi del modello." },
                    tone = BannerTone.ERROR,
                )
            }

            is ModelVisionOutcome.Success -> {
                if (confidenceIndicatorEnabled) {
                    val confidenceScore = outcome.result.confidenzaGlobalePeso
                        ?: ConfidenceScore(Confidence.toPercentEstimate(outcome.result.confidenzaGlobale))
                    if (ConfidenceScore.needsAlert(confidenceScore, confidenceAlertThresholdPercent)) {
                        Row(
                            modifier = Modifier.padding(bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Affidabilità stimata:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            ConfidenceBadge(
                                confidence = confidenceScore,
                                alertThresholdPercent = confidenceAlertThresholdPercent,
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    outcome.result.alimenti.forEach { food ->
                        val isCautious = food.nome in outcome.result.stimeCautelative
                        val confidenzaPesoFood = food.confidenzaPeso
                        val weightDisplay = when {
                            food.isTrascurabile -> "trascurabile"
                            confidenzaPesoFood != null -> "${food.pesoStimatoG.toInt()} g · ${confidenzaPesoFood.percent}%"
                            else -> "${food.pesoStimatoG.toInt()} g"
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                0.75.dp,
                                if (isCautious) {
                                    UgoSemanticColors.warning.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                },
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = food.nome,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp),
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                    ) {
                                        Text(
                                            text = weightDisplay,
                                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "Confidenza ${food.confidenza.name.lowercase().replaceFirstChar { it.uppercase() }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (isCautious) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = UgoSemanticColors.warningContainer,
                                        ) {
                                            Text(
                                                text = "Cautela CHO",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = UgoSemanticColors.onWarningContainer,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }

                                if (isCautious) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Warning,
                                            contentDescription = null,
                                            tint = UgoSemanticColors.warning,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = "Identificazione ambigua: scelta l'alternativa con CHO più alto per sicurezza.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = UgoSemanticColors.warning,
                                        )
                                    }
                                }

                                if (food.commento.isNotBlank()) {
                                    Text(
                                        text = food.commento,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                food.decomposition?.let { d ->
                                    Text(
                                        text = "Da '${d.recipeName}' — ${(d.percentageOfRecipe * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                val hasReasoningNotes = outcome.result.ragionamento.isNotBlank() ||
                    outcome.result.alimenti.any { it.ragionamento.isNotBlank() } ||
                    outcome.result.fattoriIncertezza.isNotEmpty()

                if (hasReasoningNotes) {
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showReasoning = !showReasoning }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Note e ragionamento AI",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Icon(
                            imageVector = Icons.Filled.ExpandMore,
                            contentDescription = if (showReasoning) "Nascondi note" else "Mostra note",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.springChevronRotation(showReasoning),
                        )
                    }

                    AnimatedVisibility(
                        visible = showReasoning,
                        enter = UgoMotion.expandEnter(),
                        exit = UgoMotion.expandExit(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(bottom = 4.dp),
                        ) {
                            if (outcome.result.ragionamento.isNotBlank()) {
                                Text(
                                    text = outcome.result.ragionamento,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontStyle = FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            outcome.result.alimenti
                                .filter { it.ragionamento.isNotBlank() }
                                .forEach { food ->
                                    Text(
                                        text = "• ${food.nome}: ${food.ragionamento}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontStyle = FontStyle.Italic,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            if (outcome.result.fattoriIncertezza.isNotEmpty()) {
                                Text(
                                    text = "Fattori di incertezza: ${outcome.result.fattoriIncertezza.joinToString(", ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

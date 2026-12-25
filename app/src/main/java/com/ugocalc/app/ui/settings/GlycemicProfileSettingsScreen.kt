package com.ugocalc.app.ui.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ugocalc.app.domain.glycemic.GlycemicCurveCalculator
import com.ugocalc.app.domain.glycemic.GlycemicProfilePreset
import com.ugocalc.app.domain.glycemic.InsulinBolusInput
import com.ugocalc.app.domain.glycemic.InsulinType
import com.ugocalc.app.domain.model.CalculatedFoodLine
import com.ugocalc.app.domain.model.Confidence
import com.ugocalc.app.domain.model.FoodMatch
import com.ugocalc.app.domain.model.NormalizedFoodEntry
import com.ugocalc.app.domain.model.RecognizedFood
import com.ugocalc.app.ui.components.BannerTone
import com.ugocalc.app.ui.components.EditorialDetailScaffold
import com.ugocalc.app.ui.components.GlycemicCurveCard
import com.ugocalc.app.ui.components.StatusBanner
import com.ugocalc.app.ui.components.UgoCard
import com.ugocalc.app.ui.components.UgoMotion
import com.ugocalc.app.ui.components.UgoSectionHeader
import com.ugocalc.app.ui.components.UgoSegmentedControl
import com.ugocalc.app.ui.components.UgoSwitch
import com.ugocalc.app.ui.components.fluidReveal
import com.ugocalc.app.ui.components.springPressScale
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.roundToInt

private val SAMPLE_ITALIAN_MEAL_LINES = listOf(
    CalculatedFoodLine(
        recognizedFood = RecognizedFood(
            nome = "Pasta di semola",
            pesoStimatoG = 80.0,
            commento = "",
            confidenza = Confidence.ALTO,
        ),
        match = FoodMatch("Pasta di semola", "Pasta di semola", false, Confidence.ALTO),
        tableEntry = NormalizedFoodEntry(
            nome = "Pasta di semola",
            choPer100g = 72.0,
            grassiPer100g = 1.5,
            proteinePer100g = 12.5,
            indiceGlicemico = 49,
        ),
    ),
    CalculatedFoodLine(
        recognizedFood = RecognizedFood(
            nome = "Olio extravergine d'oliva",
            pesoStimatoG = 10.0,
            commento = "",
            confidenza = Confidence.ALTO,
        ),
        match = FoodMatch("Olio extravergine d'oliva", "Olio extravergine d'oliva", false, Confidence.ALTO),
        tableEntry = NormalizedFoodEntry(
            nome = "Olio extravergine d'oliva",
            choPer100g = 0.0,
            grassiPer100g = 99.9,
            proteinePer100g = 0.0,
            indiceGlicemico = 0,
        ),
    ),
    CalculatedFoodLine(
        recognizedFood = RecognizedFood(
            nome = "Petto di pollo",
            pesoStimatoG = 100.0,
            commento = "",
            confidenza = Confidence.ALTO,
        ),
        match = FoodMatch("Petto di pollo", "Petto di pollo", false, Confidence.ALTO),
        tableEntry = NormalizedFoodEntry(
            nome = "Petto di pollo",
            choPer100g = 0.0,
            grassiPer100g = 1.2,
            proteinePer100g = 23.0,
            indiceGlicemico = 0,
        ),
    ),
)

private val SAMPLE_PIZZA_MEAL_LINES = listOf(
    CalculatedFoodLine(
        recognizedFood = RecognizedFood(
            nome = "Pizza margherita",
            pesoStimatoG = 200.0,
            commento = "",
            confidenza = Confidence.ALTO,
        ),
        match = FoodMatch("Pizza margherita", "Pizza margherita", false, Confidence.ALTO),
        tableEntry = NormalizedFoodEntry(
            nome = "Pizza margherita",
            choPer100g = 30.0,
            grassiPer100g = 16.0,
            proteinePer100g = 15.0,
            indiceGlicemico = 65,
        ),
    ),
)

private enum class SampleMealPreset(val label: String, val subtitle: String, val lines: List<CalculatedFoodLine>) {
    PASTA("Pasta, olio e pollo", "80g pasta + 10g olio EVO + 100g pollo (58g CHO · 2,4 FPU)", SAMPLE_ITALIAN_MEAL_LINES),
    PIZZA("Pizza margherita", "200g pizza margherita (60g CHO · 32g grassi · 30g prot · 4,1 FPU)", SAMPLE_PIZZA_MEAL_LINES),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GlycemicProfileSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val settings = state.userSettings
    var previewBaselineMgDl by remember(settings.glycemicProfilePreset) {
        mutableIntStateOf(settings.toGlycemicProfile().baselineGlucoseMgDl.roundToInt())
    }
    var selectedSampleMeal by remember { mutableStateOf(SampleMealPreset.PASTA) }
    var previewManualInsulin by remember(selectedSampleMeal, settings.glycemicProfilePreset) {
        mutableStateOf<Double?>(null)
    }
    var previewIncludeCorrection by remember { mutableStateOf(true) }
    var previewIncludeFpuOverride by remember(settings.includeFpuInBolus) {
        mutableStateOf<Boolean?>(null)
    }
    var previewSplitFpu by remember { mutableStateOf(true) }

    val profile = remember(
        settings.glycemicProfilePreset,
        settings.carbSensitivityMgDlPer10g,
        settings.targetPostPrandialMaxMgDl,
        settings.icrGramsPerUnit,
        settings.isfMgDlPerUnit,
        settings.targetPreMealMgDl,
        settings.insulinType,
        settings.includeFpuInBolus,
        previewBaselineMgDl,
    ) {
        settings.toGlycemicProfile().copy(baselineGlucoseMgDl = previewBaselineMgDl.toDouble())
    }

    val effectiveIncludeFpu = previewIncludeFpuOverride ?: profile.includeFpuInBolus
    val sampleSimulation = remember(
        profile,
        selectedSampleMeal,
        previewManualInsulin,
        previewIncludeCorrection,
        effectiveIncludeFpu,
        previewSplitFpu,
    ) {
        GlycemicCurveCalculator.simulateMeal(
            lines = selectedSampleMeal.lines,
            profile = profile,
            bolusInput = InsulinBolusInput(
                manualUnits = previewManualInsulin,
                includeCorrection = previewIncludeCorrection,
                includeFpuBolus = effectiveIncludeFpu,
                splitFpuBolus = previewSplitFpu,
            ),
        )
    }
    val haptic = LocalHapticFeedback.current

    EditorialDetailScaffold(
        title = "Profilo Glicemico",
        onBack = onBack,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "toggle_curve_card") {
                UgoCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fluidReveal(index = 0),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Mostra curva glicemica nei risultati",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Visualizza la simulazione post-prandiale (CHO, grassi/proteine e insulina) nei risultati e la timeline in cronologia.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        UgoSwitch(
                            checked = settings.showGlycemicCurve,
                            onCheckedChange = viewModel::setShowGlycemicCurve,
                        )
                    }
                }
            }

            item(key = "preset_card") {
                UgoCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fluidReveal(index = 1),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    UgoSectionHeader(
                        title = "Profilo metabolico",
                        subtitle = "Scegli il profilo più adatto: il modello si adatta automaticamente",
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GlycemicProfilePreset.entries.forEach { preset ->
                            val selected = profile.preset == preset
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.applyGlycemicProfilePreset(preset)
                                },
                                label = { Text(preset.label) },
                            )
                        }
                    }
                }
            }

            item(key = "parameters_card") {
                UgoCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fluidReveal(index = 2)
                        .animateContentSize(animationSpec = UgoMotion.sizeSpring()),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    AnimatedContent(
                        targetState = profile.usesInsulinModel,
                        transitionSpec = { UgoMotion.stateCrossfade() },
                        label = "glycemic_params_mode",
                    ) { usesInsulin ->
                        Column {
                            if (usesInsulin) {
                                UgoSectionHeader(
                                    title = "Parametri terapia insulinica",
                                    subtitle = "Usati per stimare il bolo da ICR/ISF e simulare la curva (modificabili anche per singolo pasto)",
                                )
                                Spacer(modifier = Modifier.height(14.dp))

                                val icrDisplay = formatHalfStep(settings.icrGramsPerUnit)
                                ParameterDecimalSliderWithSteppers(
                                    label = "Rapporto CHO / Insulina (ICR)",
                                    valueText = "1 U ogni $icrDisplay g CHO",
                                    value = settings.icrGramsPerUnit.toFloat(),
                                    valueRange = 3f..30f,
                                    step = 0.5f,
                                    onValueChange = { raw ->
                                        val snapped = (round(raw * 2.0) / 2.0).coerceIn(3.0, 30.0)
                                        viewModel.setIcrGramsPerUnit(snapped)
                                    },
                                    onStep = { delta ->
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val next = (round((settings.icrGramsPerUnit + delta) * 2.0) / 2.0).coerceIn(3.0, 30.0)
                                        viewModel.setIcrGramsPerUnit(next)
                                    },
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                ParameterSliderWithSteppers(
                                    label = "Sensibilità insulinica (ISF / Correzione)",
                                    valueText = "1 U = −${settings.isfMgDlPerUnit} mg/dL",
                                    value = settings.isfMgDlPerUnit.toFloat(),
                                    valueRange = 15f..120f,
                                    step = 5,
                                    onValueChange = { viewModel.setIsfMgDlPerUnit(it.roundToInt()) },
                                    onStep = { delta ->
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.setIsfMgDlPerUnit(settings.isfMgDlPerUnit + delta)
                                    },
                                )

                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Impatto CHO senza insulina derivato da ISF/ICR: +${profile.effectiveCarbSensitivityPer10g.roundToInt()} mg/dL ogni 10g CHO.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                ParameterSliderWithSteppers(
                                    label = "Glicemia target pre-pasto",
                                    valueText = "${settings.targetPreMealMgDl} mg/dL",
                                    value = settings.targetPreMealMgDl.toFloat(),
                                    valueRange = 80f..150f,
                                    step = 5,
                                    onValueChange = { viewModel.setTargetPreMealMgDl(it.roundToInt()) },
                                    onStep = { delta ->
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.setTargetPreMealMgDl(settings.targetPreMealMgDl + delta)
                                    },
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                ParameterSliderWithSteppers(
                                    label = "Target massimo post-prandiale",
                                    valueText = "≤ ${settings.targetPostPrandialMaxMgDl} mg/dL",
                                    value = settings.targetPostPrandialMaxMgDl.toFloat(),
                                    valueRange = 120f..220f,
                                    step = 5,
                                    onValueChange = { viewModel.setTargetPostPrandialMaxMgDl(it.roundToInt()) },
                                    onStep = { delta ->
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.setTargetPostPrandialMaxMgDl(settings.targetPostPrandialMaxMgDl + delta)
                                    },
                                )

                                Spacer(modifier = Modifier.height(14.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                Spacer(modifier = Modifier.height(12.dp))

                                Text(
                                    text = "Tipo di insulina rapida",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    InsulinType.entries.forEach { type ->
                                        FilterChip(
                                            selected = settings.insulinType == type,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                viewModel.setInsulinType(type)
                                            },
                                            label = { Text(type.shortLabel) },
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                val activeType = settings.insulinType
                                val diaHours = if (activeType.durationMinutes.roundToInt() % 60 == 0) {
                                    "${activeType.durationMinutes.roundToInt() / 60}h"
                                } else {
                                    "%.1fh".format(Locale.ITALIAN, activeType.durationMinutes / 60.0)
                                }
                                Text(
                                    text = "${activeType.examples} · picco ~${activeType.peakMinutes.roundToInt()} min · durata ~$diaHours",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )

                                Spacer(modifier = Modifier.height(12.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                        Text(
                                            text = "Includi grassi e proteine (FPU) nel bolo",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = "Ogni FPU (100 kcal da grassi e proteine) oltre 0,5 FPU viene convertita in ~6g di CHO lenti nel calcolo automatico.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    UgoSwitch(
                                        checked = settings.includeFpuInBolus,
                                        onCheckedChange = viewModel::setIncludeFpuInBolus,
                                    )
                                }
                            } else {
                                UgoSectionHeader(
                                    title = "Parametri personalizzati",
                                    subtitle = "Affina la sensibilità ai carboidrati e il target (la glicemia pre-pasto si inserisce sul singolo pasto)",
                                )
                                Spacer(modifier = Modifier.height(14.dp))

                                ParameterSliderWithSteppers(
                                    label = "Sensibilità carboidrati",
                                    valueText = "+${settings.carbSensitivityMgDlPer10g} mg/dL per 10g CHO",
                                    value = settings.carbSensitivityMgDlPer10g.toFloat(),
                                    valueRange = 10f..50f,
                                    step = 2,
                                    onValueChange = { viewModel.setCarbSensitivityMgDlPer10g(it.roundToInt()) },
                                    onStep = { delta ->
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.setCarbSensitivityMgDlPer10g(settings.carbSensitivityMgDlPer10g + delta)
                                    },
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                ParameterSliderWithSteppers(
                                    label = "Target massimo post-prandiale",
                                    valueText = "≤ ${settings.targetPostPrandialMaxMgDl} mg/dL",
                                    value = settings.targetPostPrandialMaxMgDl.toFloat(),
                                    valueRange = 120f..200f,
                                    step = 5,
                                    onValueChange = { viewModel.setTargetPostPrandialMaxMgDl(it.roundToInt()) },
                                    onStep = { delta ->
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.setTargetPostPrandialMaxMgDl(settings.targetPostPrandialMaxMgDl + delta)
                                    },
                                )
                            }
                        }
                    }
                }
            }

            item(key = "preview_header") {
                Column(
                    modifier = Modifier.fluidReveal(index = 3),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    UgoSectionHeader(
                        title = "Anteprima live su pasto tipo",
                        subtitle = selectedSampleMeal.subtitle,
                    )
                    UgoSegmentedControl(
                        options = SampleMealPreset.entries,
                        selectedOption = selectedSampleMeal,
                        onSelect = { selectedSampleMeal = it },
                        labelFor = { it.label },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            item(key = "preview_curve") {
                GlycemicCurveCard(
                    simulation = sampleSimulation,
                    targetMaxMgDl = profile.targetPostPrandialMaxMgDl,
                    onAdjustBaseline = { delta ->
                        previewBaselineMgDl = (previewBaselineMgDl + delta).coerceIn(40, 400)
                    },
                    onSetBaseline = { value ->
                        previewBaselineMgDl = value.coerceIn(40, 400)
                    },
                    onAdjustInsulin = if (profile.usesInsulinModel) { delta ->
                        val current = previewManualInsulin
                            ?: sampleSimulation.insulinBolus?.totalUnits
                            ?: 0.0
                        previewManualInsulin = (round((current + delta) * 2.0) / 2.0).coerceIn(0.0, 100.0)
                    } else null,
                    onSetManualInsulin = if (profile.usesInsulinModel) { units ->
                        previewManualInsulin = units?.coerceIn(0.0, 100.0)
                    } else null,
                    includeCorrectionBolus = previewIncludeCorrection,
                    onToggleIncludeCorrection = if (profile.usesInsulinModel) {
                        { previewIncludeCorrection = !previewIncludeCorrection }
                    } else null,
                    includeFpuBolus = effectiveIncludeFpu,
                    onToggleIncludeFpu = if (profile.usesInsulinModel) {
                        { previewIncludeFpuOverride = !effectiveIncludeFpu }
                    } else null,
                    splitFpuBolus = previewSplitFpu,
                    onToggleSplitFpu = if (profile.usesInsulinModel) {
                        { previewSplitFpu = !previewSplitFpu }
                    } else null,
                )
            }

            item(key = "disclaimer") {
                StatusBanner(
                    icon = Icons.Outlined.Info,
                    title = "Simulazione educativa — non dispositivo medico",
                    subtitle = if (profile.usesInsulinModel) {
                        "Nel profilo Diabete la curva combina assorbimento dei carboidrati, quota ritardata grassi/proteine (FPU) e farmacodinamica dell'insulina rapida (da ICR/ISF o dose manuale). I valori sono solo indicativi e non sostituiscono glucometro, CGM o indicazioni del diabetologo."
                    } else {
                        "La curva stima la risposta glicemica post-prandiale combinando carboidrati, indice glicemico, grassi e proteine. Non sostituisce glucometro, CGM o indicazioni mediche."
                    },
                    tone = BannerTone.INFO,
                )
            }
        }
    }
}

private fun formatHalfStep(v: Double): String =
    if (abs(v - v.roundToInt()) < 0.05) v.roundToInt().toString()
    else "%.1f".format(Locale.ITALIAN, v)

@Composable
private fun ParameterDecimalSliderWithSteppers(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    step: Float,
    onValueChange: (Float) -> Unit,
    onStep: (Float) -> Unit,
) {
    val stepLabel = if (abs(step - step.roundToInt()) < 0.05f) "${step.roundToInt()}" else "%.1f".format(Locale.ITALIAN, step)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StepperChip(
                text = "-$stepLabel",
                enabled = value > valueRange.start + 0.01f,
                onClick = { onStep(-step) },
            )
            Slider(
                value = value.coerceIn(valueRange.start, valueRange.endInclusive),
                onValueChange = onValueChange,
                valueRange = valueRange,
                modifier = Modifier.weight(1f),
            )
            StepperChip(
                text = "+$stepLabel",
                enabled = value < valueRange.endInclusive - 0.01f,
                onClick = { onStep(step) },
            )
        }
    }
}

@Composable
private fun ParameterSliderWithSteppers(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    step: Int,
    onValueChange: (Float) -> Unit,
    onStep: (Int) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StepperChip(
                text = "-$step",
                enabled = value > valueRange.start,
                onClick = { onStep(-step) },
            )
            Slider(
                value = value.coerceIn(valueRange.start, valueRange.endInclusive),
                onValueChange = onValueChange,
                valueRange = valueRange,
                modifier = Modifier.weight(1f),
            )
            StepperChip(
                text = "+$step",
                enabled = value < valueRange.endInclusive,
                onClick = { onStep(step) },
            )
        }
    }
}

@Composable
private fun StepperChip(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        shape = RoundedCornerShape(50),
        color = if (enabled) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (enabled) 0.7f else 0.3f),
        ),
        modifier = Modifier.springPressScale(interaction, pressedScale = 0.90f),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

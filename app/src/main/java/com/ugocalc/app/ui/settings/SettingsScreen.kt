package com.ugocalc.app.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import coil.compose.AsyncImage
import com.ugocalc.app.BuildConfig
import com.ugocalc.app.R
import com.ugocalc.app.data.local.prefs.AppTheme
import com.ugocalc.app.ui.components.EditorialCanvasShell
import com.ugocalc.app.ui.components.EditorialSectionLabel
import com.ugocalc.app.ui.components.EditorialTopBar
import com.ugocalc.app.ui.components.FloatingCircleIconButton
import com.ugocalc.app.ui.components.FloatingTopBarPill
import com.ugocalc.app.ui.components.UgoCard
import com.ugocalc.app.ui.components.UgoMotion
import com.ugocalc.app.ui.components.fluidReveal
import com.ugocalc.app.ui.components.isDarkSurfaceTheme
import com.ugocalc.app.ui.components.springChevronRotation
import com.ugocalc.app.ui.components.springPressScale
import com.ugocalc.app.ui.theme.UgoSemanticColors

private data class SettingsMenuItemData(
    val id: String,
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val badgeText: String? = null,
    val badgePositive: Boolean = true,
    val iconTint: Color? = null,
    val onClick: () -> Unit,
)

private data class SettingsSectionData(
    val title: String,
    val items: List<SettingsMenuItemData>,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenApi: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenPreferredModel: () -> Unit,
    onOpenStageModels: () -> Unit = {},
    onOpenNormalizationModel: () -> Unit,
    onOpenShadowModel: () -> Unit,
    onOpenConfidence: () -> Unit,
    onOpenTables: () -> Unit,
    onOpenChangelog: () -> Unit,
    onOpenHistoryChart: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenScaleCalibrations: () -> Unit,
    onOpenRecipes: () -> Unit,
    onOpenAccount: () -> Unit = {},
    onOpenCostManagement: () -> Unit = {},
    onOpenBiasEvolution: () -> Unit = {},
    onOpenGlycemicProfile: () -> Unit = {},
    hasUpdateAvailable: Boolean = false,
    showBackButton: Boolean = true,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val availableModels by viewModel.availableModels.collectAsState()
    val configuredProviders by viewModel.configuredProviders.collectAsState()
    var advancedExpanded by rememberSaveable { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshAvailableModels()
    }

    val configuredCount = configuredProviders.values.count { it }
    val settings = state.userSettings
    val activeThemeLabel = when (settings.theme) {
        AppTheme.LIGHT -> "Chiaro"
        AppTheme.DARK -> "Scuro"
        AppTheme.SYSTEM -> "Sistema"
    }
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val isDark = isDarkSurfaceTheme()

    val mainSections = listOf(
        SettingsSectionData(
            title = "Account & AI",
            items = listOf(
                SettingsMenuItemData(
                    id = "account",
                    icon = Icons.Outlined.Person,
                    title = "Account",
                    subtitle = "Accesso, condivisione e bias globale",
                    onClick = onOpenAccount,
                ),
                SettingsMenuItemData(
                    id = "api",
                    icon = Icons.Outlined.Key,
                    title = "API e Provider AI",
                    subtitle = if (configuredCount == 0) {
                        "Configura Gemini, OpenAI, Anthropic o AWS"
                    } else {
                        "${availableModels.size} ${if (availableModels.size == 1) "modello disponibile" else "modelli disponibili"}"
                    },
                    badgeText = when (configuredCount) {
                        0 -> "Richiesto"
                        1 -> "1 attivo"
                        else -> "$configuredCount attivi"
                    },
                    badgePositive = configuredCount > 0,
                    onClick = onOpenApi,
                ),
                SettingsMenuItemData(
                    id = "preferred_models",
                    icon = Icons.Outlined.AutoAwesome,
                    title = "Modelli preferiti & Effort",
                    subtitle = when (settings.preferredModelIds.size) {
                        0 -> "Scelta manuale prima dello scatto"
                        1 -> "1 modello preferito attivo"
                        else -> "${settings.preferredModelIds.size} modelli preferiti attivi"
                    },
                    badgeText = settings.perceptionEffort.label,
                    onClick = onOpenPreferredModel,
                ),
                SettingsMenuItemData(
                    id = "stage_models",
                    icon = Icons.Outlined.Layers,
                    title = "Modello & effort per passaggio",
                    subtitle = "Percezione, arbitrato, matching, normalizzazione, ricerca online",
                    badgeText = (settings.stageModelUids.size + settings.stageEfforts.size).takeIf { it > 0 }?.let { "$it attivi" },
                    iconTint = UgoSemanticColors.protein,
                    onClick = onOpenStageModels,
                ),
            ),
        ),
        SettingsSectionData(
            title = "Aspetto & Dati",
            items = listOf(
                SettingsMenuItemData(
                    id = "accessibility",
                    icon = Icons.Outlined.Palette,
                    title = "Tema e accessibilità",
                    subtitle = "Tema $activeThemeLabel · Testo ${(settings.textScale * 100).toInt()}%",
                    iconTint = MaterialTheme.colorScheme.tertiary,
                    onClick = onOpenAccessibility,
                ),
                SettingsMenuItemData(
                    id = "glycemic_profile",
                    icon = Icons.AutoMirrored.Outlined.ShowChart,
                    title = "Curva e profilo glicemico",
                    subtitle = run {
                        val gp = settings.toGlycemicProfile()
                        if (!settings.showGlycemicCurve) {
                            "Nascosta nei risultati"
                        } else if (gp.usesInsulinModel) {
                            val icrText = if (kotlin.math.abs(gp.icrGramsPerUnit - kotlin.math.round(gp.icrGramsPerUnit)) < 0.05) {
                                gp.icrGramsPerUnit.toInt().toString()
                            } else {
                                "%.1f".format(java.util.Locale.ITALIAN, gp.icrGramsPerUnit)
                            }
                            "Attiva · Diabete (ICR 1:$icrText · ISF ${gp.isfMgDlPerUnit.toInt()})"
                        } else {
                            "Attiva · ${gp.preset.label}"
                        }
                    },
                    badgeText = if (settings.showGlycemicCurve) "Attiva" else "Off",
                    badgePositive = settings.showGlycemicCurve,
                    iconTint = MaterialTheme.colorScheme.secondary,
                    onClick = onOpenGlycemicProfile,
                ),
                SettingsMenuItemData(
                    id = "backup",
                    icon = Icons.Outlined.Backup,
                    title = "Backup e ripristino",
                    subtitle = "Esporta, importa o ripristina i dati locali",
                    iconTint = UgoSemanticColors.protein,
                    onClick = onOpenBackup,
                ),
                SettingsMenuItemData(
                    id = "changelog",
                    icon = Icons.Outlined.SystemUpdate,
                    title = "Software e aggiornamenti",
                    subtitle = if (hasUpdateAvailable) {
                        "Aggiornamento disponibile · attuale v${BuildConfig.VERSION_NAME}"
                    } else {
                        "Versione ${BuildConfig.VERSION_NAME} e storico rilasci"
                    },
                    badgeText = if (hasUpdateAvailable) "Nuova" else null,
                    badgePositive = true,
                    onClick = onOpenChangelog,
                ),
            ),
        ),
    )

    val advancedItems = listOf(
        SettingsMenuItemData(
            id = "normalization_models",
            icon = Icons.Outlined.Tune,
            title = "Modelli per normalizzazione",
            subtitle = if (settings.enabledNormalizationModelIds.isEmpty()) {
                "Tutti i modelli attivi"
            } else {
                "${settings.enabledNormalizationModelIds.size} modelli selezionati"
            },
            onClick = onOpenNormalizationModel,
        ),
        SettingsMenuItemData(
            id = "confidence",
            icon = Icons.Outlined.Verified,
            title = "Livello di confidenza",
            subtitle = if (settings.confidenceIndicatorEnabled) {
                "Avviso attivo sotto ${settings.confidenceAlertThresholdPercent}%"
            } else {
                "Avviso bassa confidenza disattivato"
            },
            badgeText = if (settings.confidenceIndicatorEnabled) "${settings.confidenceAlertThresholdPercent}%" else null,
            onClick = onOpenConfidence,
        ),
        SettingsMenuItemData(
            id = "favorites",
            icon = Icons.Outlined.StarOutline,
            title = "Preferiti in Home",
            subtitle = if (settings.favoritesEnabled) "Visibili in Homepage" else "Nascosti",
            badgeText = if (settings.favoritesEnabled) "Attivi" else "Off",
            badgePositive = settings.favoritesEnabled,
            onClick = onOpenFavorites,
        ),
        SettingsMenuItemData(
            id = "history_chart",
            icon = Icons.Outlined.BarChart,
            title = "Grafico cronologia",
            subtitle = if (settings.historyChartEnabled) "Visibile in Cronologia" else "Nascosto",
            onClick = onOpenHistoryChart,
        ),
        SettingsMenuItemData(
            id = "permissions",
            icon = Icons.Outlined.Security,
            title = "Permessi",
            subtitle = "Fotocamera e notifiche in background",
            onClick = onOpenPermissions,
        ),
        SettingsMenuItemData(
            id = "scale_calibrations",
            icon = Icons.Outlined.Straighten,
            title = "Calibrazioni scala",
            subtitle = "Stoviglie e riferimenti corporei calibrati",
            onClick = onOpenScaleCalibrations,
        ),
        SettingsMenuItemData(
            id = "cost",
            icon = Icons.Outlined.Payments,
            title = "Gestione Costi",
            subtitle = "Monitoraggio spese per API e modelli",
            onClick = onOpenCostManagement,
        ),
        SettingsMenuItemData(
            id = "bias_evolution",
            icon = Icons.Outlined.Psychology,
            title = "BIAS & Evoluzione",
            subtitle = "Motore V2, peso vero e fattori appresi",
            badgeText = if (settings.v2VisibleModeEnabled) "V2" else if (settings.v2ShadowModeEnabled) "Shadow" else null,
            onClick = onOpenBiasEvolution,
        ),
        SettingsMenuItemData(
            id = "shadow_models",
            icon = Icons.Outlined.Science,
            title = "Modelli V2 shadow",
            subtitle = "Seleziona i modelli da testare in shadow mode",
            badgeText = if (settings.shadowModelIds.isNotEmpty()) "${settings.shadowModelIds.size}" else null,
            onClick = onOpenShadowModel,
        ),
    )

    EditorialCanvasShell(
        topBar = {
            EditorialTopBar(
                leading = {
                    if (showBackButton) {
                        FloatingCircleIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Indietro",
                            onClick = onBack,
                        )
                    } else {
                        Surface(
                            modifier = Modifier.size(42.dp),
                            shape = CircleShape,
                            color = if (isDark) {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLowest
                            },
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                            shadowElevation = if (isDark) 0.dp else 2.dp,
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                Image(
                                    painter = painterResource(id = R.drawable.ugocalc_logo),
                                    contentDescription = "UgoCalc",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape),
                                )
                            }
                        }
                    }
                },
                trailing = {
                    FloatingTopBarPill(
                        text = if (hasUpdateAvailable) "Aggiorna · v${BuildConfig.VERSION_NAME}" else "v${BuildConfig.VERSION_NAME}",
                        onClick = onOpenChangelog,
                        highlight = hasUpdateAvailable,
                    )
                },
            )
        },
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = navBarBottom + 108.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item(key = "settings_title") {
                Text(
                    text = "Impostazioni",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fluidReveal(index = 0),
                )
            }

            mainSections.forEachIndexed { sectionIndex, section ->
                item(key = "section_${section.title}", contentType = "settings_section") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fluidReveal(index = sectionIndex),
                    ) {
                        EditorialSectionLabel(title = section.title)
                        UgoCard(modifier = Modifier.fillMaxWidth()) {
                            section.items.forEachIndexed { index, item ->
                                SettingsMenuItemRow(item = item)
                                if (index < section.items.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 56.dp, end = 16.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "advanced_section") {
                val advancedStatusLabel = when {
                    settings.v2VisibleModeEnabled -> "V2"
                    settings.v2ShadowModeEnabled -> "Shadow"
                    else -> null
                }
                UgoCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fluidReveal(index = mainSections.size),
                ) {
                    val advInteraction = androidx.compose.runtime.remember {
                        androidx.compose.foundation.interaction.MutableInteractionSource()
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .springPressScale(advInteraction, pressedScale = 0.985f)
                            .clickable(
                                interactionSource = advInteraction,
                                indication = androidx.compose.foundation.LocalIndication.current,
                            ) { advancedExpanded = !advancedExpanded }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Science,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Avanzate & Motore V2",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "BIAS, modelli shadow, calibrazioni scala, costi, permessi",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (advancedStatusLabel != null) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = advancedStatusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = if (advancedExpanded) "Comprimi" else "Espandi",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.springChevronRotation(advancedExpanded),
                        )
                    }

                    AnimatedVisibility(
                        visible = advancedExpanded,
                        enter = UgoMotion.expandEnter(),
                        exit = UgoMotion.expandExit(),
                    ) {
                        Column {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            )
                            advancedItems.forEachIndexed { index, item ->
                                SettingsMenuItemRow(item = item)
                                if (index < advancedItems.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 56.dp, end = 16.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "footer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fluidReveal(index = mainSections.size + 1)
                        .padding(top = 8.dp, bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AsyncImage(
                        model = R.drawable.ugocalc_logo,
                        contentDescription = null,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp)),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "UgoCalc",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Versione ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsMenuItemRow(item: SettingsMenuItemData) {
    val interaction = androidx.compose.runtime.remember {
        androidx.compose.foundation.interaction.MutableInteractionSource()
    }
    val resolvedTint = item.iconTint ?: MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .springPressScale(interaction, pressedScale = 0.982f, pressedAlpha = 0.94f)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = item.onClick,
            )
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(resolvedTint.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = resolvedTint,
                modifier = Modifier.size(20.dp),
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        item.badgeText?.let { badge ->
            Surface(
                shape = RoundedCornerShape(50),
                color = if (item.badgePositive) {
                    UgoSemanticColors.successContainer
                } else {
                    UgoSemanticColors.warningContainer
                },
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (item.badgePositive) {
                        UgoSemanticColors.onSuccessContainer
                    } else {
                        UgoSemanticColors.onWarningContainer
                    },
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

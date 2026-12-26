package com.ugocalc.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ugocalc.app.domain.model.AiEffort
import com.ugocalc.app.domain.model.AiModel
import com.ugocalc.app.domain.model.AiStage
import com.ugocalc.app.ui.components.EditorialDetailScaffold
import com.ugocalc.app.ui.components.UgoCard

/**
 * Impostazioni > Modello & effort per passaggio: permette di scegliere, per ogni passaggio della
 * pipeline AI, modello ed effort indipendenti. "Predefinito" = comportamento standard dell'app.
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

    EditorialDetailScaffold(title = "Modello & effort per passaggio", onBack = onBack) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(
                    "Scegli modello ed effort di ogni passaggio. \"Predefinito\" usa il modello e l'effort globali " +
                        "(matching e normalizzazione sono limitati a Low per risparmiare).",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            items(AiStage.entries.toList()) { stage ->
                StageCard(
                    stage = stage,
                    models = availableModels,
                    selectedModelUid = settings.stageModelUids[stage.name],
                    selectedEffort = settings.stageEfforts[stage.name],
                    onModel = { viewModel.setStageModel(stage, it) },
                    onEffort = { viewModel.setStageEffort(stage, it) },
                )
            }
        }
    }
}

@Composable
private fun StageCard(
    stage: AiStage,
    models: List<AiModel>,
    selectedModelUid: String?,
    selectedEffort: AiEffort?,
    onModel: (String?) -> Unit,
    onEffort: (AiEffort?) -> Unit,
) {
    UgoCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stage.label, style = MaterialTheme.typography.titleMedium)
            Text(stage.description, style = MaterialTheme.typography.bodySmall)

            if (stage.supportsModelOverride) {
                var expanded by remember { mutableStateOf(false) }
                val current = models.firstOrNull { it.uid == selectedModelUid }
                OutlinedButton(onClick = { expanded = true }) {
                    Text("Modello: " + (current?.displayName ?: selectedModelUid?.substringAfter("::") ?: "Predefinito"))
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(
                        text = { Text("Predefinito") },
                        onClick = { onModel(null); expanded = false },
                    )
                    models.forEach { model ->
                        DropdownMenuItem(
                            text = { Text(model.displayName) },
                            onClick = { onModel(model.uid); expanded = false },
                        )
                    }
                }
            } else {
                Text(
                    when (stage) {
                        AiStage.PERCEPTION -> "Modello: scelto per ogni analisi (Home / Modelli preferiti)"
                        else -> "Modello: Impostazioni > Normalizzazione"
                    },
                    style = MaterialTheme.typography.labelMedium,
                )
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedEffort == null,
                    onClick = { onEffort(null) },
                    label = { Text("Predefinito") },
                )
                AiEffort.entries.forEach { effort ->
                    FilterChip(
                        selected = selectedEffort == effort,
                        onClick = { onEffort(effort) },
                        label = { Text(effort.label) },
                    )
                }
            }
        }
    }
}

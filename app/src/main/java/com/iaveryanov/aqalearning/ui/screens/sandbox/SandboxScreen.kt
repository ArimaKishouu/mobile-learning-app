package com.iaveryanov.aqalearning.ui.screens.sandbox

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun SandboxScreen(
    viewModel: SandboxViewModel = viewModel(factory = SandboxViewModelFactory()),
) {
    val state by viewModel.uiState.collectAsState()
    val selected = state.selectedScenario

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Spacer(modifier = Modifier.height(8.dp)) }
        item {
            Text(
                text = "Sandbox",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }
        item {
            Text(
                text = "Ограниченная инженерная среда: правь фрагмент и запускай rule-based проверку.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        item {
            Text(
                text = "Сценарии",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
            )
        }
        items(state.scenarios) { scenario ->
            OutlinedButton(
                onClick = { viewModel.selectScenario(scenario.id) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (scenario.id == state.selectedScenarioId) "• ${scenario.title}" else scenario.title,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (selected != null) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(text = selected.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(text = selected.goal, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = state.editedSnippet,
                    onValueChange = viewModel::onSnippetChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    label = { Text("Редактируемый фрагмент") },
                    singleLine = false,
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = viewModel::checkSolution,
                        enabled = !state.isChecking,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (state.isChecking) "Проверка..." else "Запустить проверку")
                    }
                    TextButton(
                        onClick = {
                            viewModel.selectScenario(selected.id)
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Сбросить фрагмент")
                    }
                }
            }

            val result = state.validationResult
            if (result != null) {
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (result.isCorrect) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.errorContainer
                            },
                        ),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = if (result.isCorrect) "Результат: корректно" else "Результат: есть ошибка",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(text = result.message, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                item {
                    TheoryLikeBlock(title = "Подсказка", text = result.hint)
                }
                item {
                    TheoryLikeBlock(title = "Краткий разбор ошибки", text = result.errorReview)
                }
            } else {
                item {
                    TheoryLikeBlock(title = "Подсказка", text = selected.hint)
                }
            }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun TheoryLikeBlock(title: String, text: String) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
            Text(text = text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}


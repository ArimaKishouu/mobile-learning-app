package com.iaveryanov.aqalearning.ui.screens.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.iaveryanov.aqalearning.data.model.PracticeTask

@Composable
fun TaskScreen(
    moduleId: String,
    viewModel: TaskViewModel = viewModel(factory = TaskViewModelFactory(moduleId = moduleId)),
) {
    val state by viewModel.uiState.collectAsState()
    val task = state.currentTask

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Spacer(modifier = Modifier.height(8.dp)) }
        item {
            Text(
                text = "Практика: ${state.moduleTitle}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }
        item {
            Text(
                text = "Задание ${state.currentTaskIndex + 1} из ${state.tasks.size}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (task == null) {
            item {
                Text(text = "Для этого модуля пока нет заданий.")
            }
            return@LazyColumn
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = task.topic,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = task.question,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        when (task) {
            is PracticeTask.SingleChoice -> {
                itemsIndexed(task.options) { index, option ->
                    SingleOptionRow(
                        text = option,
                        selected = state.singleSelectedIndex == index,
                        onClick = { viewModel.selectSingle(index) },
                    )
                }
            }

            is PracticeTask.LocatorChoice -> {
                itemsIndexed(task.options) { index, option ->
                    SingleOptionRow(
                        text = option,
                        selected = state.singleSelectedIndex == index,
                        onClick = { viewModel.selectSingle(index) },
                    )
                }
            }

            is PracticeTask.MultipleChoice -> {
                itemsIndexed(task.options) { index, option ->
                    MultipleOptionRow(
                        text = option,
                        selected = index in state.multipleSelectedIndices,
                        onClick = { viewModel.toggleMultiple(index) },
                    )
                }
            }

            is PracticeTask.StepOrder -> {
                itemsIndexed(state.orderedSteps) { index, step ->
                    StepOrderRow(
                        index = index,
                        text = step,
                        onMoveUp = { viewModel.moveStepUp(index) },
                        onMoveDown = { viewModel.moveStepDown(index) },
                    )
                }
            }
        }

        item {
            Button(
                onClick = viewModel::checkAnswer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Проверить ответ")
            }
        }

        item {
            when (val result = state.answerState) {
                TaskAnswerState.NotChecked -> Unit
                is TaskAnswerState.Checked -> {
                    ResultCard(
                        isCorrect = result.isCorrect,
                        explanation = result.explanation,
                    )
                }
            }
        }

        item {
            if (state.answerState is TaskAnswerState.Checked) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = viewModel::retryTask,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Повторить попытку")
                    }
                    Button(
                        onClick = viewModel::nextTask,
                        enabled = state.currentTaskIndex < state.tasks.lastIndex,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Следующее")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
private fun SingleOptionRow(text: String, selected: Boolean, onClick: () -> Unit) {
    Card(onClick = onClick, shape = RoundedCornerShape(12.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = selected, onClick = onClick)
            Text(text = text)
        }
    }
}

@Composable
private fun MultipleOptionRow(text: String, selected: Boolean, onClick: () -> Unit) {
    Card(onClick = onClick, shape = RoundedCornerShape(12.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = selected, onCheckedChange = { onClick() })
            Text(text = text)
        }
    }
}

@Composable
private fun StepOrderRow(
    index: Int,
    text: String,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    Card(shape = RoundedCornerShape(12.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${index + 1}. $text",
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(onClick = onMoveUp) { Text("↑") }
            OutlinedButton(onClick = onMoveDown, modifier = Modifier.padding(start = 6.dp)) { Text("↓") }
        }
    }
}

@Composable
private fun ResultCard(isCorrect: Boolean, explanation: String) {
    val title = if (isCorrect) "Верно" else "Неверно"
    val color = if (isCorrect) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.errorContainer

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = color),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(text = explanation, style = MaterialTheme.typography.bodyMedium)
        }
    }
}


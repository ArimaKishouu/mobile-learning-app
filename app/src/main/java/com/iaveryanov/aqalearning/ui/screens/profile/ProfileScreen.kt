package com.iaveryanov.aqalearning.ui.screens.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.iaveryanov.aqalearning.ui.components.AppInfoCard
import com.iaveryanov.aqalearning.ui.components.AppSectionTitle
import com.iaveryanov.aqalearning.ui.components.KeyValueRow
import com.iaveryanov.aqalearning.ui.components.ScreenBottomSpacer

@Composable
fun ProfileScreen(
    onOpenAnalytics: () -> Unit = {},
    viewModel: ProfileViewModel = viewModel(factory = ProfileViewModelFactory()),
) {
    val state by viewModel.uiState.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Профиль",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        item {
            AppInfoCard(
                title = state.userName,
                subtitle = "Уровень: ${state.level}",
            ) {
                KeyValueRow(label = "Активный трек", value = state.activeTrack)
                KeyValueRow(label = "Общий прогресс", value = "${state.overallProgressPercent}%")
                LinearProgressIndicator(
                    progress = { state.overallProgressPercent / 100f },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        item {
            AppSectionTitle("Достижения")
        }
        items(state.achievements) { achievement ->
            AppInfoCard(title = achievement)
        }

        item {
            AppSectionTitle("Настройки")
        }
        items(state.settings) { setting ->
            AppInfoCard(title = setting)
        }

        item {
            OutlinedButton(
                onClick = onOpenAnalytics,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Открыть экран аналитики")
            }
        }

        item {
            ScreenBottomSpacer()
        }
    }
}


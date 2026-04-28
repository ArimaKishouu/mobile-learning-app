package com.iaveryanov.aqalearning.ui.screens.courses

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.iaveryanov.aqalearning.data.model.ModuleStatus
import com.iaveryanov.aqalearning.ui.components.AppInfoCard
import com.iaveryanov.aqalearning.ui.components.AppSectionTitle
import com.iaveryanov.aqalearning.ui.components.ScreenBottomSpacer

@Composable
fun CoursesScreen(
    onOpenModuleDetails: (courseId: String, moduleId: String) -> Unit = { _, _ -> },
    viewModel: CoursesViewModel = viewModel(factory = CoursesViewModelFactory()),
) {
    val state by viewModel.uiState.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            AppSectionTitle(title = "Курсы")
        }

        items(state.courses) { course ->
            CourseCard(
                course = course,
                onOpenModuleDetails = onOpenModuleDetails,
            )
        }

        item { ScreenBottomSpacer() }
    }
}

@Composable
private fun CourseCard(
    course: CourseItemUi,
    onOpenModuleDetails: (courseId: String, moduleId: String) -> Unit,
) {
    AppInfoCard(
        title = course.title,
        subtitle = course.description,
        modifier = Modifier.padding(horizontal = 16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LinearProgressIndicator(
                progress = { course.progressPercent / 100f },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = "Прогресс по курсу: ${course.progressPercent}%",
                style = MaterialTheme.typography.labelLarge,
            )

            Text(
                text = "Модули",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
            )

            course.modules.forEach { module ->
                ModuleRow(
                    module = module,
                    onClick = {
                        onOpenModuleDetails(module.courseId, module.moduleId)
                    },
                )
            }
        }
    }
}

@Composable
private fun ModuleRow(
    module: CourseModuleUi,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = module.title,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            StatusChip(
                label = module.statusLabel,
                status = module.status,
            )
        }
    }
}

@Composable
private fun StatusChip(
    label: String,
    status: ModuleStatus,
) {
    val (bg, fg) = when (status) {
        ModuleStatus.AVAILABLE -> Color(0xFFE7F3FF) to Color(0xFF0D47A1)
        ModuleStatus.IN_PROGRESS -> Color(0xFFFFF4E5) to Color(0xFFE65100)
        ModuleStatus.COMPLETED -> Color(0xFFE8F5E9) to Color(0xFF1B5E20)
        ModuleStatus.LOCKED -> Color(0xFFF1F3F4) to Color(0xFF5F6368)
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp),
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}


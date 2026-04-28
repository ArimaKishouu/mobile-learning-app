package com.iaveryanov.aqalearning.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.ui.graphics.vector.ImageVector

sealed class AppDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    data object Dashboard : AppDestination(
        route = "dashboard",
        label = "Главная",
        icon = Icons.Filled.Dashboard,
    )

    data object Courses : AppDestination(
        route = "courses",
        label = "Курсы",
        icon = Icons.Filled.School,
    )

    data object Profile : AppDestination(
        route = "profile",
        label = "Профиль",
        icon = Icons.Filled.AccountCircle,
    )

    data object Sandbox : AppDestination(
        route = "sandbox",
        label = "Sandbox",
        icon = Icons.Filled.Science,
    )

    data object ModuleDetails : AppDestination(
        route = "module-details/{courseId}/{moduleId}",
        label = "Module",
        icon = Icons.Filled.School,
    ) {
        fun route(courseId: String, moduleId: String): String = "module-details/$courseId/$moduleId"
    }

    data object Theory : AppDestination(
        route = "theory/{moduleId}",
        label = "Theory",
        icon = Icons.Filled.School,
    ) {
        fun route(moduleId: String): String = "theory/$moduleId"
    }

    data object Tasks : AppDestination(
        route = "tasks/{moduleId}",
        label = "Tasks",
        icon = Icons.Filled.School,
    ) {
        fun route(moduleId: String): String = "tasks/$moduleId"
    }

    data object Analytics : AppDestination(
        route = "analytics",
        label = "Analytics",
        icon = Icons.Filled.AccountCircle,
    )
}

val bottomBarDestinations: List<AppDestination> = listOf(
    AppDestination.Dashboard,
    AppDestination.Courses,
    AppDestination.Profile,
)


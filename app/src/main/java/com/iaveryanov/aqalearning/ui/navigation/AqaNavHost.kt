package com.iaveryanov.aqalearning.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.iaveryanov.aqalearning.data.analytics.AnalyticsRepositoryProvider
import com.iaveryanov.aqalearning.data.model.AnalyticsEventType
import com.iaveryanov.aqalearning.ui.screens.analytics.AnalyticsScreen
import com.iaveryanov.aqalearning.ui.screens.courses.CoursesScreen
import com.iaveryanov.aqalearning.ui.screens.dashboard.DashboardScreen
import com.iaveryanov.aqalearning.ui.screens.module.ModuleDetailsScreen
import com.iaveryanov.aqalearning.ui.screens.profile.ProfileScreen
import com.iaveryanov.aqalearning.ui.screens.sandbox.SandboxScreen
import com.iaveryanov.aqalearning.ui.screens.tasks.TaskScreen
import com.iaveryanov.aqalearning.ui.screens.theory.TheoryScreen

@Composable
fun AqaNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    val analytics = AnalyticsRepositoryProvider.provide()
    NavHost(
        navController = navController,
        startDestination = AppDestination.Dashboard.route,
        modifier = modifier,
    ) {
        composable(AppDestination.Dashboard.route) {
            DashboardScreen(
                onOpenSandbox = {
                    navController.navigate(AppDestination.Sandbox.route)
                },
            )
        }
        composable(AppDestination.Courses.route) {
            CoursesScreen(
                onOpenModuleDetails = { courseId, moduleId ->
                    analytics.trackEvent(
                        type = AnalyticsEventType.COURSE_OPENED,
                        courseId = courseId,
                    )
                    analytics.trackEvent(
                        type = AnalyticsEventType.MODULE_OPENED,
                        courseId = courseId,
                        moduleId = moduleId,
                    )
                    navController.navigate(AppDestination.ModuleDetails.route(courseId, moduleId))
                },
            )
        }
        composable(AppDestination.Profile.route) {
            ProfileScreen(
                onOpenAnalytics = {
                    navController.navigate(AppDestination.Analytics.route)
                },
            )
        }
        composable(AppDestination.Sandbox.route) {
            SandboxScreen()
        }
        composable(
            route = AppDestination.ModuleDetails.route,
            arguments = listOf(
                navArgument("courseId") { type = NavType.StringType },
                navArgument("moduleId") { type = NavType.StringType },
            ),
        ) { backStackEntry ->
            val courseId = backStackEntry.arguments?.getString("courseId").orEmpty()
            val moduleId = backStackEntry.arguments?.getString("moduleId").orEmpty()
            ModuleDetailsScreen(
                courseId = courseId,
                moduleId = moduleId,
                onOpenTheory = {
                    analytics.trackEvent(
                        type = AnalyticsEventType.TOPIC_RETURNED,
                        moduleId = it,
                        topic = it,
                    )
                    navController.navigate(AppDestination.Theory.route(it))
                },
                onOpenTasks = {
                    analytics.trackEvent(
                        type = AnalyticsEventType.TASK_STARTED,
                        moduleId = it,
                        topic = it,
                    )
                    navController.navigate(AppDestination.Tasks.route(it))
                },
            )
        }
        composable(
            route = AppDestination.Theory.route,
            arguments = listOf(navArgument("moduleId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val moduleId = backStackEntry.arguments?.getString("moduleId").orEmpty()
            TheoryScreen(moduleId = moduleId)
        }
        composable(
            route = AppDestination.Tasks.route,
            arguments = listOf(navArgument("moduleId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val moduleId = backStackEntry.arguments?.getString("moduleId").orEmpty()
            TaskScreen(moduleId = moduleId)
        }
        composable(AppDestination.Analytics.route) {
            AnalyticsScreen()
        }
    }
}


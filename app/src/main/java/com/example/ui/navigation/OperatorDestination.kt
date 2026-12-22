package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.ScreenshotMonitor
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ListAlt
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.ScreenshotMonitor
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class OperatorDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val showInCompactBar: Boolean
) {
    HOME("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home, true),
    OPERATOR("operator", "Operator", Icons.Rounded.Psychology, Icons.Outlined.Psychology, true),
    LIVE("live", "Live", Icons.Rounded.ScreenshotMonitor, Icons.Outlined.ScreenshotMonitor, true),
    TASKS("tasks", "Tasks", Icons.Rounded.ListAlt, Icons.Outlined.ListAlt, true),
    FILES("files", "Files", Icons.Rounded.FolderOpen, Icons.Outlined.FolderOpen, true),
    AUTOMATION("automation", "Automation", Icons.Rounded.AccountTree, Icons.Outlined.AccountTree, false),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, false);

    companion object {
        val compactBarItems: List<OperatorDestination> = entries.filter { it.showInCompactBar }
        fun fromRoute(route: String?): OperatorDestination =
            entries.firstOrNull { it.route.equals(route, ignoreCase = true) } ?: HOME
    }
}

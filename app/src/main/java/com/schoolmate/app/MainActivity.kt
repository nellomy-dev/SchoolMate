package com.schoolmate.app

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.schoolmate.app.ui.AppViewModelProvider
import com.schoolmate.app.ui.HomeViewModel
import com.schoolmate.app.ui.HomeworkViewModel
import com.schoolmate.app.ui.ScheduleViewModel
import com.schoolmate.app.ui.SettingsViewModel
import com.schoolmate.app.ui.home.HomeScreen
import com.schoolmate.app.ui.homework.HomeworkScreen
import com.schoolmate.app.ui.quarter.QuarterScreen
import com.schoolmate.app.ui.schedule.ScheduleScreen
import com.schoolmate.app.ui.settings.SettingsScreen
import com.schoolmate.app.ui.theme.SchoolMateTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            SchoolMateTheme { SchoolMateRoot() }
        }
    }
}

private enum class Destination(val route: String, val label: String, val icon: ImageVector) {
    Home("home", "Главная", Icons.Rounded.Home),
    Schedule("schedule", "Расписание", Icons.Rounded.CalendarMonth),
    Homework("homework", "Задания", Icons.Rounded.Checklist),
    Quarter("quarter", "Четвертная", Icons.Rounded.Calculate),
    Settings("settings", "Настройки", Icons.Rounded.Settings)
}

@Composable
private fun SchoolMateRoot() {
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    // Разрешение на уведомления (Android 13+): запрашиваем при запуске, пока оно не выдано.
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                Destination.entries.forEach { d ->
                    NavigationBarItem(
                        selected = currentRoute == d.route,
                        onClick = {
                            nav.navigate(d.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(d.icon, contentDescription = d.label) },
                        label = { Text(d.label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Destination.Home.route,
            modifier = Modifier.padding(padding).statusBarsPadding(),
            enterTransition = { fadeIn(tween(250)) },
            exitTransition = { fadeOut(tween(150)) },
            popEnterTransition = { fadeIn(tween(250)) },
            popExitTransition = { fadeOut(tween(150)) }
        ) {
            composable(Destination.Home.route) {
                HomeScreen(viewModel<HomeViewModel>(factory = AppViewModelProvider.Factory), snackbar)
            }
            composable(Destination.Schedule.route) {
                ScheduleScreen(viewModel<ScheduleViewModel>(factory = AppViewModelProvider.Factory), snackbar)
            }
            composable(Destination.Homework.route) {
                HomeworkScreen(viewModel<HomeworkViewModel>(factory = AppViewModelProvider.Factory), snackbar)
            }
            composable(Destination.Quarter.route) {
                QuarterScreen()
            }
            composable(Destination.Settings.route) {
                SettingsScreen(viewModel<SettingsViewModel>(factory = AppViewModelProvider.Factory), snackbar)
            }
        }
    }
}

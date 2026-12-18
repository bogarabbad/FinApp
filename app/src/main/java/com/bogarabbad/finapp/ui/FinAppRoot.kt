package com.bogarabbad.finapp.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.bogarabbad.finapp.R
import com.bogarabbad.finapp.ui.components.OsnovaNavBar
import com.bogarabbad.finapp.ui.components.OsnovaNavItem
import com.bogarabbad.finapp.ui.components.osnovaPress
import com.bogarabbad.finapp.ui.configuracion.ConfiguracionScreen
import com.bogarabbad.finapp.ui.configuracion.ConfiguracionViewModel
import com.bogarabbad.finapp.ui.cuentas.CuentasModuleScreen
import com.bogarabbad.finapp.ui.diario.DiarioQuickActivity
import com.bogarabbad.finapp.ui.diario.DiarioScreen
import com.bogarabbad.finapp.ui.diario.DiarioViewModel
import com.bogarabbad.finapp.ui.home.HomeScreen
import com.bogarabbad.finapp.ui.home.HomeViewModel
import com.bogarabbad.finapp.ui.movimientos.MovimientosModuleScreen
import com.bogarabbad.finapp.ui.navigation.AppDestination
import com.bogarabbad.finapp.ui.presupuestos.PresupuestosModuleScreen

private data class RootDestination(
    val destination: AppDestination,
    val icon: ImageVector,
    val barLabel: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinAppRoot(
    viewModelFactory: AppViewModelFactory,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppDestination.Home.route
    val destinations = listOf(
        RootDestination(AppDestination.Home, Icons.Outlined.Home, "Inicio"),
        RootDestination(AppDestination.Cuentas, Icons.Outlined.AccountBalanceWallet, "Cuentas"),
        RootDestination(AppDestination.Movimientos, Icons.Outlined.ReceiptLong, "Movimientos"),
        RootDestination(AppDestination.Presupuestos, Icons.Outlined.Savings, "Presupuestos"),
        RootDestination(AppDestination.Configuracion, Icons.Outlined.Settings, "Ajustes"),
    )
    val primaryRoutes = destinations.map { it.destination.route }.toSet()
    val showBottomBar = currentRoute in primaryRoutes
    val isNotas = currentRoute == AppDestination.Notas.route
    val title = when (currentRoute) {
        AppDestination.Notas.route -> AppDestination.Notas.title
        else -> destinations
            .firstOrNull { it.destination.route == currentRoute }
            ?.destination
            ?.title
            ?: stringResource(R.string.app_name)
    }

    fun open(route: String) {
        if (currentRoute == route) return
        navController.navigate(route) {
            popUpTo(AppDestination.Home.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openNotas() {
        if (isNotas) return
        navController.navigate(AppDestination.Notas.route) {
            launchSingleTop = true
        }
    }

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    AnimatedContent(
                        targetState = title,
                        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(140)) },
                        label = "rootTitle",
                    ) { value ->
                        Text(text = value, style = MaterialTheme.typography.headlineSmall)
                    }
                },
                navigationIcon = {
                    if (isNotas) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Regresar",
                            )
                        }
                    }
                },
                actions = {
                    if (showBottomBar || isNotas) {
                        if (!isNotas) {
                            IconButton(
                                onClick = {
                                    haptic.osnovaPress()
                                    openNotas()
                                },
                            ) {
                                Icon(
                                    Icons.Outlined.StickyNote2,
                                    contentDescription = "Ver notas",
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                haptic.osnovaPress()
                                context.startActivity(DiarioQuickActivity.intent(context))
                            },
                        ) {
                            Icon(
                                Icons.Outlined.NoteAdd,
                                contentDescription = "Nueva nota",
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
            )
        },
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(120)),
            ) {
                OsnovaNavBar(
                    items = destinations.map {
                        OsnovaNavItem(
                            route = it.destination.route,
                            label = it.barLabel,
                            icon = it.icon,
                        )
                    },
                    selectedRoute = if (isNotas) {
                        AppDestination.Configuracion.route
                    } else {
                        currentRoute
                    },
                    onSelect = { open(it.route) },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppDestination.Home.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            appScreen(AppDestination.Home.route) {
                val viewModel: HomeViewModel = viewModel(factory = viewModelFactory)
                HomeScreen(
                    viewModel = viewModel,
                    onOpenCuentas = { open(AppDestination.Cuentas.route) },
                )
            }
            appScreen(AppDestination.Cuentas.route) {
                CuentasModuleScreen(viewModelFactory = viewModelFactory)
            }
            appScreen(AppDestination.Movimientos.route) {
                MovimientosModuleScreen(viewModelFactory = viewModelFactory)
            }
            appScreen(AppDestination.Presupuestos.route) {
                PresupuestosModuleScreen(viewModelFactory = viewModelFactory)
            }
            appScreen(AppDestination.Configuracion.route) {
                val viewModel: ConfiguracionViewModel = viewModel(factory = viewModelFactory)
                ConfiguracionScreen(
                    viewModel = viewModel,
                    onOpenNotas = { openNotas() },
                )
            }
            appScreen(AppDestination.Notas.route) {
                val viewModel: DiarioViewModel = viewModel(factory = viewModelFactory)
                DiarioScreen(viewModel = viewModel)
            }
        }
    }
}

private fun NavGraphBuilder.appScreen(
    route: String,
    content: @Composable () -> Unit,
) {
    composable(
        route = route,
        enterTransition = {
            fadeIn(tween(280)) + slideInHorizontally { it / 10 }
        },
        exitTransition = { fadeOut(tween(160)) },
        popEnterTransition = { fadeIn(tween(280)) },
        popExitTransition = {
            fadeOut(tween(160)) + slideOutHorizontally { it / 10 }
        },
    ) {
        content()
    }
}

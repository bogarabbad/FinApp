package com.bogarabbad.finapp.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.bogarabbad.finapp.R
import com.bogarabbad.finapp.ui.configuracion.ConfiguracionScreen
import com.bogarabbad.finapp.ui.configuracion.ConfiguracionViewModel
import com.bogarabbad.finapp.ui.cuentas.CuentasModuleScreen
import com.bogarabbad.finapp.ui.home.HomeScreen
import com.bogarabbad.finapp.ui.home.HomeViewModel
import com.bogarabbad.finapp.ui.movimientos.MovimientosModuleScreen
import com.bogarabbad.finapp.ui.navigation.AppDestination
import kotlinx.coroutines.launch

private data class DrawerItem(
    val destination: AppDestination,
    val icon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinAppRoot(
    viewModelFactory: AppViewModelFactory,
) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppDestination.Home.route

    val drawerItems = listOf(
        DrawerItem(AppDestination.Home, Icons.Default.Home),
        DrawerItem(AppDestination.Cuentas, Icons.Default.AccountBalanceWallet),
        DrawerItem(AppDestination.Movimientos, Icons.AutoMirrored.Filled.ListAlt),
        DrawerItem(AppDestination.Configuracion, Icons.Default.Settings),
    )

    val title = drawerItems
        .firstOrNull { it.destination.route == currentRoute }
        ?.destination
        ?.title
        ?: stringResource(R.string.app_name)

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                )
                Text(
                    text = stringResource(R.string.drawer_modules),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 28.dp),
                )
                Spacer(Modifier.height(8.dp))
                drawerItems.forEach { item ->
                    NavigationDrawerItem(
                        label = { Text(item.destination.title) },
                        selected = currentRoute == item.destination.route,
                        icon = { Icon(item.icon, contentDescription = null) },
                        onClick = {
                            scope.launch { drawerState.close() }
                            if (currentRoute != item.destination.route) {
                                navController.navigate(item.destination.route) {
                                    popUpTo(AppDestination.Home.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
            }
        },
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = { Text(title) },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menú")
                        }
                    },
                )
            },
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = AppDestination.Home.route,
                modifier = Modifier.padding(innerPadding),
            ) {
                composable(AppDestination.Home.route) {
                    val viewModel: HomeViewModel = viewModel(factory = viewModelFactory)
                    HomeScreen(viewModel = viewModel)
                }
                composable(AppDestination.Cuentas.route) {
                    CuentasModuleScreen(viewModelFactory = viewModelFactory)
                }
                composable(AppDestination.Movimientos.route) {
                    MovimientosModuleScreen(viewModelFactory = viewModelFactory)
                }
                composable(AppDestination.Configuracion.route) {
                    val viewModel: ConfiguracionViewModel = viewModel(factory = viewModelFactory)
                    ConfiguracionScreen(viewModel = viewModel)
                }
            }
        }
    }
}

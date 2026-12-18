package com.bogarabbad.finapp.ui.navigation

sealed class AppDestination(
    val route: String,
    val title: String,
) {
    data object Home : AppDestination("home", "Inicio")
    data object Cuentas : AppDestination("cuentas", "Cuentas")
    data object Movimientos : AppDestination("movimientos", "Movimientos")
    data object Presupuestos : AppDestination("presupuestos", "Presupuestos")
    data object Configuracion : AppDestination("configuracion", "Configuración")
    data object Notas : AppDestination("notas", "Notas")
}

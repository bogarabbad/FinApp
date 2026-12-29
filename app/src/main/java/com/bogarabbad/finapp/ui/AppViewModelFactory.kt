package com.bogarabbad.finapp.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.bogarabbad.finapp.data.backup.BackupRepository
import com.bogarabbad.finapp.data.local.repository.CuentasRepository
import com.bogarabbad.finapp.data.local.repository.DiarioRepository
import com.bogarabbad.finapp.data.local.repository.MovimientosRepository
import com.bogarabbad.finapp.data.local.repository.PlaneadosRepository
import com.bogarabbad.finapp.data.local.repository.PresupuestosRepository
import com.bogarabbad.finapp.data.settings.AppSettings
import com.bogarabbad.finapp.ui.configuracion.ConfiguracionViewModel
import com.bogarabbad.finapp.ui.cuentas.AgrupacionesCuentasViewModel
import com.bogarabbad.finapp.ui.cuentas.ApartadosViewModel
import com.bogarabbad.finapp.ui.cuentas.CategoriasCuentasViewModel
import com.bogarabbad.finapp.ui.cuentas.CuentasViewModel
import com.bogarabbad.finapp.ui.diario.DiarioViewModel
import com.bogarabbad.finapp.ui.home.HomeViewModel
import com.bogarabbad.finapp.ui.movimientos.CategoriasMovimientosViewModel
import com.bogarabbad.finapp.ui.movimientos.MovimientosDashboardViewModel
import com.bogarabbad.finapp.ui.movimientos.MovimientosViewModel
import com.bogarabbad.finapp.ui.movimientos.PlaneadosViewModel
import com.bogarabbad.finapp.ui.movimientos.TransferenciasViewModel
import com.bogarabbad.finapp.ui.presupuestos.PresupuestosViewModel

class AppViewModelFactory(
    private val cuentasRepository: CuentasRepository,
    private val movimientosRepository: MovimientosRepository,
    private val diarioRepository: DiarioRepository,
    private val planeadosRepository: PlaneadosRepository,
    private val presupuestosRepository: PresupuestosRepository,
    private val appSettings: AppSettings,
    private val backupRepository: BackupRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(HomeViewModel::class.java) -> {
                HomeViewModel(cuentasRepository, movimientosRepository) as T
            }
            modelClass.isAssignableFrom(CuentasViewModel::class.java) -> {
                CuentasViewModel(cuentasRepository) as T
            }
            modelClass.isAssignableFrom(CategoriasCuentasViewModel::class.java) -> {
                CategoriasCuentasViewModel(cuentasRepository) as T
            }
            modelClass.isAssignableFrom(AgrupacionesCuentasViewModel::class.java) -> {
                AgrupacionesCuentasViewModel(cuentasRepository) as T
            }
            modelClass.isAssignableFrom(ApartadosViewModel::class.java) -> {
                ApartadosViewModel(cuentasRepository) as T
            }
            modelClass.isAssignableFrom(MovimientosViewModel::class.java) -> {
                MovimientosViewModel(movimientosRepository, cuentasRepository) as T
            }
            modelClass.isAssignableFrom(MovimientosDashboardViewModel::class.java) -> {
                MovimientosDashboardViewModel(
                    cuentasRepository = cuentasRepository,
                    movimientosRepository = movimientosRepository,
                    appSettings = appSettings,
                ) as T
            }
            modelClass.isAssignableFrom(TransferenciasViewModel::class.java) -> {
                TransferenciasViewModel(movimientosRepository, cuentasRepository) as T
            }
            modelClass.isAssignableFrom(CategoriasMovimientosViewModel::class.java) -> {
                CategoriasMovimientosViewModel(movimientosRepository) as T
            }
            modelClass.isAssignableFrom(PlaneadosViewModel::class.java) -> {
                PlaneadosViewModel(planeadosRepository) as T
            }
            modelClass.isAssignableFrom(PresupuestosViewModel::class.java) -> {
                PresupuestosViewModel(presupuestosRepository, planeadosRepository) as T
            }
            modelClass.isAssignableFrom(ConfiguracionViewModel::class.java) -> {
                ConfiguracionViewModel(appSettings, backupRepository) as T
            }
            modelClass.isAssignableFrom(DiarioViewModel::class.java) -> {
                DiarioViewModel(diarioRepository) as T
            }
            else -> error("ViewModel desconocido: ${modelClass.name}")
        }
    }
}

package com.bogarabbad.finapp.ui.presupuestos

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bogarabbad.finapp.FinApp
import com.bogarabbad.finapp.data.local.repository.CuentasRepository
import com.bogarabbad.finapp.data.local.repository.PlaneadosRepository
import com.bogarabbad.finapp.data.local.repository.PresupuestosRepository
import com.bogarabbad.finapp.data.settings.UiMode
import com.bogarabbad.finapp.ui.movimientos.PlaneadosViewModel
import com.bogarabbad.finapp.ui.theme.FinAppTheme

class PresupuestoDetalleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as FinApp
        val presupuestoId = intent.getLongExtra(EXTRA_PRESUPUESTO_ID, 0L)
        if (presupuestoId <= 0L) {
            finish()
            return
        }
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
                modelClass.isAssignableFrom(PresupuestoDetalleViewModel::class.java) ->
                    PresupuestoDetalleViewModel(
                        presupuestoId = presupuestoId,
                        presupuestosRepository = PresupuestosRepository(app.database),
                        cuentasRepository = CuentasRepository(app.database),
                    ) as T
                modelClass.isAssignableFrom(PlaneadosViewModel::class.java) ->
                    PlaneadosViewModel(
                        repository = PlaneadosRepository(app.database),
                        presupuestoId = presupuestoId,
                    ) as T
                else -> error("ViewModel desconocido: ${modelClass.name}")
            }
        }

        setContent {
            val uiMode by app.appSettings.uiMode.collectAsStateWithLifecycle()
            FinAppTheme(darkTheme = uiMode == UiMode.DARK) {
                val detalleViewModel: PresupuestoDetalleViewModel = viewModel(factory = factory)
                val planeadosViewModel: PlaneadosViewModel = viewModel(factory = factory)
                PresupuestoDetalleScreen(
                    detalleViewModel = detalleViewModel,
                    planeadosViewModel = planeadosViewModel,
                    onBack = { finish() },
                    onDataChanged = { setResult(Activity.RESULT_OK) },
                )
            }
        }
    }

    companion object {
        private const val EXTRA_PRESUPUESTO_ID = "presupuesto_id"

        fun intent(context: Context, presupuestoId: Long): Intent {
            return Intent(context, PresupuestoDetalleActivity::class.java).apply {
                putExtra(EXTRA_PRESUPUESTO_ID, presupuestoId)
            }
        }
    }
}

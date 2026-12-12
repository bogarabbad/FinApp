package com.bogarabbad.finapp.ui.cuentas

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bogarabbad.finapp.FinApp
import com.bogarabbad.finapp.data.local.repository.CuentasRepository
import com.bogarabbad.finapp.data.local.repository.MovimientosRepository
import com.bogarabbad.finapp.data.settings.UiMode
import com.bogarabbad.finapp.ui.movimientos.MovimientosDashboardActivity
import com.bogarabbad.finapp.ui.theme.FinAppTheme

class CuentaDetalleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as FinApp
        val cuentaId = intent.getLongExtra(EXTRA_CUENTA_ID, 0L)
        val viewModelFactory = CuentaDetalleViewModel.factory(
            cuentasRepository = CuentasRepository(app.database),
            movimientosRepository = MovimientosRepository(app.database),
            cuentaId = cuentaId,
        )

        setContent {
            val uiMode by app.appSettings.uiMode.collectAsStateWithLifecycle()
            FinAppTheme(darkTheme = uiMode == UiMode.DARK) {
                val viewModel: CuentaDetalleViewModel = viewModel(factory = viewModelFactory)
                CuentaDetalleScreen(
                    viewModel = viewModel,
                    onBack = { finish() },
                    onSaved = {
                        setResult(Activity.RESULT_OK)
                        finish()
                    },
                    onDataChanged = {
                        setResult(Activity.RESULT_OK)
                    },
                    onOpenDashboard = { id, desde, hasta ->
                        startActivity(
                            MovimientosDashboardActivity.intent(
                                context = this,
                                cuentaId = id,
                                fechaDesde = desde,
                                fechaHasta = hasta,
                            ),
                        )
                    },
                )
            }
        }
    }

    companion object {
        const val EXTRA_CUENTA_ID = "cuenta_id"

        fun intent(context: Context, cuentaId: Long = 0L): Intent {
            return Intent(context, CuentaDetalleActivity::class.java).apply {
                putExtra(EXTRA_CUENTA_ID, cuentaId)
            }
        }
    }
}

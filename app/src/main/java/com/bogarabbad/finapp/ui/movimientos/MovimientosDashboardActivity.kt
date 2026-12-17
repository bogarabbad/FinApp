package com.bogarabbad.finapp.ui.movimientos

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bogarabbad.finapp.FinApp
import com.bogarabbad.finapp.data.local.repository.CuentasRepository
import com.bogarabbad.finapp.data.local.repository.MovimientosRepository
import com.bogarabbad.finapp.data.settings.UiMode
import com.bogarabbad.finapp.ui.theme.FinAppTheme

class MovimientosDashboardActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as FinApp
        val cuentaId = intent.getLongExtra(EXTRA_CUENTA_ID, 0L).takeIf { it > 0L }
        val fechaDesde = intent.getStringExtra(EXTRA_FECHA_DESDE)
        val fechaHasta = intent.getStringExtra(EXTRA_FECHA_HASTA)
        val viewModelFactory = MovimientosDashboardViewModel.factory(
            cuentasRepository = CuentasRepository(app.database),
            movimientosRepository = MovimientosRepository(app.database),
            appSettings = app.appSettings,
            cuentaId = cuentaId,
            fechaDesde = fechaDesde,
            fechaHasta = fechaHasta,
        )

        setContent {
            val uiMode by app.appSettings.uiMode.collectAsStateWithLifecycle()
            FinAppTheme(darkTheme = uiMode == UiMode.DARK) {
                val viewModel: MovimientosDashboardViewModel = viewModel(factory = viewModelFactory)
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text("Dashboard") },
                            navigationIcon = {
                                IconButton(onClick = { finish() }) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Regresar",
                                    )
                                }
                            },
                        )
                    },
                ) { innerPadding ->
                    MovimientosDashboardScreen(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }
        }
    }

    companion object {
        private const val EXTRA_CUENTA_ID = "cuenta_id"
        private const val EXTRA_FECHA_DESDE = "fecha_desde"
        private const val EXTRA_FECHA_HASTA = "fecha_hasta"

        fun intent(
            context: Context,
            cuentaId: Long,
            fechaDesde: String,
            fechaHasta: String,
        ): Intent {
            return Intent(context, MovimientosDashboardActivity::class.java).apply {
                putExtra(EXTRA_CUENTA_ID, cuentaId)
                putExtra(EXTRA_FECHA_DESDE, fechaDesde)
                putExtra(EXTRA_FECHA_HASTA, fechaHasta)
            }
        }
    }
}

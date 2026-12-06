package com.bogarabbad.finapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bogarabbad.finapp.data.local.repository.CuentasRepository
import com.bogarabbad.finapp.data.local.repository.MovimientosRepository
import com.bogarabbad.finapp.data.settings.UiMode
import com.bogarabbad.finapp.ui.AppViewModelFactory
import com.bogarabbad.finapp.ui.FinAppRoot
import com.bogarabbad.finapp.ui.theme.FinAppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as FinApp
        val viewModelFactory = AppViewModelFactory(
            cuentasRepository = CuentasRepository(app.database),
            movimientosRepository = MovimientosRepository(app.database),
            appSettings = app.appSettings,
        )

        setContent {
            val uiMode by app.appSettings.uiMode.collectAsStateWithLifecycle()
            FinAppTheme(darkTheme = uiMode == UiMode.DARK) {
                FinAppRoot(viewModelFactory = viewModelFactory)
            }
        }
    }
}

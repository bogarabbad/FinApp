package com.bogarabbad.finapp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bogarabbad.finapp.data.backup.BackupRepository
import com.bogarabbad.finapp.data.local.repository.CuentasRepository
import com.bogarabbad.finapp.data.local.repository.DiarioRepository
import com.bogarabbad.finapp.data.local.repository.MovimientosRepository
import com.bogarabbad.finapp.data.local.repository.PlaneadosRepository
import com.bogarabbad.finapp.data.local.repository.PresupuestosRepository
import com.bogarabbad.finapp.data.settings.UiMode
import com.bogarabbad.finapp.notifications.BitacoraNotificationHelper
import com.bogarabbad.finapp.ui.AppViewModelFactory
import com.bogarabbad.finapp.ui.FinAppRoot
import com.bogarabbad.finapp.ui.theme.FinAppTheme

class MainActivity : ComponentActivity() {
    private val requestNotificationsPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        BitacoraNotificationHelper.showPersistent(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ensureBitacoraNotification()

        val app = application as FinApp
        val viewModelFactory = AppViewModelFactory(
            cuentasRepository = CuentasRepository(app.database),
            movimientosRepository = MovimientosRepository(app.database),
            diarioRepository = DiarioRepository(app.database),
            planeadosRepository = PlaneadosRepository(app.database),
            presupuestosRepository = PresupuestosRepository(app.database),
            appSettings = app.appSettings,
            backupRepository = BackupRepository(app, app.database, app.appSettings),
        )

        setContent {
            val uiMode by app.appSettings.uiMode.collectAsStateWithLifecycle()
            FinAppTheme(darkTheme = uiMode == UiMode.DARK) {
                FinAppRoot(viewModelFactory = viewModelFactory)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        BitacoraNotificationHelper.showPersistent(this)
    }

    private fun ensureBitacoraNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestNotificationsPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        BitacoraNotificationHelper.showPersistent(this)
    }
}

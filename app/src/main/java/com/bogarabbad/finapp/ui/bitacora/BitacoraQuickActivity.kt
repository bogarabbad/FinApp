package com.bogarabbad.finapp.ui.bitacora

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import com.bogarabbad.finapp.ui.components.OsnovaButton
import com.bogarabbad.finapp.ui.components.OsnovaButtonStyle
import com.bogarabbad.finapp.ui.components.osnovaConfirm
import com.bogarabbad.finapp.ui.components.osnovaReject
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bogarabbad.finapp.FinApp
import com.bogarabbad.finapp.R
import com.bogarabbad.finapp.data.local.model.NuevaBitacoraEntrada
import com.bogarabbad.finapp.data.local.repository.MovimientosRepository
import com.bogarabbad.finapp.data.settings.UiMode
import com.bogarabbad.finapp.notifications.BitacoraNotificationHelper
import com.bogarabbad.finapp.ui.theme.FinAppTheme
import kotlinx.coroutines.launch

/**
 * Diálogo rápido desde la notificación: monto + descripción opcional → bitácora.
 */
class BitacoraQuickActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as FinApp
        val repository = MovimientosRepository(app.database)

        setContent {
            val uiMode by app.appSettings.uiMode.collectAsStateWithLifecycle()
            FinAppTheme(darkTheme = uiMode == UiMode.DARK) {
                BitacoraQuickScreen(
                    onRegister = { monto, descripcion ->
                        repository.registrarBitacora(
                            NuevaBitacoraEntrada(
                                monto = monto,
                                descripcion = descripcion,
                                direccion = -1,
                            ),
                        )
                    },
                    onRegistered = {
                        app.notifyBitacoraPendientesChanged()
                        BitacoraNotificationHelper.showPersistent(this@BitacoraQuickActivity)
                        Toast.makeText(
                            this@BitacoraQuickActivity,
                            getString(R.string.bitacora_quick_saved),
                            Toast.LENGTH_SHORT,
                        ).show()
                        finish()
                    },
                    onCancel = { finish() },
                    onError = { message ->
                        Toast.makeText(
                            this@BitacoraQuickActivity,
                            message,
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                )
            }
        }
    }

    companion object {
        fun intent(context: Context): Intent {
            return Intent(context, BitacoraQuickActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
        }
    }
}

@Composable
private fun BitacoraQuickScreen(
    onRegister: suspend (Double, String?) -> Unit,
    onRegistered: () -> Unit,
    onCancel: () -> Unit,
    onError: (String) -> Unit,
) {
    var monto by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    fun submit() {
        if (saving) return
        val value = monto.replace(',', '.').toDoubleOrNull()
        if (value == null || value <= 0.0) {
            haptic.osnovaReject()
            onError("Indica un monto mayor a cero")
            return
        }
        val nota = descripcion.trim().ifBlank { null }
        scope.launch {
            saving = true
            runCatching { onRegister(value, nota) }
                .onSuccess {
                    haptic.osnovaConfirm()
                    onRegistered()
                }
                .onFailure { error ->
                    saving = false
                    haptic.osnovaReject()
                    onError(error.message ?: "No se pudo registrar")
                }
        }
    }

    Surface(shape = MaterialTheme.shapes.large) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Registrar gasto",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = "Se guarda en bitácora. Clasifícalo después desde Inicio.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = monto,
                onValueChange = {
                    monto = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }
                },
                label = { Text("Monto") },
                singleLine = true,
                enabled = !saving,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
            )
            OutlinedTextField(
                value = descripcion,
                onValueChange = { descripcion = it },
                label = { Text("Descripción (opcional)") },
                placeholder = { Text("Para recordar al clasificar") },
                enabled = !saving,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.fillMaxWidth(),
            )
            OsnovaButton(
                text = "Registrar",
                onClick = { submit() },
                enabled = !saving &&
                    (monto.replace(',', '.').toDoubleOrNull() ?: 0.0) > 0.0,
                loading = saving,
                modifier = Modifier.fillMaxWidth(),
            )
            OsnovaButton(
                text = "Cancelar",
                onClick = onCancel,
                enabled = !saving,
                style = OsnovaButtonStyle.Text,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

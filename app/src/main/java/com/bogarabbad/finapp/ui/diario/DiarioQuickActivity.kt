package com.bogarabbad.finapp.ui.diario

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bogarabbad.finapp.FinApp
import com.bogarabbad.finapp.R
import com.bogarabbad.finapp.data.local.model.NuevaDiarioEntrada
import com.bogarabbad.finapp.data.local.repository.DiarioRepository
import com.bogarabbad.finapp.data.settings.UiMode
import com.bogarabbad.finapp.ui.components.OsnovaButton
import com.bogarabbad.finapp.ui.components.OsnovaButtonStyle
import com.bogarabbad.finapp.ui.components.osnovaConfirm
import com.bogarabbad.finapp.ui.components.osnovaReject
import com.bogarabbad.finapp.ui.theme.FinAppTheme
import kotlinx.coroutines.launch

/**
 * Diálogo rápido desde la notificación: texto libre → nota / recordatorio.
 */
class DiarioQuickActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as FinApp
        val repository = DiarioRepository(app.database)

        setContent {
            val uiMode by app.appSettings.uiMode.collectAsStateWithLifecycle()
            FinAppTheme(darkTheme = uiMode == UiMode.DARK) {
                DiarioQuickScreen(
                    onRegister = { texto ->
                        repository.registrar(NuevaDiarioEntrada(texto = texto))
                    },
                    onRegistered = {
                        Toast.makeText(
                            this@DiarioQuickActivity,
                            getString(R.string.diario_quick_saved),
                            Toast.LENGTH_SHORT,
                        ).show()
                        finish()
                    },
                    onCancel = { finish() },
                    onError = { message ->
                        Toast.makeText(
                            this@DiarioQuickActivity,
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
            return Intent(context, DiarioQuickActivity::class.java).apply {
                if (context !is android.app.Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                addFlags(
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP,
                )
            }
        }
    }
}

@Composable
private fun DiarioQuickScreen(
    onRegister: suspend (String) -> Unit,
    onRegistered: () -> Unit,
    onCancel: () -> Unit,
    onError: (String) -> Unit,
) {
    var texto by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    fun submit() {
        if (saving) return
        val nota = texto.trim()
        if (nota.isEmpty()) {
            haptic.osnovaReject()
            onError("Escribe una nota")
            return
        }
        scope.launch {
            saving = true
            runCatching { onRegister(nota) }
                .onSuccess {
                    haptic.osnovaConfirm()
                    onRegistered()
                }
                .onFailure { error ->
                    saving = false
                    haptic.osnovaReject()
                    onError(error.message ?: "No se pudo guardar")
                }
        }
    }

    Surface(shape = MaterialTheme.shapes.large) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Nueva nota",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = "Guarda un registro o recordatorio para más adelante.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = texto,
                onValueChange = { texto = it },
                label = { Text("Escribe tu nota…") },
                enabled = !saving,
                minLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
            )
            OsnovaButton(
                text = "Guardar",
                onClick = { submit() },
                enabled = !saving && texto.isNotBlank(),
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

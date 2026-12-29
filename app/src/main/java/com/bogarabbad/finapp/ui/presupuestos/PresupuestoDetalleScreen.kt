package com.bogarabbad.finapp.ui.presupuestos

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bogarabbad.finapp.data.local.model.MovimientoPlaneado
import com.bogarabbad.finapp.data.local.model.PlaneadoOcurrencia
import com.bogarabbad.finapp.data.local.model.calcularSaldoPresupuesto
import com.bogarabbad.finapp.data.local.model.ocurrencias
import com.bogarabbad.finapp.data.local.model.saldoProyectadoAl
import com.bogarabbad.finapp.ui.components.OsnovaAmount
import com.bogarabbad.finapp.ui.components.OsnovaButton
import com.bogarabbad.finapp.ui.components.OsnovaButtonStyle
import com.bogarabbad.finapp.ui.components.OsnovaCard
import com.bogarabbad.finapp.ui.components.OsnovaEmptyState
import com.bogarabbad.finapp.ui.components.OsnovaMessageEffect
import com.bogarabbad.finapp.ui.components.OsnovaPressableCard
import com.bogarabbad.finapp.ui.components.OsnovaShimmerList
import com.bogarabbad.finapp.ui.components.amountTone
import com.bogarabbad.finapp.ui.components.amountToneForSaldo
import com.bogarabbad.finapp.ui.components.osnovaPress
import com.bogarabbad.finapp.ui.movimientos.PlaneadoEditorSheet
import com.bogarabbad.finapp.ui.movimientos.PlaneadoRow
import com.bogarabbad.finapp.ui.movimientos.PlaneadosViewModel
import com.bogarabbad.finapp.ui.theme.AzulOsnova
import com.bogarabbad.finapp.ui.theme.Coral
import com.bogarabbad.finapp.ui.theme.LimaSenal
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PresupuestoDetalleScreen(
    detalleViewModel: PresupuestoDetalleViewModel,
    planeadosViewModel: PlaneadosViewModel,
    onBack: () -> Unit,
    onDataChanged: () -> Unit,
) {
    val detalle by detalleViewModel.uiState.collectAsStateWithLifecycle()
    val planeados by planeadosViewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val currency = remember {
        @Suppress("DEPRECATION")
        NumberFormat.getCurrencyInstance(Locale("es", "MX"))
    }
    val hoy = remember { fechaHoy() }
    var mesVisible by rememberSaveable { mutableStateOf(hoy.take(7)) }
    var diaSeleccionado by rememberSaveable { mutableStateOf<String?>(hoy) }
    var pendingDelete by remember { mutableStateOf<MovimientoPlaneado?>(null) }

    LaunchedEffect(detalle.mutationNonce, planeados.mutationNonce) {
        if (detalle.mutationNonce > 0 || planeados.mutationNonce > 0) onDataChanged()
    }
    OsnovaMessageEffect(errorMessage = detalle.errorMessage ?: planeados.errorMessage)

    val ocurrencias = remember(planeados.items) { planeados.items.ocurrencias() }
    val porDia = remember(ocurrencias) { ocurrencias.groupBy { it.fecha } }
    val saldo = remember(ocurrencias, detalle.disponibleHoy, hoy) {
        calcularSaldoPresupuesto(ocurrencias, detalle.disponibleHoy, hoy)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = detalle.presupuesto?.nombre ?: "Presupuesto",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                        )
                        detalle.presupuesto?.clave?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Regresar")
                    }
                },
                actions = {
                    if (detalle.presupuesto != null) {
                        IconButton(onClick = {
                            haptic.osnovaPress()
                            detalleViewModel.startEdit()
                        }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Editar presupuesto")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        floatingActionButton = {
            if (detalle.presupuesto != null) {
                FloatingActionButton(
                    onClick = {
                        haptic.osnovaPress()
                        planeadosViewModel.startCreate(diaSeleccionado?.takeIf { it >= hoy })
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Agregar planeado")
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        if (detalle.isLoading && detalle.presupuesto == null) {
            OsnovaShimmerList(modifier = Modifier.padding(innerPadding))
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            detalle.presupuesto?.descripcion?.takeIf { it.isNotBlank() }?.let { descripcion ->
                item(key = "descripcion") {
                    Text(
                        text = descripcion,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item(key = "saldo") {
                SaldoPresupuestoCard(
                    disponibleHoy = saldo.disponibleHoy,
                    cuentasDisponibles = detalle.cuentasDisponibles,
                    entradasPendientes = saldo.entradasPendientes,
                    salidasPendientes = saldo.salidasPendientes,
                    proyectado = saldo.proyectado,
                    entradasTotales = saldo.entradasTotales,
                    salidasTotales = saldo.salidasTotales,
                    currency = currency,
                )
            }
            item(key = "calendario") {
                CalendarioPlaneados(
                    mes = mesVisible,
                    hoy = hoy,
                    porDia = porDia,
                    seleccionado = diaSeleccionado,
                    onMesChange = { mesVisible = it },
                    onDiaClick = { dia ->
                        diaSeleccionado = if (diaSeleccionado == dia) null else dia
                    },
                )
            }
            diaSeleccionado?.let { dia ->
                item(key = "dia-$dia") {
                    DiaSeleccionadoCard(
                        dia = dia,
                        ocurrencias = porDia[dia].orEmpty(),
                        saldoAlCierre = saldoProyectadoAl(
                            ocurrencias = ocurrencias,
                            disponibleHoy = detalle.disponibleHoy,
                            hoy = hoy,
                            fecha = dia,
                        ),
                        esPasado = dia < hoy,
                        currency = currency,
                        onOcurrenciaClick = { planeadosViewModel.startEdit(it.planeado) },
                        onAgregar = { planeadosViewModel.startCreate(dia) },
                    )
                }
            }
            item(key = "titulo-planeados") {
                Text(
                    text = "Movimientos planeados",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            if (planeados.items.isEmpty() && !planeados.isLoading) {
                item(key = "sin-planeados") {
                    OsnovaEmptyState(
                        title = "Sin planeados",
                        message = "Agrega pagos o ingresos futuros de este presupuesto.",
                        actionLabel = "Agregar",
                        onAction = { planeadosViewModel.startCreate() },
                    )
                }
            } else {
                items(planeados.items, key = { it.id }) { item ->
                    PlaneadoRow(
                        item = item,
                        montoLabel = currency.format(item.monto),
                        onClick = { planeadosViewModel.startEdit(item) },
                        onDelete = { pendingDelete = item },
                    )
                }
            }
        }
    }

    val editingPlaneado = planeados.editing
    if (planeados.showEditor && editingPlaneado != null && planeados.presupuestos.isNotEmpty()) {
        PlaneadoEditorSheet(
            initial = editingPlaneado,
            presupuestos = planeados.presupuestos,
            categorias = planeados.categorias,
            onDismiss = planeadosViewModel::dismissEditor,
            onSave = planeadosViewModel::save,
        )
    }

    detalle.editing?.let { editor ->
        PresupuestoEditorSheet(
            initial = editor,
            onDismiss = detalleViewModel::dismissEditor,
            onSave = detalleViewModel::save,
        )
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Eliminar planeado") },
            text = { Text("¿Eliminar \"${item.descripcion}\"?") },
            confirmButton = {
                TextButton(onClick = {
                    planeadosViewModel.delete(item)
                    pendingDelete = null
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") }
            },
        )
    }

    val error = detalle.errorMessage ?: planeados.errorMessage
    if (error != null) {
        AlertDialog(
            onDismissRequest = {
                detalleViewModel.clearError()
                planeadosViewModel.clearError()
            },
            title = { Text("Aviso") },
            text = { Text(error) },
            confirmButton = {
                TextButton(onClick = {
                    detalleViewModel.clearError()
                    planeadosViewModel.clearError()
                }) { Text("OK") }
            },
        )
    }
}

@Composable
private fun SaldoPresupuestoCard(
    disponibleHoy: Double,
    cuentasDisponibles: Int,
    entradasPendientes: Double,
    salidasPendientes: Double,
    proyectado: Double,
    entradasTotales: Double,
    salidasTotales: Double,
    currency: NumberFormat,
) {
    OsnovaCard(modifier = Modifier.fillMaxWidth()) {
        Text("Saldo disponible", style = MaterialTheme.typography.titleSmall)
        OsnovaAmount(
            text = currency.format(proyectado),
            tone = amountToneForSaldo(proyectado),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
        )
        Text(
            text = "Proyectado al cumplir los planeados pendientes.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        SaldoLinea(
            etiqueta = when (cuentasDisponibles) {
                0 -> "Disponible hoy (sin cuentas disponibles)"
                1 -> "Disponible hoy · 1 cuenta"
                else -> "Disponible hoy · $cuentasDisponibles cuentas"
            },
            monto = currency.format(disponibleHoy),
            color = MaterialTheme.colorScheme.onSurface,
        )
        SaldoLinea(
            etiqueta = "Entradas pendientes",
            monto = "+${currency.format(entradasPendientes)}",
            color = LimaSenal,
        )
        SaldoLinea(
            etiqueta = "Salidas pendientes",
            monto = "−${currency.format(salidasPendientes)}",
            color = Coral,
        )
        Text(
            text = "Total del presupuesto: +${currency.format(entradasTotales)} · " +
                "−${currency.format(salidasTotales)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SaldoLinea(
    etiqueta: String,
    monto: String,
    color: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(text = monto, style = MaterialTheme.typography.bodyMedium, color = color)
    }
}

@Composable
private fun CalendarioPlaneados(
    mes: String,
    hoy: String,
    porDia: Map<String, List<PlaneadoOcurrencia>>,
    seleccionado: String?,
    onMesChange: (String) -> Unit,
    onDiaClick: (String) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val celdas = remember(mes) { celdasDelMes(mes) }
    OsnovaCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { onMesChange(moverMes(mes, -1)) }) {
                Icon(
                    Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                    contentDescription = "Mes anterior",
                )
            }
            Text(
                text = etiquetaMes(mes),
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .clickable { onMesChange(hoy.take(7)) },
            )
            IconButton(onClick = { onMesChange(moverMes(mes, 1)) }) {
                Icon(
                    Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = "Mes siguiente",
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("L", "M", "M", "J", "V", "S", "D").forEach { dia ->
                Text(
                    text = dia,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        celdas.chunked(7).forEach { semana ->
            Row(modifier = Modifier.fillMaxWidth()) {
                semana.forEach { fecha ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .padding(2.dp),
                    ) {
                        if (fecha != null) {
                            DiaCalendario(
                                fecha = fecha,
                                ocurrencias = porDia[fecha].orEmpty(),
                                esHoy = fecha == hoy,
                                seleccionado = fecha == seleccionado,
                                onClick = {
                                    haptic.osnovaPress()
                                    onDiaClick(fecha)
                                },
                            )
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LeyendaPunto(color = LimaSenal, texto = "Entrada")
            LeyendaPunto(color = Coral, texto = "Salida")
        }
    }
}

@Composable
private fun DiaCalendario(
    fecha: String,
    ocurrencias: List<PlaneadoOcurrencia>,
    esHoy: Boolean,
    seleccionado: Boolean,
    onClick: () -> Unit,
) {
    val tieneEntrada = ocurrencias.any { it.direccion == 1 }
    val tieneSalida = ocurrencias.any { it.direccion == -1 }
    val shape = RoundedCornerShape(8.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .clip(shape)
            .background(
                if (seleccionado) AzulOsnova.copy(alpha = 0.18f) else Color.Transparent,
            )
            .then(
                if (esHoy) {
                    Modifier.border(BorderStroke(1.dp, AzulOsnova), shape)
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick),
    ) {
        Text(
            text = fecha.takeLast(2).trimStart('0'),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (ocurrencias.isNotEmpty()) FontWeight.SemiBold else FontWeight.Normal,
            color = if (seleccionado) AzulOsnova else MaterialTheme.colorScheme.onSurface,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.height(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (tieneEntrada) Punto(LimaSenal)
            if (tieneSalida) Punto(Coral)
        }
    }
}

@Composable
private fun Punto(color: Color) {
    Box(
        modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(color),
    )
}

@Composable
private fun LeyendaPunto(color: Color, texto: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Punto(color)
        Text(
            text = texto,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun DiaSeleccionadoCard(
    dia: String,
    ocurrencias: List<PlaneadoOcurrencia>,
    saldoAlCierre: Double,
    esPasado: Boolean,
    currency: NumberFormat,
    onOcurrenciaClick: (PlaneadoOcurrencia) -> Unit,
    onAgregar: () -> Unit,
) {
    OsnovaCard(modifier = Modifier.fillMaxWidth()) {
        Text(etiquetaDiaLarga(dia), style = MaterialTheme.typography.titleSmall)
        if (ocurrencias.isEmpty()) {
            Text(
                text = "Sin movimientos planeados este día.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            ocurrencias.forEach { ocurrencia ->
                OsnovaPressableCard(
                    onClick = { onOcurrenciaClick(ocurrencia) },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    borderColor = if (ocurrencia.direccion == 1) LimaSenal else Coral,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ocurrencia.planeado.descripcion,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                            )
                            Text(
                                text = buildString {
                                    append(if (ocurrencia.direccion == 1) "Entrada" else "Salida")
                                    if (ocurrencia.total > 1) {
                                        append(" · pago ${ocurrencia.numero} de ${ocurrencia.total}")
                                    }
                                    ocurrencia.planeado.categoriaNombre?.let { append(" · $it") }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        OsnovaAmount(
                            text = currency.format(ocurrencia.monto),
                            tone = amountTone(ocurrencia.direccion),
                        )
                    }
                }
            }
        }
        if (!esPasado) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Saldo disponible al cierre",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                OsnovaAmount(
                    text = currency.format(saldoAlCierre),
                    tone = amountToneForSaldo(saldoAlCierre),
                )
            }
            OsnovaButton(
                text = "Agregar planeado este día",
                onClick = onAgregar,
                style = OsnovaButtonStyle.Text,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun fechaHoy(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)

/** Celdas de lunes a domingo; `null` para huecos antes/después del mes. */
private fun celdasDelMes(mes: String): List<String?> {
    val cal = calendarioMes(mes) ?: return emptyList()
    val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val offset = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
    val dias = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val celdas = mutableListOf<String?>()
    repeat(offset) { celdas += null }
    repeat(dias) { index ->
        val dia = cal.clone() as Calendar
        dia.set(Calendar.DAY_OF_MONTH, index + 1)
        celdas += format.format(dia.time)
    }
    while (celdas.size % 7 != 0) celdas += null
    return celdas
}

private fun calendarioMes(mes: String): Calendar? {
    val partes = mes.split("-")
    val year = partes.getOrNull(0)?.toIntOrNull() ?: return null
    val month = partes.getOrNull(1)?.toIntOrNull()?.takeIf { it in 1..12 } ?: return null
    return Calendar.getInstance().apply {
        clear()
        set(year, month - 1, 1)
    }
}

private fun moverMes(mes: String, delta: Int): String {
    val cal = calendarioMes(mes) ?: return mes
    cal.add(Calendar.MONTH, delta)
    return "%04d-%02d".format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
}

private val MESES = listOf(
    "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
    "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre",
)

private fun etiquetaMes(mes: String): String {
    val cal = calendarioMes(mes) ?: return mes
    return "${MESES[cal.get(Calendar.MONTH)]} ${cal.get(Calendar.YEAR)}"
}

private fun etiquetaDiaLarga(fecha: String): String {
    val partes = fecha.split("-")
    if (partes.size != 3) return fecha
    val mes = partes[1].toIntOrNull()?.takeIf { it in 1..12 } ?: return fecha
    return "${partes[2].trimStart('0')} de ${MESES[mes - 1].lowercase()} de ${partes[0]}"
}

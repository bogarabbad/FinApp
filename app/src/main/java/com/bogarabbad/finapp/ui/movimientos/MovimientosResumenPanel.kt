package com.bogarabbad.finapp.ui.movimientos

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bogarabbad.finapp.data.local.model.CuentaKardexLinea
import com.bogarabbad.finapp.data.local.model.MovimientoCategoria
import com.bogarabbad.finapp.ui.components.OsnovaAmount
import com.bogarabbad.finapp.ui.components.OsnovaAmountTone
import com.bogarabbad.finapp.ui.components.OsnovaButton
import com.bogarabbad.finapp.ui.components.OsnovaButtonStyle
import com.bogarabbad.finapp.ui.components.OsnovaCard
import com.bogarabbad.finapp.ui.components.OsnovaFilterChip
import com.bogarabbad.finapp.ui.components.OsnovaPressableCard
import com.bogarabbad.finapp.ui.components.amountTone
import com.bogarabbad.finapp.ui.components.osnovaPress
import com.bogarabbad.finapp.ui.theme.AzulOsnova
import com.bogarabbad.finapp.ui.theme.Coral
import com.bogarabbad.finapp.ui.theme.Grafito
import com.bogarabbad.finapp.ui.theme.LimaSenal
import com.bogarabbad.finapp.ui.theme.Niebla
import com.bogarabbad.finapp.ui.theme.OsnovaType
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max

@Composable
internal fun MovimientosResumenPanel(
    resumen: MovimientosResumen,
    rango: String,
    currency: NumberFormat,
    periodo: ResumenPeriodo,
    direccion: ResumenDireccion,
    categoriaDireccion: ResumenDireccion,
    categoriaGrafica: ResumenCategoriaGrafica,
    categoriaSeleccionada: ResumenCategoriaFiltro?,
    bucketSeleccionado: ResumenBucketFiltro?,
    categorias: List<MovimientoCategoria>,
    categoriasExcluidasIds: Set<Long>,
    onPeriodoChange: (ResumenPeriodo) -> Unit,
    onDireccionChange: (ResumenDireccion) -> Unit,
    onCategoriaDireccionChange: (ResumenDireccion) -> Unit,
    onCategoriaGraficaChange: (ResumenCategoriaGrafica) -> Unit,
    onCategoriaClick: (MovimientoCategoriaTotal) -> Unit,
    onClearCategoria: () -> Unit,
    onBucketClick: (MovimientoDia) -> Unit,
    onClearBucket: () -> Unit,
    onToggleCategoriaEnGraficas: (categoriaId: Long, incluida: Boolean) -> Unit,
    onCategoriaAbsolutoChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    /** Absoluto solo aplica si Dirección global es «Todas». */
    val absolutoCombinado =
        direccion == ResumenDireccion.TODAS && categoriaDireccion == ResumenDireccion.TODAS
    val haptic = LocalHapticFeedback.current
    val crecimiento = remember(
        resumen.movimientos,
        resumen.entradas,
        resumen.salidas,
        periodo,
        direccion,
        categoriaDireccion,
        categoriaGrafica,
        categoriaSeleccionada,
        bucketSeleccionado,
        categoriasExcluidasIds,
    ) {
        Animatable(0f)
    }
    LaunchedEffect(
        resumen.movimientos,
        resumen.entradas,
        resumen.salidas,
        periodo,
        direccion,
        categoriaDireccion,
        categoriaGrafica,
        categoriaSeleccionada,
        bucketSeleccionado,
        categoriasExcluidasIds,
    ) {
        crecimiento.snapTo(0f)
        crecimiento.animateTo(1f, tween(520))
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ResumenHero(resumen = resumen, rango = rango, currency = currency)
        FiltrosResumen(
            periodo = periodo,
            direccion = direccion,
            categoriaSeleccionada = categoriaSeleccionada,
            bucketSeleccionado = bucketSeleccionado,
            onPeriodoChange = onPeriodoChange,
            onDireccionChange = onDireccionChange,
            onClearCategoria = onClearCategoria,
            onClearBucket = onClearBucket,
        )
        if (categorias.isNotEmpty()) {
            OsnovaCard(modifier = Modifier.fillMaxWidth()) {
                Text("Categorías en gráficas", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "Desmarca las que no quieras medir (p. ej. transferencias).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    categorias.forEach { categoria ->
                        val incluida = categoria.id !in categoriasExcluidasIds
                        val etiqueta = buildString {
                            append(categoria.nombre)
                            if (categoria.esTransferencia) append(" · traspaso")
                        }
                        OsnovaFilterChip(
                            label = etiqueta,
                            selected = incluida,
                            onClick = {
                                onToggleCategoriaEnGraficas(categoria.id, !incluida)
                            },
                        )
                    }
                }
            }
        }
        var graficaPeriodoAmpliada by remember { mutableStateOf(false) }
        OsnovaCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(tituloPeriodo(periodo), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = when (periodo) {
                            ResumenPeriodo.DIA -> "Toca un día para filtrar · mantén pulsado para ver montos."
                            ResumenPeriodo.SEMANA -> "Toca una semana para filtrar · mantén pulsado para ver montos."
                            ResumenPeriodo.ANIO -> "Toca un mes para filtrar · mantén pulsado para ver montos."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (resumen.porPeriodo.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            haptic.osnovaPress()
                            graficaPeriodoAmpliada = true
                        },
                    ) {
                        Icon(
                            Icons.Outlined.OpenInFull,
                            contentDescription = "Ampliar gráfica",
                        )
                    }
                }
            }
            if (absolutoCombinado) {
                if (direccion == ResumenDireccion.TODAS) {
                    LeyendaDireccion()
                }
            } else {
                Text(
                    text = "Barras apiladas por categoría.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (resumen.porPeriodo.isEmpty()) {
                Text(
                    text = "Sin periodo para graficar.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                BarrasPorPeriodo(
                    periodos = resumen.porPeriodo,
                    progreso = crecimiento.value,
                    direccion = direccion,
                    absoluto = absolutoCombinado,
                    catalogo = categorias,
                    currency = currency,
                    seleccionado = bucketSeleccionado?.clave,
                    barHeight = 84.dp,
                    showMontosArriba = false,
                    onBucketClick = onBucketClick,
                )
            }
        }
        if (graficaPeriodoAmpliada && resumen.porPeriodo.isNotEmpty()) {
            GraficaPeriodoAmpliadaDialog(
                titulo = tituloPeriodo(periodo),
                periodos = resumen.porPeriodo,
                progreso = crecimiento.value,
                direccion = direccion,
                absoluto = absolutoCombinado,
                catalogo = categorias,
                currency = currency,
                seleccionado = bucketSeleccionado?.clave,
                onBucketClick = onBucketClick,
                onDismiss = { graficaPeriodoAmpliada = false },
            )
        }
        OsnovaCard(modifier = Modifier.fillMaxWidth()) {
            Text("Por categoría", style = MaterialTheme.typography.titleSmall)
            Text(
                text = when {
                    direccion == ResumenDireccion.ENTRADA ->
                        "Filtrado por Dirección · solo entradas."
                    direccion == ResumenDireccion.SALIDA ->
                        "Filtrado por Dirección · solo salidas."
                    absolutoCombinado ->
                        "Entradas (verde) y salidas (rojo) por valor absoluto."
                    else ->
                        "Entradas o salidas · barras o pastel · color de cada categoría."
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (direccion == ResumenDireccion.TODAS) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Checkbox(
                        checked = absolutoCombinado,
                        onCheckedChange = onCategoriaAbsolutoChange,
                    )
                    Text(
                        text = "Valor absoluto (entradas y salidas)",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onCategoriaAbsolutoChange(!absolutoCombinado) },
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                if (direccion == ResumenDireccion.TODAS && !absolutoCombinado) {
                    OsnovaFilterChip(
                        label = "Salidas",
                        selected = categoriaDireccion == ResumenDireccion.SALIDA,
                        onClick = { onCategoriaDireccionChange(ResumenDireccion.SALIDA) },
                    )
                    OsnovaFilterChip(
                        label = "Entradas",
                        selected = categoriaDireccion == ResumenDireccion.ENTRADA,
                        onClick = { onCategoriaDireccionChange(ResumenDireccion.ENTRADA) },
                    )
                }
                OsnovaFilterChip(
                    label = "Barras",
                    selected = categoriaGrafica == ResumenCategoriaGrafica.BARRAS,
                    onClick = { onCategoriaGraficaChange(ResumenCategoriaGrafica.BARRAS) },
                )
                OsnovaFilterChip(
                    label = "Pastel",
                    selected = categoriaGrafica == ResumenCategoriaGrafica.PASTEL,
                    onClick = { onCategoriaGraficaChange(ResumenCategoriaGrafica.PASTEL) },
                )
            }
            if (resumen.porCategoria.isEmpty()) {
                Text(
                    text = "Sin categorías en este filtro.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (categoriaGrafica == ResumenCategoriaGrafica.PASTEL) {
                PastelCategorias(
                    categorias = resumen.porCategoria,
                    catalogo = categorias,
                    absoluto = absolutoCombinado,
                    currency = currency,
                    progreso = crecimiento.value,
                    seleccionada = categoriaSeleccionada,
                    onCategoriaClick = onCategoriaClick,
                )
            } else {
                val maximo = resumen.porCategoria.maxOf { it.monto }
                resumen.porCategoria.forEach { categoria ->
                    val selected = categoriaSeleccionada?.nombre == categoria.nombre &&
                        categoriaSeleccionada.direccion == categoria.direccion
                    BarraCategoria(
                        item = categoria,
                        color = colorDeCategoria(categoria, categorias, absolutoCombinado),
                        maximo = maximo,
                        progreso = crecimiento.value,
                        montoLabel = currency.format(categoria.monto),
                        selected = selected,
                        onClick = { onCategoriaClick(categoria) },
                    )
                }
            }
            Text(
                text = when {
                    categoriaSeleccionada != null && bucketSeleccionado != null ->
                        "Movimientos · categoría y periodo"
                    categoriaSeleccionada != null -> "Movimientos · categoría"
                    bucketSeleccionado != null -> "Movimientos · periodo"
                    else -> "Movimientos"
                },
                style = MaterialTheme.typography.labelMedium,
            )
            if (resumen.lineasCategoria.isEmpty()) {
                Text(
                    text = "Sin movimientos en este filtro.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                resumen.lineasCategoria.forEach { linea ->
                    ResumenMovimientoRow(
                        linea = linea,
                        currency = currency,
                    )
                }
            }
        }
    }
}

@Composable
private fun ResumenMovimientoRow(
    linea: CuentaKardexLinea,
    currency: NumberFormat,
) {
    val esEntrada = linea.entrada > 0.0
    val monto = if (esEntrada) linea.entrada else linea.salida
    val montoLabel = if (esEntrada) {
        "+${currency.format(monto)}"
    } else {
        "−${currency.format(monto)}"
    }
    val titulo = when {
        linea.esTransferencia && esEntrada -> "Transferencia recibida"
        linea.esTransferencia -> "Transferencia enviada"
        else -> linea.concepto
    }
    val meta = buildString {
        append(linea.fecha.orEmpty())
        when {
            linea.esTransferencia && !linea.contraparte.isNullOrBlank() -> {
                append(if (esEntrada) " · De " else " · A ")
                append(linea.contraparte)
            }
            !linea.descripcion.isNullOrBlank() -> {
                append(" · ")
                append(linea.descripcion)
            }
        }
    }
    val tone = when {
        linea.esTransferencia -> OsnovaAmountTone.Neutral
        esEntrada -> OsnovaAmountTone.In
        else -> OsnovaAmountTone.Out
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
            )
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
            }
        }
        OsnovaAmount(text = montoLabel, tone = tone)
    }
}

@Composable
private fun FiltrosResumen(
    periodo: ResumenPeriodo,
    direccion: ResumenDireccion,
    categoriaSeleccionada: ResumenCategoriaFiltro?,
    bucketSeleccionado: ResumenBucketFiltro?,
    onPeriodoChange: (ResumenPeriodo) -> Unit,
    onDireccionChange: (ResumenDireccion) -> Unit,
    onClearCategoria: () -> Unit,
    onClearBucket: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Periodo", style = MaterialTheme.typography.labelMedium)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
            OsnovaFilterChip(
                label = "Día",
                selected = periodo == ResumenPeriodo.DIA,
                onClick = { onPeriodoChange(ResumenPeriodo.DIA) },
            )
            OsnovaFilterChip(
                label = "Semana",
                selected = periodo == ResumenPeriodo.SEMANA,
                onClick = { onPeriodoChange(ResumenPeriodo.SEMANA) },
            )
            OsnovaFilterChip(
                label = "Año",
                selected = periodo == ResumenPeriodo.ANIO,
                onClick = { onPeriodoChange(ResumenPeriodo.ANIO) },
            )
        }
        Text("Dirección", style = MaterialTheme.typography.labelMedium)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
            OsnovaFilterChip(
                label = "Todas",
                selected = direccion == ResumenDireccion.TODAS,
                onClick = { onDireccionChange(ResumenDireccion.TODAS) },
            )
            OsnovaFilterChip(
                label = "Entradas",
                selected = direccion == ResumenDireccion.ENTRADA,
                onClick = { onDireccionChange(ResumenDireccion.ENTRADA) },
            )
            OsnovaFilterChip(
                label = "Salidas",
                selected = direccion == ResumenDireccion.SALIDA,
                onClick = { onDireccionChange(ResumenDireccion.SALIDA) },
            )
        }
        if (bucketSeleccionado != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = etiquetaBucketSeleccionado(periodo, bucketSeleccionado),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AzulOsnova,
                    modifier = Modifier.weight(1f),
                )
                OsnovaButton(
                    text = "Quitar",
                    onClick = onClearBucket,
                    style = OsnovaButtonStyle.Text,
                )
            }
        }
        if (categoriaSeleccionada != null) {
            val sentido = if (categoriaSeleccionada.direccion == 1) "entrada" else "salida"
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Categoría: ${categoriaSeleccionada.nombre} · $sentido",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AzulOsnova,
                    modifier = Modifier.weight(1f),
                )
                OsnovaButton(
                    text = "Quitar",
                    onClick = onClearCategoria,
                    style = OsnovaButtonStyle.Text,
                )
            }
        }
    }
}

@Composable
private fun ResumenHero(
    resumen: MovimientosResumen,
    rango: String,
    currency: NumberFormat,
) {
    val conteo = if (resumen.movimientos == 1) "1 mov." else "${resumen.movimientos} mov."
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Grafito)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .semantics {
                contentDescription = "Neto ${currency.format(resumen.neto)}. " +
                    "Entradas ${currency.format(resumen.entradas)}. " +
                    "Salidas ${currency.format(resumen.salidas)}. $conteo."
            },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = rango, style = MaterialTheme.typography.labelMedium, color = Niebla)
            Text(text = conteo, style = MaterialTheme.typography.labelSmall, color = Niebla)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = "Neto", style = MaterialTheme.typography.labelSmall, color = Niebla)
                Text(
                    text = currency.format(resumen.neto),
                    style = OsnovaType.figure,
                    color = when {
                        resumen.neto < 0.0 -> Coral
                        resumen.neto > 0.0 -> LimaSenal
                        else -> Niebla
                    },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                    Text("Entradas", style = MaterialTheme.typography.labelSmall, color = Niebla)
                    OsnovaAmount(text = currency.format(resumen.entradas), tone = amountTone(1))
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                    Text("Salidas", style = MaterialTheme.typography.labelSmall, color = Niebla)
                    OsnovaAmount(text = currency.format(resumen.salidas), tone = amountTone(-1))
                }
            }
        }
    }
}

@Composable
private fun LeyendaDireccion() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        LeyendaPunto(color = LimaSenal, texto = "Entrada")
        LeyendaPunto(color = Coral, texto = "Salida")
    }
}

@Composable
private fun LeyendaPunto(color: Color, texto: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(color),
        )
        Text(
            text = texto,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun GraficaPeriodoAmpliadaDialog(
    titulo: String,
    periodos: List<MovimientoDia>,
    progreso: Float,
    direccion: ResumenDireccion,
    absoluto: Boolean,
    catalogo: List<MovimientoCategoria>,
    currency: NumberFormat,
    seleccionado: String?,
    onBucketClick: (MovimientoDia) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(titulo, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Mantén pulsada una barra para ver montos · toca para filtrar.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Cerrar")
                    }
                }
                if (absoluto && direccion == ResumenDireccion.TODAS) {
                    LeyendaDireccion()
                }
                BarrasPorPeriodo(
                    periodos = periodos,
                    progreso = progreso,
                    direccion = direccion,
                    absoluto = absoluto,
                    catalogo = catalogo,
                    currency = currency,
                    seleccionado = seleccionado,
                    barHeight = 220.dp,
                    showMontosArriba = true,
                    onBucketClick = onBucketClick,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BarrasPorPeriodo(
    periodos: List<MovimientoDia>,
    progreso: Float,
    direccion: ResumenDireccion,
    absoluto: Boolean,
    catalogo: List<MovimientoCategoria>,
    currency: NumberFormat,
    seleccionado: String?,
    barHeight: Dp,
    showMontosArriba: Boolean,
    onBucketClick: (MovimientoDia) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val maximo = if (absoluto) {
        periodos.maxOf {
            when (direccion) {
                ResumenDireccion.ENTRADA -> it.entradas
                ResumenDireccion.SALIDA -> it.salidas
                ResumenDireccion.TODAS -> max(it.entradas, it.salidas)
            }
        }
    } else {
        periodos.maxOf { it.segmentos.sumOf { seg -> seg.monto } }
    }.coerceAtLeast(1.0)
    val etiquetaAltura = 20.dp
    val montoAltura = if (showMontosArriba) 36.dp else 0.dp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .height(barHeight + etiquetaAltura + montoAltura + 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        periodos.forEach { periodo ->
            val activo = seleccionado == periodo.fecha
            val tooltipState = rememberTooltipState(isPersistent = true)
            val detalle = remember(periodo, absoluto, direccion, currency) {
                detalleMontosPeriodo(periodo, absoluto, direccion, currency)
            }
            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                    TooltipAnchorPosition.Above,
                ),
                tooltip = {
                    PlainTooltip {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 220.dp)
                                .padding(2.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = periodo.etiqueta,
                                style = MaterialTheme.typography.labelMedium,
                            )
                            detalle.forEach { linea ->
                                Text(
                                    text = linea,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                },
                state = tooltipState,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (activo) AzulOsnova.copy(alpha = 0.14f) else Color.Transparent,
                        )
                        .clickable(
                            interactionSource = remember(periodo.fecha) {
                                MutableInteractionSource()
                            },
                            indication = null,
                        ) {
                            haptic.osnovaPress()
                            onBucketClick(periodo)
                        }
                        .padding(horizontal = 3.dp, vertical = 2.dp),
                ) {
                    if (showMontosArriba) {
                        Text(
                            text = montoResumenCorto(periodo, absoluto, direccion, currency),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .widthIn(min = 28.dp, max = 56.dp)
                                .heightIn(min = montoAltura),
                        )
                    }
                    if (absoluto) {
                        Row(
                            modifier = Modifier.height(barHeight),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            if (direccion != ResumenDireccion.SALIDA) {
                                BarraVertical(
                                    fraccion = (periodo.entradas / maximo).toFloat() * progreso,
                                    color = LimaSenal,
                                    barHeight = barHeight,
                                    barWidth = if (showMontosArriba) 14.dp else 9.dp,
                                )
                            }
                            if (direccion != ResumenDireccion.ENTRADA) {
                                BarraVertical(
                                    fraccion = (periodo.salidas / maximo).toFloat() * progreso,
                                    color = Coral,
                                    barHeight = barHeight,
                                    barWidth = if (showMontosArriba) 14.dp else 9.dp,
                                )
                            }
                        }
                    } else {
                        BarraApiladaPeriodo(
                            segmentos = periodo.segmentos,
                            maximo = maximo,
                            progreso = progreso,
                            catalogo = catalogo,
                            barHeight = barHeight,
                            barWidth = if (showMontosArriba) 18.dp else 14.dp,
                        )
                    }
                    Text(
                        text = periodo.etiqueta,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (activo) {
                            AzulOsnova
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun BarraApiladaPeriodo(
    segmentos: List<MovimientoPeriodoSegmento>,
    maximo: Double,
    progreso: Float,
    catalogo: List<MovimientoCategoria>,
    barHeight: Dp,
    barWidth: Dp,
) {
    val total = segmentos.sumOf { it.monto }
    val fraccionTotal = if (maximo <= 0.0 || total <= 0.0) {
        0f
    } else {
        ((total / maximo).toFloat() * progreso).coerceIn(0f, 1f)
    }
    val alturaTotal = barHeight * fraccionTotal
    Box(
        modifier = Modifier
            .width(barWidth)
            .height(barHeight),
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (fraccionTotal > 0f) {
            Column(
                modifier = Modifier
                    .width(barWidth)
                    .height(if (alturaTotal < 2.dp) 2.dp else alturaTotal)
                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)),
            ) {
                segmentos.forEach { segmento ->
                    val peso = (segmento.monto / total).toFloat().coerceAtLeast(0.01f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(peso)
                            .background(
                                colorDeSegmento(segmento, catalogo, absoluto = false),
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun BarraVertical(
    fraccion: Float,
    color: Color,
    barHeight: Dp,
    barWidth: Dp,
) {
    val altura = barHeight * fraccion.coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .width(barWidth)
            .height(if (altura < 2.dp && fraccion > 0f) 2.dp else altura)
            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
            .background(color),
    )
}

private fun detalleMontosPeriodo(
    periodo: MovimientoDia,
    absoluto: Boolean,
    direccion: ResumenDireccion,
    currency: NumberFormat,
): List<String> {
    if (absoluto) {
        return buildList {
            if (direccion != ResumenDireccion.SALIDA && periodo.entradas > 0.0) {
                add("Entradas ${currency.format(periodo.entradas)}")
            }
            if (direccion != ResumenDireccion.ENTRADA && periodo.salidas > 0.0) {
                add("Salidas ${currency.format(periodo.salidas)}")
            }
            if (isEmpty()) add("Sin movimientos")
        }
    }
    if (periodo.segmentos.isEmpty()) return listOf("Sin movimientos")
    return periodo.segmentos.map { seg ->
        val sentido = if (seg.direccion == 1) "+" else "−"
        "${seg.nombre}: $sentido${currency.format(seg.monto)}"
    }
}

private fun montoResumenCorto(
    periodo: MovimientoDia,
    absoluto: Boolean,
    direccion: ResumenDireccion,
    currency: NumberFormat,
): String {
    if (absoluto) {
        return when (direccion) {
            ResumenDireccion.ENTRADA ->
                if (periodo.entradas > 0.0) currency.format(periodo.entradas) else "—"
            ResumenDireccion.SALIDA ->
                if (periodo.salidas > 0.0) currency.format(periodo.salidas) else "—"
            ResumenDireccion.TODAS -> {
                val partes = buildList {
                    if (periodo.entradas > 0.0) add("+${currency.format(periodo.entradas)}")
                    if (periodo.salidas > 0.0) add("−${currency.format(periodo.salidas)}")
                }
                if (partes.isEmpty()) "—" else partes.joinToString("\n")
            }
        }
    }
    val total = periodo.segmentos.sumOf { it.monto }
    return if (total > 0.0) currency.format(total) else "—"
}

@Composable
private fun PastelCategorias(
    categorias: List<MovimientoCategoriaTotal>,
    catalogo: List<MovimientoCategoria>,
    absoluto: Boolean,
    currency: NumberFormat,
    progreso: Float,
    seleccionada: ResumenCategoriaFiltro?,
    onCategoriaClick: (MovimientoCategoriaTotal) -> Unit,
) {
    val total = categorias.sumOf { it.monto }.coerceAtLeast(0.000_000_1)
    val colores = remember(categorias, catalogo, absoluto) {
        categorias.map { colorDeCategoria(it, catalogo, absoluto) }
    }
    val percentFormat = remember {
        NumberFormat.getPercentInstance(Locale("es", "MX")).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 1
        }
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .size(148.dp)
                .semantics {
                    contentDescription = "Gráfica de pastel por categoría"
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(148.dp)) {
                val diameter = size.minDimension * progreso.coerceIn(0.15f, 1f)
                val topLeft = Offset(
                    (size.width - diameter) / 2f,
                    (size.height - diameter) / 2f,
                )
                val arcSize = Size(diameter, diameter)
                var start = -90f
                categorias.forEachIndexed { index, item ->
                    val sweep = ((item.monto / total) * 360.0).toFloat().coerceAtLeast(0.4f)
                    val color = colores[index]
                    val selected = seleccionada?.nombre == item.nombre &&
                        seleccionada.direccion == item.direccion
                    drawArc(
                        color = color,
                        startAngle = start,
                        sweepAngle = sweep * progreso.coerceIn(0f, 1f),
                        useCenter = true,
                        topLeft = topLeft,
                        size = arcSize,
                    )
                    if (selected) {
                        drawArc(
                            color = Niebla,
                            startAngle = start,
                            sweepAngle = sweep * progreso.coerceIn(0f, 1f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = 4.dp.toPx()),
                        )
                    }
                    start += sweep
                }
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            categorias.forEachIndexed { index, item ->
                val selected = seleccionada?.nombre == item.nombre &&
                    seleccionada.direccion == item.direccion
                val pct = (item.monto / total).toFloat()
                OsnovaPressableCard(
                    onClick = { onCategoriaClick(item) },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(colores[index]),
                        )
                        Text(
                            text = item.nombre,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (selected) AzulOsnova else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = percentFormat.format(pct),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OsnovaAmount(
                            text = currency.format(item.monto),
                            tone = amountTone(item.direccion),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BarraCategoria(
    item: MovimientoCategoriaTotal,
    color: Color,
    maximo: Double,
    progreso: Float,
    montoLabel: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val fraccion = if (maximo <= 0.0) 0f else (item.monto / maximo).toFloat() * progreso
    OsnovaPressableCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(color),
            )
            Text(
                text = item.nombre,
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) AzulOsnova else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            OsnovaAmount(text = montoLabel, tone = amountTone(item.direccion))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraccion.coerceIn(0f, 1f))
                    .clip(RoundedCornerShape(8.dp))
                    .background(color),
            )
        }
        if (selected) {
            Text(
                text = "Filtro activo",
                style = MaterialTheme.typography.labelSmall,
                color = AzulOsnova,
            )
        }
    }
}

private fun colorDeCategoria(
    item: MovimientoCategoriaTotal,
    catalogo: List<MovimientoCategoria>,
    absoluto: Boolean,
): Color {
    if (absoluto) {
        return if (item.direccion == 1) LimaSenal else Coral
    }
    val hex = catalogo.firstOrNull {
        it.nombre == item.nombre && it.direccion == item.direccion
    }?.color
    return parseCategoriaColor(hex)
}

private fun colorDeSegmento(
    item: MovimientoPeriodoSegmento,
    catalogo: List<MovimientoCategoria>,
    absoluto: Boolean,
): Color {
    if (absoluto) {
        return if (item.direccion == 1) LimaSenal else Coral
    }
    val hex = catalogo.firstOrNull {
        it.nombre == item.nombre && it.direccion == item.direccion
    }?.color
    return parseCategoriaColor(hex)
}

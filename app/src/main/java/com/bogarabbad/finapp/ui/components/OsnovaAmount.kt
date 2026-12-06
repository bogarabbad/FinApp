package com.bogarabbad.finapp.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.bogarabbad.finapp.ui.theme.Blanco
import com.bogarabbad.finapp.ui.theme.Coral
import com.bogarabbad.finapp.ui.theme.Grafito
import com.bogarabbad.finapp.ui.theme.LimaSenal
import com.bogarabbad.finapp.ui.theme.OsnovaType

enum class OsnovaAmountTone {
    Neutral,
    In,
    Out,
}

@Composable
fun OsnovaAmount(
    text: String,
    tone: OsnovaAmountTone,
    modifier: Modifier = Modifier,
    style: TextStyle = OsnovaType.figure,
) {
    val color = when (tone) {
        OsnovaAmountTone.Neutral -> Blanco
        OsnovaAmountTone.In -> LimaSenal
        OsnovaAmountTone.Out -> Coral
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Grafito,
        contentColor = color,
    ) {
        Text(
            text = text,
            style = style,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

fun amountTone(direccion: Int?): OsnovaAmountTone = when (direccion) {
    1 -> OsnovaAmountTone.In
    -1 -> OsnovaAmountTone.Out
    else -> OsnovaAmountTone.Neutral
}

fun amountToneForSaldo(monto: Double): OsnovaAmountTone = when {
    monto < 0.0 -> OsnovaAmountTone.Out
    monto > 0.0 -> OsnovaAmountTone.In
    else -> OsnovaAmountTone.Neutral
}

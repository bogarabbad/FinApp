package com.bogarabbad.finapp.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bogarabbad.finapp.ui.theme.Manrope

enum class OsnovaButtonStyle {
    Primary,
    Secondary,
    Text,
}

private val OsnovaButtonShape = RoundedCornerShape(16.dp)
private val OsnovaButtonPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
private val OsnovaButtonLabelStyle = TextStyle(
    fontFamily = Manrope,
    fontWeight = FontWeight.Bold,
    fontSize = 19.sp,
    lineHeight = 24.sp,
)

@Composable
fun OsnovaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    style: OsnovaButtonStyle = OsnovaButtonStyle.Primary,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !loading) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "osnovaButtonPress",
    )
    val buttonModifier = modifier
        .heightIn(min = 48.dp)
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .semantics {
            if (loading) stateDescription = "Guardando"
        }
    val click = {
        if (!loading) {
            haptic.osnovaPress()
            onClick()
        }
    }
    when (style) {
        OsnovaButtonStyle.Primary -> Button(
            onClick = click,
            modifier = buttonModifier,
            enabled = enabled,
            shape = OsnovaButtonShape,
            contentPadding = OsnovaButtonPadding,
            interactionSource = interactionSource,
            colors = primaryColors(),
        ) {
            OsnovaButtonLabel(text = text, loading = loading)
        }
        OsnovaButtonStyle.Secondary -> OutlinedButton(
            onClick = click,
            modifier = buttonModifier,
            enabled = enabled,
            shape = OsnovaButtonShape,
            contentPadding = OsnovaButtonPadding,
            interactionSource = interactionSource,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            colors = secondaryColors(),
        ) {
            OsnovaButtonLabel(text = text, loading = loading)
        }
        OsnovaButtonStyle.Text -> TextButton(
            onClick = click,
            modifier = buttonModifier,
            enabled = enabled,
            shape = OsnovaButtonShape,
            contentPadding = OsnovaButtonPadding,
            interactionSource = interactionSource,
            colors = textColors(),
        ) {
            OsnovaButtonLabel(text = text, loading = loading)
        }
    }
}

@Composable
private fun primaryColors(): ButtonColors = ButtonDefaults.buttonColors(
    containerColor = MaterialTheme.colorScheme.primary,
    contentColor = MaterialTheme.colorScheme.onPrimary,
    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
private fun secondaryColors(): ButtonColors = ButtonDefaults.outlinedButtonColors(
    containerColor = Color.Transparent,
    contentColor = MaterialTheme.colorScheme.onSurface,
    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
private fun textColors(): ButtonColors = ButtonDefaults.textButtonColors(
    contentColor = MaterialTheme.colorScheme.primary,
    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
private fun OsnovaButtonLabel(
    text: String,
    loading: Boolean,
) {
    Box(contentAlignment = Alignment.Center) {
        Text(
            text = text,
            style = OsnovaButtonLabelStyle,
            modifier = Modifier.alpha(0f),
        )
        AnimatedContent(
            targetState = loading,
            transitionSpec = {
                fadeIn(tween(180)) togetherWith fadeOut(tween(120))
            },
            contentAlignment = Alignment.Center,
            label = "osnovaButtonLoading",
        ) { isLoading ->
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = LocalContentColor.current,
                )
            } else {
                Text(text = text, style = OsnovaButtonLabelStyle)
            }
        }
    }
}

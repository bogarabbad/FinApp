package com.bogarabbad.finapp.ui.components

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

fun HapticFeedback.osnovaPress() {
    performHapticFeedback(HapticFeedbackType.TextHandleMove)
}

fun HapticFeedback.osnovaConfirm() {
    performHapticFeedback(HapticFeedbackType.Confirm)
}

fun HapticFeedback.osnovaReject() {
    performHapticFeedback(HapticFeedbackType.Reject)
}

fun HapticFeedback.osnovaThreshold() {
    performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
}

fun HapticFeedback.osnovaTick() {
    performHapticFeedback(HapticFeedbackType.SegmentTick)
}

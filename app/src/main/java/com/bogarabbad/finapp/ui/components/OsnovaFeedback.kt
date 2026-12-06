package com.bogarabbad.finapp.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalHapticFeedback

@Composable
fun OsnovaMessageEffect(
    errorMessage: String? = null,
    successMessage: String? = null,
) {
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(errorMessage) {
        if (!errorMessage.isNullOrBlank()) haptic.osnovaReject()
    }
    LaunchedEffect(successMessage) {
        if (!successMessage.isNullOrBlank()) haptic.osnovaConfirm()
    }
}

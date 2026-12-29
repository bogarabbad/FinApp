package com.bogarabbad.finapp.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> CrudListScaffold(
    items: List<T>,
    isLoading: Boolean,
    errorMessage: String?,
    onClearError: () -> Unit,
    onAddClick: (() -> Unit)? = null,
    emptyMessage: String,
    itemKey: (T) -> Any,
    onRefresh: () -> Unit,
    refreshNonce: Int,
    modifier: Modifier = Modifier,
    emptyTitle: String = "Sin registros",
    emptyIcon: ImageVector = Icons.Filled.Add,
    emptyActionLabel: String = "Agregar",
    canSwipeDelete: (T) -> Boolean = { false },
    onSwipeDelete: ((T) -> Unit)? = null,
    itemContent: @Composable (T) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    var refreshing by remember { mutableStateOf(false) }
    val appeared = remember { mutableSetOf<Any>() }
    LaunchedEffect(refreshNonce) {
        refreshing = false
    }
    OsnovaMessageEffect(errorMessage = errorMessage)

    Box(modifier = modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                haptic.osnovaThreshold()
                refreshing = true
                onRefresh()
            },
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                isLoading && items.isEmpty() -> OsnovaShimmerList()
                items.isEmpty() -> {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        item {
                            OsnovaEmptyState(
                                title = emptyTitle,
                                message = emptyMessage,
                                icon = emptyIcon,
                                actionLabel = if (onAddClick != null) emptyActionLabel else null,
                                onAction = onAddClick,
                            )
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 96.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(
                            items = items,
                            key = { _, item -> itemKey(item) },
                        ) { index, item ->
                            val key = itemKey(item)
                            val progress = remember(key) {
                                Animatable(if (appeared.contains(key)) 1f else 0f)
                            }
                            LaunchedEffect(key) {
                                if (!appeared.contains(key)) {
                                    delay((index.coerceAtMost(8) * 36).toLong())
                                    progress.animateTo(1f, tween(240))
                                    appeared.add(key)
                                }
                            }
                            val rowModifier = Modifier.graphicsLayer {
                                alpha = progress.value
                                translationY = (1f - progress.value) * 18.dp.toPx()
                            }
                            val swipe = onSwipeDelete
                            if (swipe != null && canSwipeDelete(item)) {
                                OsnovaSwipeRow(
                                    onSwipe = { swipe(item) },
                                    modifier = rowModifier,
                                ) {
                                    itemContent(item)
                                }
                            } else {
                                Box(modifier = rowModifier) {
                                    itemContent(item)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (onAddClick != null && !(isLoading && items.isEmpty())) {
            FloatingActionButton(
                onClick = {
                    haptic.osnovaPress()
                    onAddClick()
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Agregar")
            }
        }
    }

    if (errorMessage != null) {
        AlertDialog(
            onDismissRequest = onClearError,
            title = { Text("Aviso") },
            text = { Text(errorMessage) },
            confirmButton = {
                TextButton(onClick = onClearError) { Text("OK") }
            },
        )
    }
}

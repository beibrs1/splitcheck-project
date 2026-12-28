package com.splitcheck.app.ui.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.splitcheck.app.ui.theme.CardSurface

/**
 * Диалоги и шторки открываются в отдельном окне, и Compose заново берёт для них язык телефона.
 * Поэтому передаём внутрь контекст с языком, выбранным в приложении.
 */
@Composable
private fun keepLanguage(content: @Composable () -> Unit): @Composable () -> Unit {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return {
        CompositionLocalProvider(LocalContext provides context, LocalConfiguration provides configuration, content = content)
    }
}

@Composable
fun AppDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable () -> Unit,
    text: @Composable () -> Unit = {},
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = keepLanguage(title),
        text = keepLanguage(text),
        confirmButton = keepLanguage(confirmButton),
        dismissButton = keepLanguage(dismissButton),
        containerColor = CardSurface,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppBottomSheet(onDismissRequest: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = CardSurface,
    ) {
        CompositionLocalProvider(LocalContext provides context, LocalConfiguration provides configuration) { content() }
    }
}

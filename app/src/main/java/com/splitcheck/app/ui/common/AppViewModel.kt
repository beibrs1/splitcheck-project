package com.splitcheck.app.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.splitcheck.app.SplitCheckApp
import com.splitcheck.app.di.AppContainer

@Composable
inline fun <reified VM : ViewModel> appViewModel(crossinline create: (AppContainer) -> VM): VM {
    val container = (LocalContext.current.applicationContext as SplitCheckApp).container
    return viewModel { create(container) }
}

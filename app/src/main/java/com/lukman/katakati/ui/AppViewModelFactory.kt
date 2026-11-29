package com.lukman.katakati.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lukman.katakati.AppContainer
import com.lukman.katakati.KatakatiApp

@Composable
fun appContainer(): AppContainer = (LocalContext.current.applicationContext as KatakatiApp).container

/**
 * Creates (or reuses) a ViewModel scoped to the current navigation destination, giving its
 * constructor access to the app's dependencies.
 */
@Composable
inline fun <reified VM : ViewModel> appViewModel(crossinline creator: (AppContainer) -> VM): VM {
    val container = appContainer()
    return viewModel(
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = creator(container) as T
        },
    )
}

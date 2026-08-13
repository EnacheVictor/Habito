package com.victorenache.habito

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.victorenache.habito.di.initKoin

fun main() {
    initKoin()
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Habito",
        ) {
            App()
        }
    }
}
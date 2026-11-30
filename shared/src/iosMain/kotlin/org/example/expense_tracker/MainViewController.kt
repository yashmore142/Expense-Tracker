package org.example.expense_tracker

import androidx.compose.ui.window.ComposeUIViewController
import org.example.expense_tracker.data.local.DriverFactory
import org.example.expense_tracker.data.local.IosDriverFactory
import org.example.expense_tracker.di.initKoin
import org.koin.dsl.module

fun MainViewController() = ComposeUIViewController(
    configure = {
        initKoin(module { single<DriverFactory> { IosDriverFactory() } })
    },
) { App() }

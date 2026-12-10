package org.example.expense_tracker.di

import android.content.Context
import org.example.expense_tracker.data.local.AndroidDriverFactory
import org.example.expense_tracker.data.local.DriverFactory
import org.example.expense_tracker.domain.export.PdfExporter
import org.example.expense_tracker.export.AndroidPdfExporter
import org.koin.dsl.module

/** Call once from Application.onCreate(). */
fun initKoinAndroid(context: Context) = initKoin(
    module {
        single<DriverFactory> { AndroidDriverFactory(context.applicationContext) }
        single<PdfExporter> { AndroidPdfExporter(context.applicationContext) }
    }
)

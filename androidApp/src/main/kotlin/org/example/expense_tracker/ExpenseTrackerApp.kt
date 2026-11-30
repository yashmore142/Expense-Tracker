package org.example.expense_tracker

import android.app.Application
import org.example.expense_tracker.di.initKoinAndroid

class ExpenseTrackerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoinAndroid(this)
    }
}

package org.example.expense_tracker.data.local

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import org.example.expense_tracker.db.ExpenseDatabase

class AndroidDriverFactory(private val context: Context) : DriverFactory {
    override fun create(): SqlDriver =
        AndroidSqliteDriver(ExpenseDatabase.Schema, context, DATABASE_NAME)
}

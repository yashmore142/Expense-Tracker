package org.example.expense_tracker.data.local

import app.cash.sqldelight.db.SqlDriver
import org.example.expense_tracker.db.ExpenseDatabase

/** Each platform supplies its own SQLite driver (Android / Native). */
fun interface DriverFactory {
    fun create(): SqlDriver
}

const val DATABASE_NAME = "expense_tracker.db"

fun createDatabase(factory: DriverFactory): ExpenseDatabase = ExpenseDatabase(factory.create())

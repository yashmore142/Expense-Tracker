package org.example.expense_tracker.data.local

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import org.example.expense_tracker.db.ExpenseDatabase

class IosDriverFactory : DriverFactory {
    override fun create(): SqlDriver = NativeSqliteDriver(ExpenseDatabase.Schema, DATABASE_NAME)
}

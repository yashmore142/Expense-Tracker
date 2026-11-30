package org.example.expense_tracker.presentation.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

/** Every destination in the app. Routes are @Serializable so the back stack survives process death. */
sealed interface Route : NavKey {

    // ── Top level (bottom bar) ──
    @Serializable data object Home : Route
    @Serializable data object Transactions : Route
    @Serializable data object Stats : Route
    @Serializable data object Settings : Route

    // ── Detail ──
    /** [transactionId] == null → add mode. */
    @Serializable data class AddEdit(val transactionId: Long? = null) : Route
    @Serializable data object Categories : Route
    @Serializable data object Budget : Route
}

val TopLevelRoutes: List<Route> = listOf(Route.Home, Route.Transactions, Route.Stats, Route.Settings)

/** Needed on non-JVM targets (iOS) for NavKey open polymorphism when saving the back stack. */
val RouteSerializersModule = SerializersModule {
    polymorphic(NavKey::class) {
        subclass(Route.Home::class)
        subclass(Route.Transactions::class)
        subclass(Route.Stats::class)
        subclass(Route.Settings::class)
        subclass(Route.AddEdit::class)
        subclass(Route.Categories::class)
        subclass(Route.Budget::class)
    }
}

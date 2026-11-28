package com.rojasdev.apprecconproject.ui

import androidx.annotation.Keep
import kotlinx.serialization.Serializable

/** Type-safe navigation destinations (Navigation 2.8+). Marker so screens can pass "where to go" without a NavController. */
sealed interface Destination

@Serializable data object Welcome : Destination
@Serializable data object PriceSetup : Destination
@Serializable data object Home : Destination
@Serializable data object Recollection : Destination
@Serializable data class CollectorDetail(val id: Int) : Destination
@Serializable data object Labor : Destination

/**
 * The two tabs of Informes, as in the legacy screen: the day calendar and the PDF/Excel report creator.
 * Kept from R8: Navigation finds a route enum by its class name, and the minified release crashed at launch without it.
 */
@Keep
@Serializable enum class ReportsTab { Calendar, Create }

/** Informes: one screen with both tabs; [tab] is the one it opens on. */
@Serializable data class Reports(val tab: ReportsTab = ReportsTab.Calendar) : Destination
/** In-app PDF viewer; [path] must be a file of the app's `informes` folder (validated by the viewer). */
@Serializable data class ReportViewer(val path: String) : Destination
@Serializable data object Settings : Destination
@Serializable data object Prices : Destination
@Serializable data object PriceHistory : Destination
@Serializable data object Help : Destination

/** V9: [kind] is `ReceiptViewModel.KIND_COLLECTION` or `KIND_LABOR`. */
@Serializable data class ReceiptRoute(val kind: String, val id: Int, val weekStart: String, val justPaid: Boolean = false) : Destination

/** String contract the report reminder (notification.ReportReminderReceiver) writes in `AppActivity.EXTRA_ROUTE`. */
object Routes {
    const val REPORTS_CALENDAR = "analytics"
}

/** Maps the notification extra to a destination; unknown values are ignored. */
fun destinationForExtra(route: String?): Destination? = when (route) {
    Routes.REPORTS_CALENDAR -> Reports(ReportsTab.Create) // the reminder asks to create the report history
    else -> null
}

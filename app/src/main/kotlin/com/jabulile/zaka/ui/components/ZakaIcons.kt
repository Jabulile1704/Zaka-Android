package com.jabulile.zaka.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardMembership
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.TakeoutDining
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.ui.graphics.vector.ImageVector
import com.jabulile.zaka.core.ExpenseCategory

/**
 * Every icon the app draws, in one file.
 *
 * `ExpenseCategory.iconName` in `:core` records which Material Symbol each
 * category wants; this is the one place that turns that intent into a drawable,
 * so a change of icon set is a change to this file and nothing else.
 */
object ZakaIcons {
    val Expenses: ImageVector = stroked("Expenses", "M4 6h16M4 12h16M4 18h10")
    val Add: ImageVector = Icons.Filled.Add
    val Budget: ImageVector = stroked("Budget", "M12 4a8 8 0 1 0 0 16a8 8 0 1 0 0 -16M12 4v8l5.5 5.5")
    val Insights: ImageVector = stroked("Insights", "M5 20V10M12 20V4M19 20v-7")
    val Cards: ImageVector = stroked("Cards", "M6 6h12a3 3 0 0 1 3 3v7a3 3 0 0 1 -3 3H6a3 3 0 0 1 -3 -3V9a3 3 0 0 1 3 -3zM3 10h18")
    val Edit: ImageVector = stroked("Edit", "M4 20h4L19 9l-4 -4L4 16z")
    val Brightness: ImageVector = stroked("Brightness", "M12 3v3M12 18v3M3 12h3M18 12h3M12 8a4 4 0 1 0 0 8a4 4 0 1 0 0 -8")
    val Back: ImageVector = stroked("Back", "M15 5l-7 7l7 7")

    val Delete: ImageVector = Icons.Filled.Delete
    val Export: ImageVector = Icons.Filled.FileDownload
    val Scan: ImageVector = Icons.Filled.PhotoCamera
    val Close: ImageVector = Icons.Filled.Close
    val Save: ImageVector = Icons.Filled.Check
    val Previous: ImageVector = Icons.Filled.ChevronLeft
    val Next: ImageVector = Icons.Filled.ChevronRight

    fun of(category: ExpenseCategory): ImageVector = when (category) {
        ExpenseCategory.TAKEAWAYS -> Icons.Filled.TakeoutDining
        ExpenseCategory.GROCERIES -> Icons.Filled.ShoppingBasket
        ExpenseCategory.TRANSPORT -> Icons.Filled.DirectionsCar
        ExpenseCategory.RENT -> Icons.Filled.Home
        ExpenseCategory.UTILITIES -> Icons.Filled.Bolt
        ExpenseCategory.HEALTH -> Icons.Filled.MedicalServices
        ExpenseCategory.GYM -> Icons.Filled.FitnessCenter
        ExpenseCategory.WIFI -> Icons.Filled.Wifi
        ExpenseCategory.SUBSCRIPTIONS -> Icons.Filled.Autorenew
        ExpenseCategory.SHOPPING -> Icons.Filled.ShoppingBag
        ExpenseCategory.ACCOUNTS -> Icons.Filled.CreditCard
        ExpenseCategory.CASH -> Icons.Filled.Payments
        ExpenseCategory.TRAVELLING -> Icons.Filled.Flight
        ExpenseCategory.DATES -> Icons.Filled.Favorite
        ExpenseCategory.AIRTIME -> Icons.Filled.CellTower
        ExpenseCategory.EDUCATION -> Icons.Filled.School
        ExpenseCategory.PERSONAL_CARE -> Icons.Filled.Spa
        ExpenseCategory.OTHERS -> Icons.Filled.GridView
    }

    /**
     * The redesign's line icons: 24-unit paths, drawn as 2-unit round
     * strokes, so the tab bar matches the concept stroke for stroke. Tinted
     * like any other icon.
     */
    private fun stroked(name: String, pathData: String): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).addPath(
            pathData = addPathNodes(pathData),
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ).build()
}

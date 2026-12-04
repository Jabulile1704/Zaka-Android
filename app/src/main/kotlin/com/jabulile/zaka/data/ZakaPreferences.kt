package com.jabulile.zaka.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Which way the insights breakdown is drawn. */
enum class BreakdownStyle(val raw: String) {
    DONUT("donut"),
    BARS("bars"),
    ;

    companion object {
        fun stored(raw: String?): BreakdownStyle =
            entries.firstOrNull { it.raw == raw } ?: DONUT
    }
}

/**
 * The handful of choices worth remembering between launches.
 *
 * `SharedPreferences` rather than DataStore: this is one string, read once when
 * the screen opens. DataStore would add a dependency and a coroutine to the
 * reading of a single enum.
 */
class ZakaPreferences(context: Context) {
    private val preferences =
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    var breakdownStyle: BreakdownStyle
        get() = BreakdownStyle.stored(preferences.getString(KEY_BREAKDOWN_STYLE, null))
        set(value) {
            preferences.edit().putString(KEY_BREAKDOWN_STYLE, value.raw).apply()
        }

    /**
     * Whether the first-run tutorial has been got through.
     *
     * Written with `commit` rather than `apply` on purpose: it is set as the
     * tutorial closes, and a process death in the second after that would
     * otherwise show the whole thing again to someone who has just finished
     * it. One synchronous write, once in the life of an install.
     */
    var tutorialSeen: Boolean
        get() = preferences.getBoolean(KEY_TUTORIAL_SEEN, false)
        set(value) {
            preferences.edit().putBoolean(KEY_TUTORIAL_SEEN, value).commit()
        }

    /**
     * What comes in each month, or zero when it has not been said.
     *
     * Kept as text rather than a float: `SharedPreferences` has no double, and
     * rounding somebody's salary to the nearest float is the kind of detail
     * that produces a headline figure one rand out and no way to explain it.
     */
    var monthlyIncome: Double
        get() = income.value
        set(value) {
            preferences.edit().putString(KEY_MONTHLY_INCOME, value.toString()).apply()
            income.value = value
        }

    private val income = MutableStateFlow(
        preferences.getString(KEY_MONTHLY_INCOME, null)?.toDoubleOrNull() ?: 0.0,
    )

    /**
     * The income as a flow, because two screens now show it.
     *
     * Budget owns the figure and Expenses draws a bar against it. Having each
     * read [monthlyIncome] when its own flow happened to restart meant setting
     * an income on one tab and finding the other still showing the old one.
     * One flow, held for the life of the process, so both see the same number
     * the moment it changes.
     */
    val monthlyIncomeFlow: StateFlow<Double> = income.asStateFlow()

    /**
     * Whether Zaka asks for a fingerprint, face or the phone's screen lock
     * before showing anything. Off until the person turns it on.
     */
    var appLockEnabled: Boolean
        get() = preferences.getBoolean(KEY_APP_LOCK, false)
        set(value) {
            preferences.edit().putBoolean(KEY_APP_LOCK, value).commit()
        }

    private companion object {
        const val FILE_NAME = "zaka"
        const val KEY_BREAKDOWN_STYLE = "insights.breakdown.style"
        const val KEY_TUTORIAL_SEEN = "tutorial.seen"
        const val KEY_MONTHLY_INCOME = "budget.income"
        const val KEY_APP_LOCK = "security.app_lock"
    }
}

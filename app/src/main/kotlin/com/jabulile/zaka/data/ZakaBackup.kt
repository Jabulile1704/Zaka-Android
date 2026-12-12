package com.jabulile.zaka.data

import com.jabulile.zaka.core.CardTint
import com.jabulile.zaka.core.ExpenseCategory
import com.jabulile.zaka.core.Money
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Everything a backup holds: every row of every table, and the income. */
data class BackupSnapshot(
    val expenses: List<ExpenseEntity>,
    val cards: List<LoyaltyCardEntity>,
    val budgets: List<BudgetEntity>,
    val monthlyIncome: Double,
    val customCategories: List<CustomCategoryEntity> = emptyList(),
)

/** A file that is not a Zaka backup, or one written by a newer Zaka. */
class BackupFormatException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * The backup file: plain JSON the person saves wherever they like.
 *
 * Zaka has no network, so a backup is a file and not an account. JSON rather
 * than a copy of the SQLite file: a database copy is tied to one schema
 * version and to Room's own bookkeeping tables, where this can be read back by
 * any later version, and checked row by row before anything is replaced.
 *
 * Stored values are written as they are held (categories and symbologies as
 * their raw strings), for the same reason the database stores them that way.
 */
object ZakaBackup {
    const val FORMAT = 1
    private const val APP = "zaka"

    fun encode(snapshot: BackupSnapshot, exportedAtEpochMillis: Long): String =
        JSONObject()
            .put("app", APP)
            .put("format", FORMAT)
            .put("exportedAt", exportedAtEpochMillis)
            .put("monthlyIncome", snapshot.monthlyIncome)
            .put(
                "expenses",
                JSONArray(
                    snapshot.expenses.map {
                        JSONObject()
                            .put("id", it.id)
                            .put("amount", it.amount)
                            .put("category", it.categoryRaw)
                            .put("date", it.dateEpochMillis)
                            .put("note", it.note)
                    },
                ),
            )
            .put(
                "cards",
                JSONArray(
                    snapshot.cards.map {
                        JSONObject()
                            .put("id", it.id)
                            .put("name", it.name)
                            .put("number", it.number)
                            .put("symbology", it.symbologyRaw)
                            .put("tint", it.tintHex)
                            .put("addedAt", it.addedAtEpochMillis)
                    },
                ),
            )
            .put(
                "budgets",
                JSONArray(
                    snapshot.budgets.map {
                        JSONObject()
                            .put("category", it.category)
                            .put("amount", it.amount)
                            .put("month", it.month)
                    },
                ),
            )
            .put(
                "customCategories",
                JSONArray(
                    snapshot.customCategories.map {
                        JSONObject().put("name", it.name).put("addedAt", it.addedAtEpochMillis).put("icon", it.icon)
                    },
                ),
            )
            .toString(2)

    /**
     * Reads a backup back, or throws [BackupFormatException].
     *
     * All or nothing: every row is checked here, before the caller replaces
     * a single one, so a damaged file can never leave half the data restored.
     */
    fun decode(text: String): BackupSnapshot {
        try {
            val root = JSONObject(text)
            if (root.optString("app") != APP) throw BackupFormatException("Not a Zaka backup")
            val format = root.optInt("format", -1)
            if (format < 1) throw BackupFormatException("Not a Zaka backup")
            if (format > FORMAT) throw BackupFormatException("Made by a newer version of Zaka")

            val income = root.optDouble("monthlyIncome", 0.0)
            return BackupSnapshot(
                expenses = root.getJSONArray("expenses").objects().map {
                    ExpenseEntity(
                        id = it.getLong("id"),
                        amount = it.getDouble("amount").requireAmount(),
                        categoryRaw = it.getString("category"),
                        dateEpochMillis = it.getLong("date").requireDate(),
                        note = it.optString("note", ""),
                    )
                },
                cards = root.getJSONArray("cards").objects().map {
                    LoyaltyCardEntity(
                        id = it.getLong("id"),
                        name = it.getString("name").requireText(),
                        number = it.getString("number").requireText(),
                        symbologyRaw = it.getString("symbology"),
                        tintHex = it.getString("tint").cleanTint(),
                        addedAtEpochMillis = it.getLong("addedAt").requireDate(),
                    )
                },
                budgets = root.getJSONArray("budgets").objects().map {
                    BudgetEntity(
                        category = it.getString("category"),
                        amount = it.getDouble("amount").requireAmount(),
                        // Absent in backups from before once-off budgets,
                        // where every budget was an every-month one.
                        month = it.optString("month", BudgetEntity.EVERY_MONTH).requireMonth(),
                    )
                },
                monthlyIncome = if (income.isFinite() && income in 0.0..Money.MAX) income else 0.0,
                // Absent in backups from before custom categories.
                customCategories = (root.optJSONArray("customCategories") ?: JSONArray()).objects().mapNotNull {
                    val name = ExpenseCategory.clean(it.optString("name", ""))
                    if (name.isEmpty()) {
                        null
                    } else {
                        CustomCategoryEntity(name, it.optLong("addedAt", 0L), it.optString("icon", ExpenseCategory.CUSTOM_ICON))
                    }
                },
            )
        } catch (e: JSONException) {
            throw BackupFormatException("Not a Zaka backup", e)
        }
    }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }

    /** A tint the app can draw: six hex digits, or the first palette colour. */
    private fun String.cleanTint(): String {
        val digits = trim().removePrefix("#").uppercase()
        return if (digits.length == 6 && digits.all { it in '0'..'9' || it in 'A'..'F' }) digits else CardTint.palette[0]
    }

    private fun Double.requireAmount(): Double =
        if (isFinite() && this in 0.0..Money.MAX) this else throw BackupFormatException("Bad amount")

    /** Blank for every month, or a month such as "2026-12". */
    private fun String.requireMonth(): String =
        if (isEmpty() || Regex("""\d{4}-(0[1-9]|1[0-2])""").matches(this)) this
        else throw BackupFormatException("Bad month")

    private fun String.requireText(): String =
        trim().ifEmpty { throw BackupFormatException("Empty card") }

    /** 1 Jan 1970 to 1 Jan 2100: anything outside is a damaged file. */
    private fun Long.requireDate(): Long =
        if (this in 0L..4_102_444_800_000L) this else throw BackupFormatException("Bad date")
}

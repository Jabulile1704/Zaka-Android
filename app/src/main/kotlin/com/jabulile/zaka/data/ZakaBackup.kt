package com.jabulile.zaka.data

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Everything a backup holds: every row of every table, and the income. */
data class BackupSnapshot(
    val expenses: List<ExpenseEntity>,
    val cards: List<LoyaltyCardEntity>,
    val budgets: List<BudgetEntity>,
    val monthlyIncome: Double,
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
                        JSONObject().put("category", it.category).put("amount", it.amount)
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
                        dateEpochMillis = it.getLong("date"),
                        note = it.optString("note", ""),
                    )
                },
                cards = root.getJSONArray("cards").objects().map {
                    LoyaltyCardEntity(
                        id = it.getLong("id"),
                        name = it.getString("name"),
                        number = it.getString("number"),
                        symbologyRaw = it.getString("symbology"),
                        tintHex = it.getString("tint"),
                        addedAtEpochMillis = it.getLong("addedAt"),
                    )
                },
                budgets = root.getJSONArray("budgets").objects().map {
                    BudgetEntity(
                        category = it.getString("category"),
                        amount = it.getDouble("amount").requireAmount(),
                    )
                },
                monthlyIncome = if (income.isFinite() && income >= 0.0) income else 0.0,
            )
        } catch (e: JSONException) {
            throw BackupFormatException("Not a Zaka backup", e)
        }
    }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }

    private fun Double.requireAmount(): Double =
        if (isFinite() && this >= 0.0) this else throw BackupFormatException("Bad amount")
}

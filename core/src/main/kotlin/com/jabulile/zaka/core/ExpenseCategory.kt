package com.jabulile.zaka.core

/**
 * A category an expense can have: one of the eighteen built in, or one the
 * person named themselves.
 *
 * [raw] is what the database stores, never the enum name, so renaming or
 * retiring a category cannot silently re-map rows that are already saved.
 * [iconName] is a Material Symbols token and [colorHex] an sRGB triple; both
 * are data rather than drawing, which keeps this module free of Android.
 */
class ExpenseCategory private constructor(
    val raw: String,
    val label: String,
    private val builtInIcon: String,
    val colorHex: String,
) : java.io.Serializable {
    /**
     * Which icon to draw. A built-in category's never changes; a custom one
     * shows whichever the person picked for it, looked up by name.
     */
    val iconName: String
        get() = if (isCustom) customIcons[raw] ?: CUSTOM_ICON else builtInIcon

    /** True for a category the person made, false for the eighteen built in. */
    val isCustom: Boolean get() = raw.startsWith(CUSTOM_PREFIX)

    override fun equals(other: Any?): Boolean = other is ExpenseCategory && other.raw == raw

    override fun hashCode(): Int = raw.hashCode()

    override fun toString(): String = raw

    companion object {
        private const val serialVersionUID: Long = 1L

        val TAKEAWAYS: ExpenseCategory = ExpenseCategory("takeaways", "Takeaways", "takeout_dining", "E8712A")
        val GROCERIES: ExpenseCategory = ExpenseCategory("groceries", "Groceries", "shopping_basket", "2E9E4F")
        val TRANSPORT: ExpenseCategory = ExpenseCategory("transport", "Transport", "directions_car", "2B6BE8")
        val RENT: ExpenseCategory = ExpenseCategory("rent", "Rent", "home", "8D6E4A")
        val UTILITIES: ExpenseCategory = ExpenseCategory("utilities", "Utilities", "bolt", "F2A93B")
        val HEALTH: ExpenseCategory = ExpenseCategory("health", "Health", "medical_services", "D93A36")
        val GYM: ExpenseCategory = ExpenseCategory("gym", "Gym", "fitness_center", "6F8F1E")
        val WIFI: ExpenseCategory = ExpenseCategory("wifi", "WiFi", "wifi", "2AAEC4")
        val SUBSCRIPTIONS: ExpenseCategory = ExpenseCategory("subscriptions", "Subscriptions", "autorenew", "7C4DD1")
        val SHOPPING: ExpenseCategory = ExpenseCategory("shopping", "Shopping", "shopping_bag", "D94F8A")
        val ACCOUNTS: ExpenseCategory = ExpenseCategory("accounts", "Accounts", "credit_card", "4A51C4")
        val CASH: ExpenseCategory = ExpenseCategory("cash", "Cash", "payments", "35C08A")
        val TRAVELLING: ExpenseCategory = ExpenseCategory("travelling", "Travelling", "flight", "2A9C9C")
        val DATES: ExpenseCategory = ExpenseCategory("dates", "Dates", "favorite", "B3246B")
        val AIRTIME: ExpenseCategory = ExpenseCategory("airtime", "Airtime", "cell_tower", "0E8A6B")
        val EDUCATION: ExpenseCategory = ExpenseCategory("education", "Education", "school", "4E6480")

        /**
         * Was "Haircut", which only named what some people spend this on. The
         * barber, the salon, the braids, the nails and the skincare are one kind
         * of spending and now have one name for it.
         *
         * The stored value changed with the name. Rows written before this read
         * "haircut" and are mapped below, so nothing already recorded moves to
         * Others.
         */
        val PERSONAL_CARE: ExpenseCategory = ExpenseCategory("personal_care", "Personal care", "spa", "D9A520")
        val OTHERS: ExpenseCategory = ExpenseCategory("other", "Others", "grid_view", "7A7A80")

        /** The eighteen built in, in their usual order. */
        val entries: List<ExpenseCategory> = listOf(
            TAKEAWAYS, GROCERIES, TRANSPORT, RENT, UTILITIES, HEALTH, GYM, WIFI, SUBSCRIPTIONS,
            SHOPPING, ACCOUNTS, CASH, TRAVELLING, DATES, AIRTIME, EDUCATION, PERSONAL_CARE, OTHERS,
        )

        /**
         * A person's own category is stored as `custom:` and its name, so a
         * stored row says what it is without a lookup, and nothing built in
         * can ever collide with it.
         */
        const val CUSTOM_PREFIX: String = "custom:"

        /** The icon a custom category has until the person picks one. */
        const val CUSTOM_ICON: String = "tag"

        /**
         * The icon each custom category was given, by stored value. Kept up
         * to date from the database by the app, so any expense row read from
         * anywhere draws the icon the person chose.
         */
        @Volatile
        var customIcons: Map<String, String> = emptyMap()
        const val CUSTOM_COLOR: String = "8A7A5C"

        /** The longest name a custom category may have. */
        const val MAX_NAME: Int = 24

        /** A custom category with this name, trimmed and with runs of spaces closed up. */
        fun custom(name: String): ExpenseCategory {
            val clean = clean(name)
            require(clean.isNotEmpty()) { "A category needs a name" }
            return ExpenseCategory(CUSTOM_PREFIX + clean, clean, CUSTOM_ICON, CUSTOM_COLOR)
        }

        fun clean(name: String): String = name.trim().replace(Regex("\\s+"), " ").take(MAX_NAME)

        private val byRaw: Map<String, ExpenseCategory> by lazy { entries.associateBy { it.raw } }

        /** Categories that existed once and no longer do. */
        private val retired: Map<String, ExpenseCategory> = mapOf(
            "food" to TAKEAWAYS,
            "bills" to ACCOUNTS,
            "fun" to OTHERS,
            "haircut" to PERSONAL_CARE,
        )

        /** Reads a stored value. Anything unrecognised falls back to [OTHERS]. */
        fun stored(raw: String): ExpenseCategory =
            byRaw[raw] ?: retired[raw] ?: customOrNull(raw) ?: OTHERS

        /** A stored custom category, or null when [raw] is not one. */
        fun customOrNull(raw: String): ExpenseCategory? =
            if (raw.startsWith(CUSTOM_PREFIX) && clean(raw.removePrefix(CUSTOM_PREFIX)).isNotEmpty()) {
                custom(raw.removePrefix(CUSTOM_PREFIX))
            } else {
                null
            }
    }
}

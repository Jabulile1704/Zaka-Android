package com.jabulile.zaka.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpenseCategoryTest {
    @Test
    fun `live values map to themselves`() {
        assertEquals(ExpenseCategory.TAKEAWAYS, ExpenseCategory.stored("takeaways"))
        assertEquals(ExpenseCategory.GROCERIES, ExpenseCategory.stored("groceries"))
        assertEquals(ExpenseCategory.TRANSPORT, ExpenseCategory.stored("transport"))
        assertEquals(ExpenseCategory.UTILITIES, ExpenseCategory.stored("utilities"))
        assertEquals(ExpenseCategory.OTHERS, ExpenseCategory.stored("other"))
    }

    @Test
    fun `retired values map to their replacement`() {
        assertEquals(ExpenseCategory.TAKEAWAYS, ExpenseCategory.stored("food"))
        assertEquals(ExpenseCategory.ACCOUNTS, ExpenseCategory.stored("bills"))
        assertEquals(ExpenseCategory.OTHERS, ExpenseCategory.stored("fun"))
    }

    @Test
    fun `an expense saved as a haircut is now personal care`() {
        // The rename must not quietly move a year of real rows into Others.
        assertEquals(ExpenseCategory.PERSONAL_CARE, ExpenseCategory.stored("haircut"))
        assertEquals(ExpenseCategory.PERSONAL_CARE, ExpenseCategory.stored("personal_care"))
    }

    @Test
    fun `the new categories are reachable and distinct`() {
        assertEquals(ExpenseCategory.GYM, ExpenseCategory.stored("gym"))
        assertEquals(ExpenseCategory.EDUCATION, ExpenseCategory.stored("education"))
        assertEquals(18, ExpenseCategory.entries.size)
    }

    @Test
    fun `no category colour is shared with another`() {
        // Two categories the same colour is two slices of a donut nobody can
        // tell apart, which is the whole point of the legend failing.
        val colours = ExpenseCategory.entries.map { it.colorHex.uppercase() }
        assertEquals(ExpenseCategory.entries.size, colours.toSet().size)
    }

    @Test
    fun `an unknown value falls back rather than crashing`() {
        assertEquals(ExpenseCategory.OTHERS, ExpenseCategory.stored("nonsense"))
        assertEquals(ExpenseCategory.OTHERS, ExpenseCategory.stored(""))
    }

    @Test
    fun `every category has a label, an icon, a colour and a distinct raw value`() {
        val raws = ExpenseCategory.entries.map { it.raw }.toSet()
        assertEquals(ExpenseCategory.entries.size, raws.size)
        for (category in ExpenseCategory.entries) {
            assertTrue(category.label.isNotEmpty())
            assertTrue(category.iconName.isNotEmpty())
            assertTrue(
                "${category.raw} needs a six-digit sRGB colour",
                category.colorHex.length == 6 && category.colorHex.all { it.isDigit() || it in 'A'..'F' },
            )
        }
    }

    @Test
    fun `a custom category is stored as its name and read back as itself`() {
        val petrol = ExpenseCategory.custom("  Petrol  ")
        assertEquals("custom:Petrol", petrol.raw)
        assertEquals("Petrol", petrol.label)
        assertEquals(petrol, ExpenseCategory.stored("custom:Petrol"))
        assertEquals(true, petrol.isCustom)
        assertEquals(false, ExpenseCategory.GROCERIES.isCustom)
    }

    @Test
    fun `an empty custom name falls back to Others`() {
        assertEquals(ExpenseCategory.OTHERS, ExpenseCategory.stored("custom:   "))
    }
}

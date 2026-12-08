package com.jabulile.zaka.ui.cards

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.jabulile.zaka.core.BarcodeSymbology
import com.jabulile.zaka.core.Scanned
import com.jabulile.zaka.ui.theme.ZakaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The check between reading a code and filling it in. Nothing reaches the
 * card form until the person has seen the number and chosen to use it.
 */
@RunWith(RobolectricTestRunner::class)
class ConfirmScanTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the number and its kind are shown before anything is used`() {
        compose.setContent {
            ZakaTheme {
                ConfirmScan(
                    scanned = Scanned("6001087001618", BarcodeSymbology.EAN13, "EAN-13"),
                    onUse = {},
                    onAgain = {},
                )
            }
        }
        compose.onNodeWithText("Is this your card number?").assertIsDisplayed()
        compose.onNodeWithText("6001087001618").assertIsDisplayed()
        compose.onNodeWithText("Read as EAN-13").assertIsDisplayed()
    }

    @Test
    fun `use hands the number on, and scan again does not`() {
        var used = 0
        var again = 0
        compose.setContent {
            ZakaTheme {
                ConfirmScan(
                    scanned = Scanned("ZAKA12345", null, "Code 39"),
                    onUse = { used++ },
                    onAgain = { again++ },
                )
            }
        }
        compose.onNodeWithText("Read as Code 39").assertIsDisplayed()
        compose.onNodeWithText("Scan again").performClick()
        assertEquals(0, used)
        assertEquals(1, again)
        compose.onNodeWithText("Use this number").performClick()
        assertEquals(1, used)
    }
}

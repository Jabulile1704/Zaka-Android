package com.jabulile.zaka.ui.cards

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.jabulile.zaka.core.BarcodeSymbology
import com.jabulile.zaka.core.Scanned
import com.jabulile.zaka.ui.theme.ZakaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The sheet between reading a code and filling it in. Nothing reaches the
 * card form until the person has seen the card and chosen to use it.
 */
@RunWith(RobolectricTestRunner::class)
class FoundSheetTest {
    @get:Rule
    val compose = createComposeRule()

    private val disChem = "6005551234984"

    @Test
    fun `a number like one of their cards is guessed as that shop`() {
        var used: String? = "untouched"
        compose.setContent {
            ZakaTheme {
                FoundSheet(
                    scanned = Scanned(disChem, BarcodeSymbology.EAN13, "EAN-13"),
                    knownCards = listOf("6005559999990" to "Dis-Chem Benefit"),
                    onUse = { used = it },
                    onAgain = {},
                )
            }
        }
        compose.onNodeWithText("We think this is a Dis-Chem Benefit card").assertIsDisplayed()
        compose.onNodeWithText("6005 5512 3498 4").assertIsDisplayed()
        compose.onNodeWithText("Use this card").performClick()
        assertEquals("Dis-Chem Benefit", used)
    }

    @Test
    fun `scan again hands nothing on, and other store clears the name`() {
        var used: String? = "untouched"
        var again = 0
        compose.setContent {
            ZakaTheme {
                FoundSheet(
                    scanned = Scanned("ZAKA12345", null, "Code 39"),
                    currentName = "Spar",
                    onUse = { used = it },
                    onAgain = { again++ },
                )
            }
        }
        compose.onNodeWithText("Found it").assertIsDisplayed()
        compose.onNodeWithText("Scan again").performClick()
        assertEquals(1, again)
        assertEquals("untouched", used)
        compose.onNodeWithText("Other store…").performClick()
        compose.onNodeWithText("Use this card").performClick()
        assertEquals("", used)
    }

    @Test
    fun `with no name and no guess, use leaves the name alone`() {
        var used: String? = "untouched"
        compose.setContent {
            ZakaTheme {
                FoundSheet(scanned = Scanned(disChem, BarcodeSymbology.EAN13), onUse = { used = it }, onAgain = {})
            }
        }
        compose.onNodeWithText("Use this card").performClick()
        assertNull(used)
    }
}

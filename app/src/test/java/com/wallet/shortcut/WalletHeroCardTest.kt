package com.wallet.shortcut

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.wallet.shortcut.data.ParseSource
import com.wallet.shortcut.data.SpendingCategory
import com.wallet.shortcut.data.TransactionRecord
import com.wallet.shortcut.ui.ParsingProgress
import com.wallet.shortcut.ui.PreferencesScreen
import com.wallet.shortcut.ui.WalletExpressiveTheme
import com.wallet.shortcut.ui.WalletScreenActions
import com.wallet.shortcut.ui.WalletUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w412dp-h915dp-420dpi")
class WalletHeroCardTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val lifecycleOwner = object : LifecycleOwner {
        override val lifecycle = LifecycleRegistry.createUnsafe(this)
    }
    private var state by mutableStateOf(WalletUiState())
    private val shown = mutableListOf<TransactionRecord>()

    @Before
    fun setUp() {
        lifecycleOwner.lifecycle.currentState = Lifecycle.State.RESUMED
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) {
                WalletExpressiveTheme {
                    PreferencesScreen(
                        state = state,
                        actions = object : WalletScreenActions {
                            override fun onParsedPaymentsShown(payments: List<TransactionRecord>) {
                                shown += payments
                                state = state.copy(unseenParsedPayments = state.unseenParsedPayments - payments.toSet())
                            }
                        }
                    )
                }
            }
        }
        advance(500)
    }

    @Test
    fun parsingThenPaymentIsRevealedOnceAndTheHeroReturnsToRest() {
        state = state.copy(parsingProgress = ParsingProgress(1, 1))
        advance(500)
        composeRule.onNodeWithTag("hero_reading").assertIsDisplayed()

        // Parsing that takes longer than the minimum keeps the reading state up.
        advance(5_000)
        composeRule.onNodeWithTag("hero_reading").assertIsDisplayed()

        state = state.copy(parsingProgress = null, unseenParsedPayments = listOf(payment(1L, 24_550L)))
        advance(1_000)
        composeRule.onNodeWithTag("hero_payment_logged").assertIsDisplayed()
        composeRule.onNodeWithText("EGP 245.50", substring = true).assertIsDisplayed()
        assertTrue(shown.isEmpty())

        advance(1_000)
        assertEquals(listOf(1L), shown.map { it.id })

        advance(6_000)
        composeRule.onNodeWithTag("hero_payment_logged").assertDoesNotExist()
        composeRule.onNodeWithTag("hero_reading").assertDoesNotExist()
    }

    @Test
    fun severalPaymentsAreTotalledPerCurrency() {
        state = state.copy(unseenParsedPayments = listOf(payment(1L, 10_000L), payment(2L, 5_000L), payment(3L, 1_000L, "USD")))
        advance(2_000)
        composeRule.onNodeWithText("3 payments logged", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("EGP 150.00 + USD 10.00", substring = true).assertIsDisplayed()
    }

    @Test
    fun paymentParsedWhileTheScreenIsCoveredIsRevealedOnResume() {
        lifecycleOwner.lifecycle.currentState = Lifecycle.State.STARTED
        state = state.copy(unseenParsedPayments = listOf(payment(1L, 24_550L)))
        advance(10_000)
        composeRule.onNodeWithTag("hero_payment_logged").assertDoesNotExist()
        assertTrue(shown.isEmpty())

        lifecycleOwner.lifecycle.currentState = Lifecycle.State.RESUMED
        advance(2_000)
        composeRule.onNodeWithTag("hero_payment_logged").assertIsDisplayed()
    }

    @Test
    fun alertsThatAreNotPaymentsReturnToRestWithoutAReveal() {
        state = state.copy(parsingProgress = ParsingProgress(1, 1))
        advance(200)
        state = state.copy(parsingProgress = null)
        advance(2_500)
        composeRule.onNodeWithTag("hero_reading").assertDoesNotExist()
        composeRule.onNodeWithTag("hero_payment_logged").assertDoesNotExist()
        assertTrue(shown.isEmpty())
    }

    /** The first wait delivers pending state writes, so the whole [millis] passes after them. */
    private fun advance(millis: Long) {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(millis)
        composeRule.waitForIdle()
    }

    private fun payment(id: Long, amountMinor: Long, currency: String = "EGP") = TransactionRecord(
        id = id,
        dedupKey = "tx-$id",
        sourcePackage = "com.cib.pay",
        walletLabel = "CIB Pay",
        amountMinor = amountMinor,
        currency = currency,
        merchant = "Carrefour Maadi",
        category = SpendingCategory.GROCERIES,
        transactionTimeMs = 1_765_000_000_000L + id,
        parseSource = ParseSource.AI
    )
}

package com.jabulile.zaka

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import com.jabulile.zaka.ui.components.LocalCustomCategories
import com.jabulile.zaka.ui.components.CustomCategories
import androidx.compose.runtime.CompositionLocalProvider
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.util.Consumer
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jabulile.zaka.ui.lock.DeviceAuth
import com.jabulile.zaka.ui.lock.LockScreen
import com.jabulile.zaka.ui.settings.LockControls
import com.jabulile.zaka.ui.ZakaApp
import com.jabulile.zaka.ui.ZakaDestination
import com.jabulile.zaka.ui.onboarding.OnboardingScreen
import com.jabulile.zaka.ui.splash.SplashScreen
import com.jabulile.zaka.ui.theme.ZakaTheme

/**
 * A FragmentActivity rather than a plain ComponentActivity only because the
 * system's fingerprint and screen-lock prompt is delivered as a fragment.
 */
class MainActivity : FragmentActivity() {
    private val zaka get() = application as ZakaApplication
    private lateinit var auth: DeviceAuth

    private val lockControls = object : LockControls {
        override val enabled get() = zaka.preferences.appLockEnabled

        override fun enable(onEnabled: () -> Unit): Boolean {
            if (!auth.available()) return false
            // Confirmed once before it is turned on, so nobody turns on a
            // lock they then find they cannot get past.
            auth.authenticate(
                title = getString(R.string.lock_enable_title),
                subtitle = getString(R.string.lock_prompt_subtitle),
            ) {
                zaka.preferences.appLockEnabled = true
                onEnabled()
            }
            return true
        }

        override fun disable() {
            zaka.preferences.appLockEnabled = false
            zaka.appLock.settingChanged()
        }
    }

    override fun onStart() {
        super.onStart()
        zaka.appLock.onForeground()
    }

    override fun onStop() {
        super.onStop()
        zaka.appLock.onBackground()
    }

    private fun unlock() {
        // A screen lock removed since the lock was turned on would leave no
        // way in at all, so in that one case the lock lets the person through.
        if (!auth.available()) {
            zaka.appLock.unlock()
            return
        }
        auth.authenticate(
            title = getString(R.string.lock_prompt_title),
            subtitle = getString(R.string.lock_prompt_subtitle),
        ) { zaka.appLock.unlock() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Before super.onCreate, as the platform requires. The window splash
        // exists only to stop a white flash between the launcher and the first
        // frame; it leaves immediately and hands over to our own splash, which
        // is the one with the animation and the chime. The platform's cannot
        // carry sound.
        installSplashScreen()

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Spending, income and card barcodes stay out of the recent-apps
        // thumbnail, screenshots and screen recorders. Release builds only:
        // the debug build is what the Play screenshots are taken from.
        val debuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        if (!debuggable) {
            window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        }

        auth = DeviceAuth(this)

        setContent {
            // Which tab an outside caller asked for: the Quick Settings tile
            // or the launcher shortcut. Held in state rather than read once,
            // so a second tap while the app is already open still moves.
            var requested by remember { mutableStateOf(ZakaDestination.tabOf(intent)) }
            DisposableEffect(Unit) {
                val listener = Consumer<Intent> { requested = ZakaDestination.tabOf(it) }
                addOnNewIntentListener(listener)
                onDispose { removeOnNewIntentListener(listener) }
            }

            ZakaTheme {
                // rememberSaveable, so neither of these plays again on a
                // rotation or after process death. The splash is for a cold
                // start; the tutorial is for a first run.
                var splashDone by rememberSaveable { mutableStateOf(false) }
                var tutorialDone by rememberSaveable {
                    mutableStateOf(zaka.preferences.tutorialSeen)
                }
                val locked by zaka.appLock.locked.collectAsStateWithLifecycle()

                when {
                    !splashDone -> SplashScreen(onFinished = { splashDone = true })

                    !tutorialDone -> OnboardingScreen(
                        onFinished = {
                            zaka.preferences.tutorialSeen = true
                            tutorialDone = true
                        },
                    )

                    locked -> LockScreen(onUnlock = ::unlock)

                    else -> {
                        val custom by zaka.customCategories.observeAll()
                            .collectAsStateWithLifecycle(initialValue = emptyList())
                        val repository = zaka.customCategories
                        val categories = remember(custom) {
                            CustomCategories(
                                list = custom,
                                add = repository::add,
                                expensesUsing = repository::expensesUsing,
                                delete = repository::delete,
                            )
                        }
                        CompositionLocalProvider(LocalCustomCategories provides categories) {
                            ZakaApp(
                                expenses = zaka.expenses,
                                cards = zaka.cards,
                                budgets = zaka.budgets,
                                preferences = zaka.preferences,
                                backups = zaka.backups,
                                lock = lockControls,
                                openTab = requested,
                                onTabOpened = { requested = null },
                            )
                        }
                    }
                }
            }
        }
    }
}

package com.jabulile.zaka

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.util.Consumer
import com.jabulile.zaka.ui.ZakaApp
import com.jabulile.zaka.ui.ZakaDestination
import com.jabulile.zaka.ui.onboarding.OnboardingScreen
import com.jabulile.zaka.ui.splash.SplashScreen
import com.jabulile.zaka.ui.theme.ZakaTheme

class MainActivity : ComponentActivity() {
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

        val zaka = application as ZakaApplication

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

                when {
                    !splashDone -> SplashScreen(onFinished = { splashDone = true })

                    !tutorialDone -> OnboardingScreen(
                        onFinished = {
                            zaka.preferences.tutorialSeen = true
                            tutorialDone = true
                        },
                    )

                    else -> ZakaApp(
                        expenses = zaka.expenses,
                        cards = zaka.cards,
                        budgets = zaka.budgets,
                        preferences = zaka.preferences,
                        openTab = requested,
                        onTabOpened = { requested = null },
                    )
                }
            }
        }
    }
}

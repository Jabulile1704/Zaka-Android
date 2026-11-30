package com.jabulile.zaka.ui.cards

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.provider.Settings
import java.util.function.Consumer
import com.jabulile.zaka.R

/**
 * Getting the cards within reach, without the power button.
 *
 * Android will not hand a double press of the power button to an app: it is a
 * system gesture wired to the camera, and `KEYCODE_POWER` is never delivered
 * to an application. What the platform *does* offer is a way to ask the user,
 * properly, to put a tile in their Quick Settings — and on the phones that
 * allow the side key to be remapped, a way to send them to the screen where
 * they can do it themselves.
 */
object CardsQuickAccess {

    /**
     * Whether the system can be asked to add the tile.
     *
     * Android 13 added a real request: the system shows its own dialog, the
     * user says yes or no, and the tile appears. Before that there was no API
     * at all and the only honest thing to offer is instructions.
     */
    val canRequestTile: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    /**
     * Asks the system to add the Cards tile. The dialog is the system's, not
     * ours, and the user can refuse — which is the point of it.
     */
    fun requestTile(context: Context, onResult: (Boolean) -> Unit) {
        if (!canRequestTile) {
            onResult(false)
            return
        }
        val manager = context.getSystemService(StatusBarManager::class.java)
        if (manager == null) {
            onResult(false)
            return
        }
        runCatching {
            manager.requestAddTileService(
                ComponentName(context, CardsTileService::class.java),
                context.getString(R.string.tile_cards),
                Icon.createWithResource(context, R.drawable.ic_shortcut_cards),
                context.mainExecutor,
                Consumer { result ->
                    onResult(
                        result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ||
                            result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED,
                    )
                },
            )
        }.onFailure { onResult(false) }
    }

    /**
     * Whether this phone is one where the side key can be pointed at an app.
     *
     * Samsung allows it — Settings, Advanced features, Side button, Double
     * press, Open app — and Samsung is most of the South African market. On a
     * Pixel the double press is the camera and cannot be reassigned, so there
     * is nothing to send those users to and we do not pretend otherwise.
     */
    val sideKeyIsRemappable: Boolean
        get() = Build.MANUFACTURER.equals("samsung", ignoreCase = true)

    /**
     * Opens the phone's settings so the side key can be pointed at Zaka.
     *
     * Deliberately the root of Settings rather than a guess at Samsung's own
     * activity name: that component is not public API, it has moved between
     * One UI versions, and an intent that resolves to nothing would leave the
     * button doing visibly nothing. The step-by-step path is on screen beside
     * this, which is the part that actually gets someone there.
     */
    fun openSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }
}

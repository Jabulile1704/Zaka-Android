package com.jabulile.zaka.ui.cards

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.jabulile.zaka.ui.ZakaDestination
import com.jabulile.zaka.ui.ZakaTab

/**
 * A Quick Settings tile that opens Zaka on the Cards tab.
 *
 * This is the nearest Android allows to the thing people actually want,
 * which is a loyalty card on screen before the cashier has finished
 * scanning. A double press of the power button cannot be claimed: it is a
 * system gesture wired to the camera, and `KEYCODE_POWER` is never delivered
 * to an application. The shade, though, is one swipe from anywhere including
 * the lock screen, and a tile in it is one tap.
 *
 * The user has to drag the tile into their shade once. There is no way to put
 * it there for them, and an app that could would be a worse thing to have
 * installed.
 */
class CardsTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val intent = ZakaDestination.intent(this, ZakaTab.CARDS)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // From Android 14 the tile must hand over a PendingIntent; the
            // older call throws.
            startActivityAndCollapse(
                PendingIntent.getActivity(
                    this,
                    0,
                    intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
        } else {
            // Lint flags this as deprecated, and it is — but the replacement
            // only exists from Android 14 and this app supports 26. There is
            // no other way to open an activity from a tile below 34.
            @Suppress("DEPRECATION")
            @SuppressLint("StartActivityAndCollapseDeprecated")
            startActivityAndCollapse(intent)
        }
    }
}

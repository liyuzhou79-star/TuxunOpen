package com.tuxunopen.android

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.tuxunopen.android.data.SharedIntentActionView
import com.tuxunopen.android.data.SharedIntentFlagNewTask
import com.tuxunopen.android.data.SharedPendingFlagImmutable
import com.tuxunopen.android.data.SharedPendingFlagUpdateCurrent
import com.tuxunopen.android.data.SharedSdkInt
import com.tuxunopen.android.data.WidgetSnapshotStore
import com.tuxunopen.android.data.intentEntry
import com.tuxunopen.android.data.loadWidgetSnapshotStoreEntry
import com.tuxunopen.android.data.tileSubtitleText

/**
 * Quick-settings tile (qs-tile, v10.525.0): pull
 * the shade down and see how many in-store
 * updates are waiting, tap to land on the
 * updates page through the same "updates"
 * shortcut target the widget title and the
 * update notification already use.
 *
 * Renders only the persisted widget snapshot
 * (local catalog, never the network), so the
 * number is the same updateCount the desktop
 * widget headline shows: ignored updates and
 * external-source updates stay out of it. No
 * snapshot yet says so instead of claiming
 * everything is current.
 */
class StoreTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        val tile = qsTile ?: return
        val snapshot = try {
            WidgetSnapshotStore
                .loadWidgetSnapshotStoreEntry(this)
        } catch (_: Exception) {
            null
        }
        val updateCount = snapshot?.updateCount ?: 0
        val subtitle = tileSubtitleText(
            updateCount,
            snapshot?.installedCount ?: 0,
            snapshot?.catalogCount ?: 0,
        )
        tile.label = "TuxunOpen 更新"
        tile.subtitle = subtitle
        tile.contentDescription =
            "TuxunOpen 更新，" + subtitle
        tile.state = if (updateCount > 0) {
            Tile.STATE_ACTIVE
        } else {
            Tile.STATE_INACTIVE
        }
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        if (isLocked) {
            unlockAndRun { openUpdates() }
        } else {
            openUpdates()
        }
    }

    @Suppress("DEPRECATION")
    private fun openUpdates() {
        val intent = intentEntry(
            this, MainActivity::class.java,
        ).apply {
            action = SharedIntentActionView
            putExtra(MainActivity.EXTRA_SHORTCUT, "updates")
            flags = SharedIntentFlagNewTask or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        try {
            if (SharedSdkInt >=
                Build.VERSION_CODES.UPSIDE_DOWN_CAKE
            ) {
                startActivityAndCollapse(
                    PendingIntent.getActivity(
                        this, 21, intent,
                        SharedPendingFlagUpdateCurrent or
                            SharedPendingFlagImmutable,
                    )
                )
            } else {
                startActivityAndCollapse(intent)
            }
        } catch (_: Exception) {
            // The shade stays as it is; opening
            // the store by hand still works.
        }
    }
}

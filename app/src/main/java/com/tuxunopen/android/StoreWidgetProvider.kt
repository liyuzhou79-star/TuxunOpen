package com.tuxunopen.android

import com.tuxunopen.android.data.currentWidgetDataProviderEntry
import com.tuxunopen.android.data.loadWidgetSnapshotStoreEntry
import com.tuxunopen.android.data.refreshAndStoreWidgetDataProviderEntry

import com.tuxunopen.android.data.formatDateTimeEntry
import com.tuxunopen.android.data.intentEntry

import com.tuxunopen.android.data.SharedIntentActionView
import com.tuxunopen.android.data.SharedIntentFlagNewTask
import com.tuxunopen.android.data.SharedPendingFlagUpdateCurrent
import com.tuxunopen.android.data.SharedPendingFlagImmutable
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.tuxunopen.android.data.WidgetDataProvider
import com.tuxunopen.android.data.WidgetSnapshotStore
import com.tuxunopen.android.data.WidgetSnapshot
import com.tuxunopen.android.data.takeEntry
import com.tuxunopen.android.data.joinEntry
import com.tuxunopen.android.data.isEmptyEntry
import com.tuxunopen.android.data.forEachEntry
import com.tuxunopen.android.data.applyEntry
import com.tuxunopen.android.data.mutableListOfEntry

/**
 * Home-screen widget (v1.8.0): update count + recommendations.
 *
 * Renders only the persisted [WidgetSnapshot] (rebuilt from the
 * local catalog, never the network, so a widget refresh costs
 * no traffic). Tapping the body opens the updates tab, tapping
 * the recommendation line opens recommendations, and the
 * refresh button rebuilds the snapshot on the spot. Numbers
 * carry their generation time so staleness stays visible.
 */
class StoreWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray,
    ) {
        // Perf/ANR (v10.24.0): current() rebuilds
        // from the whole local catalog when the
        // stored snapshot is stale, and that ran
        // on the broadcast main thread. Render
        // the stored snapshot (or the empty one)
        // immediately, then rebuild off-thread
        // and re-render. Same numbers and stamp;
        // the stale stamp stays visible until
        // the fresh snapshot lands.
        val stored = try {
            WidgetSnapshotStore.loadWidgetSnapshotStoreEntry(context)
        } catch (_: Exception) {
            null
        }
        val snapshot = stored ?: WidgetSnapshot.emptyWidgetSnapshotEntry()
        // Fail-safe (v10.6.0): the same views were
        // rebuilt per widget id, and one bad id
        // aborted the rest; build once and guard
        // each id on its own.
        val views = buildViews(context, snapshot)
        ids.forEachEntry { id ->
            try {
                manager.updateAppWidget(id, views)
            } catch (_: Exception) {
                // One stale widget id must not
                // starve the others.
            }
        }
        if (stored == null || stored.isStale()) {
            val pending = goAsync()
            val appContext = context.applicationContext
            Thread {
                try {
                    rebuildAndRefresh(appContext)
                } catch (_: Exception) {
                    // Old snapshot stays on screen.
                } finally {
                    pending.finish()
                }
            }.start()
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            // v10.24.0: rebuild off the broadcast
            // main thread (whole-catalog read);
            // goAsync keeps the process alive
            // until the fresh snapshot renders.
            val pending = goAsync()
            val appContext = context.applicationContext
            Thread {
                try {
                    WidgetDataProvider
                        .refreshAndStore(appContext)
                } catch (_: Exception) {
                    // Keep showing the old snapshot;
                    // its timestamp already says
                    // how old it is.
                }
                try {
                    refreshAllStoreWidgetProviderEntry(appContext)
                } finally {
                    pending.finish()
                }
            }.start()
        }
    }

    private fun openIntent(
        context: Context,
        target: String,
        requestCode: Int,
    ): PendingIntent {
        val intent = intentEntry(context, MainActivity::class.java).applyEntry {
            action = SharedIntentActionView
            putExtra(MainActivity.EXTRA_SHORTCUT, target)
            flags = SharedIntentFlagNewTask or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context, requestCode, intent,
            SharedPendingFlagUpdateCurrent or
                SharedPendingFlagImmutable
        )
    }

    private fun buildViews(
        context: Context,
        snapshot: WidgetSnapshot,
    ): RemoteViews {
        val views = RemoteViews(
            context.packageName, R.layout.widget_store
        )
        views.setTextViewText(R.id.widget_headline, snapshot.headline)
        views.setTextViewText(
            R.id.widget_subheadline, snapshot.subHeadline
        )
        // Perf (v10.32.0): the three lines are
        // cached by snapshot identity in the
        // companion (provider instances are new
        // every broadcast); same lines, same text.
        views.setTextViewText(
            R.id.widget_lines,
            widgetLinesCached(snapshot)
        )
        val stamp = if (snapshot.generatedAtMillis > 0) {
            "更新于 ${formatDateTimeEntry(snapshot.generatedAtMillis)}" +
                if (snapshot.isStale()) "（有点旧，点刷新）" else ""
        } else {
            "点刷新生成"
        }
        views.setTextViewText(R.id.widget_stamp, stamp)
        views.setOnClickPendingIntent(
            R.id.widget_root, openIntent(context, "updates", 1)
        )
        views.setOnClickPendingIntent(
            R.id.widget_lines, openIntent(context, "recommend", 2)
        )
        val refresh = intentEntry(context, StoreWidgetProvider::class.java)
            .applyEntry { action = ACTION_REFRESH }
        views.setOnClickPendingIntent(
            R.id.widget_refresh,
            PendingIntent.getBroadcast(
                context, 3, refresh,
                SharedPendingFlagUpdateCurrent or
                    SharedPendingFlagImmutable,
            )
        )
        return views
    }

    companion object {
        // Perf (v10.32.0): lines cache, see
        // buildViews. Guarded by identity only;
        // a fresh snapshot rebuilds once.
        private var linesSnapshot: WidgetSnapshot? = null
        private var linesCache: String? = null

        private inline fun widgetLinesCached(
            snapshot: WidgetSnapshot,
        ): String {
            val cached = linesCache
            if (cached != null &&
                linesSnapshot === snapshot
            ) {
                return cached
            }
            val lines = mutableListOfEntry<String>()
            snapshot.updates.takeEntry(3)
                .forEachEntry { item ->
                    lines += "↑ ${item.name}" + "  " +
                        item.subLabel
                }
            if (lines.isEmptyEntry()) {
                snapshot.recommendations.takeEntry(3)
                    .forEachEntry { item ->
                        lines += "★ ${item.name}" + "  " +
                            item.subLabel
                    }
            }
            val built = if (lines.isEmptyEntry()) {
                "打开 TuxunOpen 看看开源应用"
            } else {
                lines.joinEntry("\n")
            }
            linesSnapshot = snapshot
            linesCache = built
            return built
        }

        private const val ACTION_REFRESH =
            "com.tuxunopen.android.WIDGET_REFRESH"

        /** Re-render every placed widget from the stored snapshot. */
        private fun refreshAll(context: Context) {
            try {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(
                    ComponentName(context, StoreWidgetProvider::class.java)
                )
                if (ids.isEmptyEntry()) return
                val snapshot = WidgetDataProvider.currentWidgetDataProviderEntry(context)
                val provider = StoreWidgetProvider()
                val views = provider.buildViews(context, snapshot)
                ids.forEachEntry { id ->
                    try {
                        manager.updateAppWidget(id, views)
                    } catch (_: Exception) {
                        // One stale widget id must
                        // not starve the others.
                    }
                }
            } catch (_: Exception) {
                // No widget placed / launcher quirk: nothing to do.
            }
        }

        /**
         * Rebuild the snapshot (local catalog only) + re-render.
         * Answers true only when a fresh snapshot was stored
         * (widget-refresh-honest, v10.484.0); on failure the old
         * snapshot stays and is re-rendered as before, and the
         * caller can say so instead of claiming success.
         * Callers that ignore the answer behave as before.
         */
        internal fun rebuildAndRefresh(context: Context): Boolean {
            var stored = false
            try {
                WidgetDataProvider.refreshAndStoreWidgetDataProviderEntry(context)
                stored = true
            } catch (_: Exception) {
                // Old snapshot stays; timestamp shows its age.
            }
            refreshAllStoreWidgetProviderEntry(context)
            return stored
        }

private fun refreshAllStoreWidgetProviderEntry(context: Context) =
refreshAll(context)
}
}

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
import android.view.View
import android.widget.RemoteViews
import com.tuxunopen.android.data.WidgetDataProvider
import com.tuxunopen.android.data.WidgetSnapshotStore
import com.tuxunopen.android.data.WidgetSnapshot
import com.tuxunopen.android.data.isEmptyEntry
import com.tuxunopen.android.data.sizeEntry
import com.tuxunopen.android.data.addEntry
import com.tuxunopen.android.data.widgetPreviewLineText
import com.tuxunopen.android.data.widgetLineTargetText
import com.tuxunopen.android.data.widgetModeHeadlineText
import com.tuxunopen.android.data.widgetModeSubText
import com.tuxunopen.android.data.widgetModeEmptyLineText
import com.tuxunopen.android.data.widgetModeRootTargetText
import com.tuxunopen.android.data.forEachEntry
import com.tuxunopen.android.data.applyEntry
import com.tuxunopen.android.data.mutableListOfEntry

/**
 * Home-screen widget (v1.8.0): update count + recommendations.
 *
 * Renders only the persisted [WidgetSnapshot] (rebuilt from the
 * local catalog, never the network, so a widget refresh costs
 * no traffic). Tapping the body opens the updates tab, tapping
 * one of the three name lines opens that app's detail page
 * (widget-line-tap, v10.524.0; the whole block used to land
 * on recommendations even when the lines named updates), and
 * the refresh button rebuilds the snapshot on the spot.
 * Numbers carry their generation time so staleness stays
 * visible.
 *
 * widget-configure (v10.536.0): each placed widget picks
 * its own mode at placement time (updates first / updates
 * only / recommendations only), stored per widget id in
 * the same prefs as the snapshot. A widget placed before
 * this version has no stored mode and keeps the old
 * updates-first look word for word. Every mode renders
 * the same snapshot, so counts never drift by mode.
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
        // widget-configure (v10.536.0): views
        // are built per widget id now, since
        // two placed widgets can show
        // different modes; one bad id still
        // must not starve the others.
        ids.forEachEntry { id ->
            try {
                manager.updateAppWidget(
                    id,
                    buildViews(
                        context, snapshot,
                        loadMode(context, id), id,
                    ),
                )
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

    override fun onDeleted(
        context: Context,
        ids: IntArray,
    ) {
        // widget-configure (v10.536.0): a
        // removed widget takes its mode
        // record with it, so the prefs do
        // not collect dead widget ids.
        try {
            val editor = context
                .getSharedPreferences(
                    MODE_PREFS, Context.MODE_PRIVATE,
                )
                .edit()
            for (id in ids) {
                editor.remove(modeKey(id))
            }
            editor.apply()
        } catch (_: Exception) {
            // A leftover mode key is inert:
            // widget ids are not reused for a
            // different placed widget.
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
        mode: String,
        widgetId: Int,
    ): RemoteViews {
        val views = RemoteViews(
            context.packageName, R.layout.widget_store
        )
        views.setTextViewText(
            R.id.widget_headline,
            widgetModeHeadlineText(
                mode, snapshot.headline,
            ),
        )
        views.setTextViewText(
            R.id.widget_subheadline,
            widgetModeSubText(
                mode, snapshot.subHeadline,
                snapshot.recommendations.sizeEntry(),
            ),
        )
        // widget-line-tap (v10.524.0): the
        // three lines are separate views so
        // each name opens its own detail page
        // through the pinned app:<id> landing,
        // the same rows the in-store widget
        // preview already taps through. Text
        // comes from the shared
        // widgetPreviewLineText, so desktop
        // and preview never drift apart.
        // Updates first, top three; no lines
        // at all keeps the old invitation
        // line landing on recommendations.
        val lines =
            mutableListOfEntry<Pair<String, String>>()
        if (mode != MODE_RECOMMEND_ONLY &&
            snapshot.updates.sizeEntry() > 0
        ) {
            for (item in snapshot.updates) {
                if (lines.sizeEntry() >= 3) break
                lines.addEntry(
                    widgetPreviewLineText(
                        true, item.name, item.subLabel,
                    ) to widgetLineTargetText(
                        item.appId, "updates",
                    )
                )
            }
        } else if (mode != MODE_UPDATES_ONLY) {
            for (item in snapshot.recommendations) {
                if (lines.sizeEntry() >= 3) break
                lines.addEntry(
                    widgetPreviewLineText(
                        false, item.name, item.subLabel,
                    ) to widgetLineTargetText(
                        item.appId, "recommend",
                    )
                )
            }
        }
        if (lines.sizeEntry() == 0) {
            lines.addEntry(
                widgetModeEmptyLineText(mode) to
                    widgetModeRootTargetText(mode)
            )
        }
        val lineIds = intArrayOf(
            R.id.widget_line_1,
            R.id.widget_line_2,
            R.id.widget_line_3,
        )
        for (index in 0..2) {
            if (index < lines.sizeEntry()) {
                views.setTextViewText(
                    lineIds[index], lines[index].first,
                )
                views.setViewVisibility(
                    lineIds[index], View.VISIBLE,
                )
                // One request code per line
                // and per widget (widget-
                // configure, v10.536.0):
                // PendingIntent equality ignores
                // extras, so a shared code would
                // point every line of every
                // placed widget at the same app;
                // UPDATE_CURRENT then swaps in
                // the fresh snapshot's target.
                views.setOnClickPendingIntent(
                    lineIds[index],
                    openIntent(
                        context, lines[index].second,
                        widgetId * 16 + 11 + index,
                    ),
                )
            } else {
                views.setViewVisibility(
                    lineIds[index], View.GONE,
                )
            }
        }
        val stamp = if (snapshot.generatedAtMillis > 0) {
            "更新于 ${formatDateTimeEntry(snapshot.generatedAtMillis)}" +
                if (snapshot.isStale()) "（有点旧，点刷新）" else ""
        } else {
            "点刷新生成"
        }
        views.setTextViewText(R.id.widget_stamp, stamp)
        views.setOnClickPendingIntent(
            R.id.widget_root,
            openIntent(
                context,
                widgetModeRootTargetText(mode),
                widgetId * 16 + 1,
            ),
        )
        val refresh = intentEntry(context, StoreWidgetProvider::class.java)
            .applyEntry { action = ACTION_REFRESH }
        views.setOnClickPendingIntent(
            R.id.widget_refresh,
            PendingIntent.getBroadcast(
                context, widgetId * 16 + 3, refresh,
                SharedPendingFlagUpdateCurrent or
                    SharedPendingFlagImmutable,
            )
        )
        return views
    }

    companion object {
        private const val ACTION_REFRESH =
            "com.tuxunopen.android.WIDGET_REFRESH"

        // widget-configure (v10.536.0):
        // the three modes a placed widget
        // can pick. The strings are the
        // stored values and the keys the
        // V20Data widgetMode* wording
        // switches on; anything unknown
        // reads as updates-first, the old
        // look.
        const val MODE_UPDATES_FIRST =
            "updates_first"
        const val MODE_UPDATES_ONLY =
            "updates_only"
        const val MODE_RECOMMEND_ONLY =
            "recommend_only"
        private const val MODE_PREFS =
            "tuxunopen-widget"

        private fun modeKey(widgetId: Int): String {
            return "mode_" + widgetId.toString()
        }

        /** This widget's picked mode, or the old default. */
        internal fun loadMode(
            context: Context,
            widgetId: Int,
        ): String {
            val raw = try {
                context.getSharedPreferences(
                    MODE_PREFS, Context.MODE_PRIVATE,
                ).getString(modeKey(widgetId), null)
            } catch (_: Exception) {
                null
            }
            return when (raw) {
                MODE_UPDATES_ONLY -> MODE_UPDATES_ONLY
                MODE_RECOMMEND_ONLY ->
                    MODE_RECOMMEND_ONLY
                else -> MODE_UPDATES_FIRST
            }
        }

        /** Store this widget's picked mode on this phone only. */
        internal fun saveMode(
            context: Context,
            widgetId: Int,
            mode: String,
        ) {
            try {
                context.getSharedPreferences(
                    MODE_PREFS, Context.MODE_PRIVATE,
                ).edit()
                    .putString(modeKey(widgetId), mode)
                    .apply()
            } catch (_: Exception) {
                // The widget still renders in
                // the picked mode this once via
                // renderOne; a failed store only
                // loses the pick on refresh.
            }
        }

        /**
         * Re-render one placed widget in its
         * stored mode right away, so the
         * configure page's pick is what the
         * home screen shows when it closes.
         */
        internal fun renderOne(
            context: Context,
            widgetId: Int,
        ) {
            try {
                val snapshot = WidgetSnapshotStore
                    .loadWidgetSnapshotStoreEntry(context)
                    ?: WidgetSnapshot
                        .emptyWidgetSnapshotEntry()
                val views = StoreWidgetProvider()
                    .buildViews(
                        context, snapshot,
                        loadMode(context, widgetId),
                        widgetId,
                    )
                AppWidgetManager.getInstance(context)
                    .updateAppWidget(widgetId, views)
            } catch (_: Exception) {
                // The system still places the
                // widget; the next update pass
                // renders it in its mode.
            }
        }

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
                ids.forEachEntry { id ->
                    try {
                        manager.updateAppWidget(
                            id,
                            provider.buildViews(
                                context, snapshot,
                                loadMode(context, id), id,
                            ),
                        )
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

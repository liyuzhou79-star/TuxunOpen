package com.tuxunopen.android

import android.os.Handler
import android.os.Looper
import android.service.dreams.DreamService
import android.view.View
import android.widget.TextView
import com.tuxunopen.android.data.WidgetSnapshot
import com.tuxunopen.android.data.WidgetSnapshotStore
import com.tuxunopen.android.data.formatDateTimeEntry
import com.tuxunopen.android.data.loadWidgetSnapshotStoreEntry
import com.tuxunopen.android.data.widgetPreviewLineText

/**
 * System screensaver (dream-screensaver,
 * v10.554.0): while the phone charges or sits
 * in a dock, the system screensaver list can
 * now offer "TuxunOpen 更新与推荐" — the same
 * waiting-update headline and name lines the
 * home-screen widget shows, on a plain black
 * full screen.
 *
 * Renders only the persisted widget snapshot
 * (local catalog, never the network), so the
 * numbers are the widget's own: ignored and
 * external-source updates stay out of the
 * headline count, and the generation stamp
 * stays visible so staleness is honest. No
 * snapshot yet says to open the store instead
 * of claiming everything is current.
 *
 * Non-interactive: any touch leaves the
 * screensaver, the system default. When both
 * updates and recommendations exist the name
 * list alternates between them every 15
 * seconds, shifting a little each turn so
 * the same pixels do not burn in. The timer
 * stops with the dream; nothing runs in the
 * background afterwards.
 */
class StoreDreamService : DreamService() {

    private val handler = Handler(Looper.getMainLooper())
    private var showRecommendations = false
    private var turn = 0

    private val ticker = object : Runnable {
        override fun run() {
            turn++
            showRecommendations = !showRecommendations
            render()
            handler.postDelayed(this, TURN_MILLIS)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true
        setContentView(R.layout.dream_store)
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        turn = 0
        showRecommendations = false
        render()
        handler.removeCallbacks(ticker)
        handler.postDelayed(ticker, TURN_MILLIS)
    }

    override fun onDreamingStopped() {
        handler.removeCallbacks(ticker)
        super.onDreamingStopped()
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(ticker)
        super.onDetachedFromWindow()
    }

    private fun render() {
        val snapshot = try {
            WidgetSnapshotStore
                .loadWidgetSnapshotStoreEntry(this)
        } catch (_: Exception) {
            null
        }
        val headline = findViewById<TextView>(
            R.id.dream_headline
        ) ?: return
        val sub = findViewById<TextView>(
            R.id.dream_subheadline
        )
        val section = findViewById<TextView>(
            R.id.dream_section
        )
        val stamp = findViewById<TextView>(
            R.id.dream_stamp
        )
        val content = findViewById<View>(
            R.id.dream_content
        )
        // Burn-in guard: nudge the whole block
        // up, centre, down across turns.
        val density = resources.displayMetrics.density
        val shiftDp = when (turn % 3) {
            1 -> -24f
            2 -> 24f
            else -> 0f
        }
        content?.translationY = shiftDp * density

        val lines = dreamLines(snapshot)
        if (snapshot == null ||
            (snapshot.catalogCount <= 0 &&
                lines.isEmpty())
        ) {
            // Never built yet: invite, do not
            // invent an update count.
            headline.text = "TuxunOpen"
            sub?.text = "打开 TuxunOpen 看看开源应用"
            section?.visibility = View.GONE
            stamp?.visibility = View.GONE
            setLines(emptyList())
            return
        }
        headline.text = snapshot.headline
        sub?.text = snapshot.subHeadline
        if (lines.isEmpty()) {
            section?.visibility = View.GONE
        } else {
            section?.visibility = View.VISIBLE
            section?.text = if (dreamShowsUpdates(snapshot)) {
                "有新版"
            } else {
                "为你推荐"
            }
        }
        setLines(lines)
        if (snapshot.generatedAtMillis > 0) {
            stamp?.visibility = View.VISIBLE
            stamp?.text = "更新于 " +
                formatDateTimeEntry(
                    snapshot.generatedAtMillis
                )
        } else {
            stamp?.visibility = View.GONE
        }
    }

    private fun dreamShowsUpdates(
        snapshot: WidgetSnapshot?,
    ): Boolean {
        if (snapshot == null) return false
        val hasUpdates = snapshot.updates.isNotEmpty()
        val hasRecommendations =
            snapshot.recommendations.isNotEmpty()
        // Alternate only when both pages have
        // something to show; a single kind
        // stays on screen.
        return hasUpdates &&
            (!hasRecommendations || !showRecommendations)
    }

    private fun dreamLines(
        snapshot: WidgetSnapshot?,
    ): List<String> {
        if (snapshot == null) return emptyList()
        val lines = mutableListOf<String>()
        if (dreamShowsUpdates(snapshot)) {
            for (item in snapshot.updates) {
                if (lines.size >= MAX_LINES) break
                lines.add(
                    widgetPreviewLineText(
                        true, item.name, item.subLabel,
                    )
                )
            }
        } else {
            for (item in snapshot.recommendations) {
                if (lines.size >= MAX_LINES) break
                lines.add(
                    widgetPreviewLineText(
                        false, item.name, item.subLabel,
                    )
                )
            }
        }
        return lines
    }

    private fun setLines(lines: List<String>) {
        val ids = intArrayOf(
            R.id.dream_line_1,
            R.id.dream_line_2,
            R.id.dream_line_3,
            R.id.dream_line_4,
            R.id.dream_line_5,
        )
        for (index in ids.indices) {
            val view = findViewById<TextView>(ids[index])
                ?: continue
            if (index < lines.size) {
                view.visibility = View.VISIBLE
                view.text = lines[index]
            } else {
                view.visibility = View.GONE
                view.text = ""
            }
        }
    }

    private companion object {
        const val TURN_MILLIS = 15_000L
        const val MAX_LINES = 5
    }
}

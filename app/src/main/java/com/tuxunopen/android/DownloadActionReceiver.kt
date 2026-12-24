package com.tuxunopen.android

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tuxunopen.android.data.Downloader

/**
 * Download progress notification actions
 * (v10.531.0): pause / resume / cancel for one
 * in-flight in-store download, triggered only
 * by this app's own pending intents (the
 * receiver is not exported). Pause and resume
 * flip the same per-download gate the queue
 * buttons use, and StoreState collects that
 * gate, so the in-app row follows at once.
 * Cancel marks the download cancelled; the
 * transfer loop aborts, deletes the partial
 * file and emits Idle exactly like cancelling
 * from the queue. The progress notice is
 * reposted immediately so its button label
 * never lags the real gate.
 */
class DownloadActionReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent?,
    ) {
        val appId = intent?.getStringExtra(
            Downloader.EXTRA_DOWNLOAD_APP_ID,
        ) ?: return
        if (appId.isEmpty() || appId.length > 200) return
        when (intent.action) {
            Downloader.ACTION_DOWNLOAD_PAUSE -> {
                Downloader.pauseOne(appId)
                Downloader.refreshProgressNotification(
                    context, appId,
                )
            }
            Downloader.ACTION_DOWNLOAD_RESUME -> {
                Downloader.resumeOne(appId)
                Downloader.refreshProgressNotification(
                    context, appId,
                )
            }
            Downloader.ACTION_DOWNLOAD_CANCEL -> {
                Downloader.cancel(appId)
            }
        }
    }
}

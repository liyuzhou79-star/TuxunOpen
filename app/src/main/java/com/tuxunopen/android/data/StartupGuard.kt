package com.tuxunopen.android.data

import android.content.Context
import java.io.File

/**
 * Startup safe mode (v10.184.0 crash diagnostic).
 *
 * The store died ~5s after entry on a real device and
 * the user could not copy any log before the process
 * was gone. First launch after an update, or the launch
 * after a crash / a launch that never reached the
 * stable mark, runs in safe mode: local catalog only,
 * no auto refresh, no icon preload, no update badge,
 * no widget rebuild. Surviving 20 seconds writes the
 * stable mark and the next launch is normal again.
 */
object StartupGuard {
    @Volatile
    var safeMode: Boolean = true
        private set

    @Volatile
    private var evaluated = false

    fun evaluate(context: Context): Boolean {
        if (evaluated) return safeMode
        evaluated = true
        safeMode = try {
            val prefs = context.getSharedPreferences(
                "startup-guard", Context.MODE_PRIVATE
            )
            val versionCode = try {
                context.packageManager
                    .getPackageInfo(context.packageName, 0)
                    .longVersionCode
            } catch (_: Throwable) {
                -1L
            }
            val lastStable = prefs.getLong("lastVersionCode", -1L)
            val pending = prefs.getLong("pendingSince", 0L)
            val crashPending = File(
                context.filesDir, "crash-pending"
            ).exists()
            val safe = versionCode != lastStable ||
                pending > 0L || crashPending
            // commit(), not apply(): a crash seconds later
            // must not lose the pending mark.
            prefs.edit()
                .putLong("pendingSince", System.currentTimeMillis())
                .putLong("pendingVersion", versionCode)
                .commit()
            safe
        } catch (_: Throwable) {
            true
        }
        return safeMode
    }

    fun markStable(context: Context) {
        try {
            val versionCode = try {
                context.packageManager
                    .getPackageInfo(context.packageName, 0)
                    .longVersionCode
            } catch (_: Throwable) {
                -1L
            }
            context.getSharedPreferences(
                "startup-guard", Context.MODE_PRIVATE
            ).edit()
                .putLong("lastVersionCode", versionCode)
                .remove("pendingSince")
                .commit()
        } catch (_: Throwable) {
        }
    }
}

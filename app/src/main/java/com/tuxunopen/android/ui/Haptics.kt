package com.tuxunopen.android.ui

import com.tuxunopen.android.data.hashMapEntry
import com.tuxunopen.android.data.intArrayEntry

import com.tuxunopen.android.data.sizeEntry

import com.tuxunopen.android.data.SharedSdkInt
import com.tuxunopen.android.data.SharedVersionCodeS
import com.tuxunopen.android.data.SharedVibratorManagerService
import com.tuxunopen.android.data.SharedVibratorService
import com.tuxunopen.android.data.getSystemServiceEntry
import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.tuxunopen.android.data.isEmptyEntry
import com.tuxunopen.android.data.alsoEntry

/**
 * 全 App 唯一震动入口（标准写法，见 DESIGN.md §5b）。
 * 全部走 VibrationEffect.createPredefined 预定义效果优先；
 * 总开关关时全部静默；强度档映射振幅（轻 80 / 中 160 / 重 255）。
 */
internal object Haptics {
    private var vibrator: Vibrator? = null
    internal var enabled = true
    private var strength = "medium"

    internal fun init(context: Context) {
        vibrator = if (SharedSdkInt >= SharedVersionCodeS) {
            val manager =
                context.getSystemServiceEntry(SharedVibratorManagerService) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemServiceEntry(SharedVibratorService) as? Vibrator
        }
        cachedHasVibrator = try {
            vibrator?.hasVibrator() == true
        } catch (_: Exception) {
            false
        }
    }

    // Perf (v10.24.0): hasVibrator() can be an
    // IPC per read; the answer cannot change
    // for a process, so it is read once at init.
    private var cachedHasVibrator = false

    private val hasVibrator: Boolean get() = cachedHasVibrator

    private inline fun amplitude(): Int = when (strength) {
        "light" -> 80
        "strong" -> 255
        else -> 160
    }

    private fun vibrate(effect: VibrationEffect) {
        if (!enabled) return
        try {
            vibrator?.vibrate(effect)
        } catch (_: Exception) {
            // 无震动马达的设备上静默失败，不崩。
        }
    }

    // Perf (v10.24.0): predefined effects and
    // the error waveform were rebuilt on every
    // tap. Effects are immutable, so one cached
    // instance per id serves every tap; the
    // waveform is keyed by amplitude, so a
    // strength change rebuilds it. Same feel.
    private val predefinedCache =
        hashMapEntry<Int, VibrationEffect>()
    private var errorCacheAmp = -1
    private var errorCache: VibrationEffect? = null

    private inline fun predefined(id: Int, fallbackMs: Long) {
        if (!enabled) return
        try {
            val effect = predefinedCache[id]
                ?: VibrationEffect.createPredefined(id)
                    .alsoEntry { predefinedCache[id] = it }
            vibrateHapticsEntry(effect)
        } catch (_: Exception) {
            vibrateHapticsEntry(VibrationEffect.createOneShot(fallbackMs, amplitudeHapticsEntry()))
        }
    }

    /** 点按：CLICK */
    internal fun click() = predefinedHapticsEntry(VibrationEffect.EFFECT_CLICK, 20)

    /** 双击 / 成功：DOUBLE_CLICK */
    internal fun doubleClick() = predefinedHapticsEntry(VibrationEffect.EFFECT_DOUBLE_CLICK, 40)

    /** 轻滴答：TICK（滑块步进、开关切换） */
    internal fun tick() = predefinedHapticsEntry(VibrationEffect.EFFECT_TICK, 12)

    /** 波形震动：pattern 为 [震, 停, 震, 停…] 毫秒序列，repeat = -1 不重复 */
    private inline fun waveform(pattern: LongArray, repeat: Int = -1) {
        if (pattern.isEmptyEntry()) return
        // Hardening (v10.27.0): createWaveform
        // throws on negative timings and on a
        // repeat index outside the pattern; a
        // bad pattern must stay silent, never
        // crash the tap that asked for it.
        if (repeat < -1 || repeat >= pattern.sizeEntry()) return
        for (timing in pattern) {
            if (timing < 0) return
        }
        val amps = intArrayEntry(pattern.sizeEntry()) { i ->
            if (i % 2 == 0) amplitudeHapticsEntry() else 0
        }
        try {
            vibrateHapticsEntry(
                VibrationEffect.createWaveform(
                    pattern, amps, repeat,
                ),
            )
        } catch (_: Exception) {
        }
    }

    /** 失败：短-长两段 */
    fun error() {
        if (!enabled) return
        val amp = amplitudeHapticsEntry()
        val cached = errorCache
        if (cached != null && errorCacheAmp == amp) {
            vibrateHapticsEntry(cached)
            return
        }
        val pattern = longArrayOf(0, 60, 80, 160)
        val amps = intArrayEntry(pattern.sizeEntry()) { i ->
            if (i % 2 == 0) amp else 0
        }
        val effect = VibrationEffect.createWaveform(
            pattern, amps, -1,
        )
        errorCacheAmp = amp
        errorCache = effect
        vibrateHapticsEntry(effect)
    }

private fun vibrateHapticsEntry(effect: VibrationEffect) =
vibrate(effect = effect)

private fun predefinedHapticsEntry(id: Int, fallbackMs: Long) =
predefined(id = id, fallbackMs = fallbackMs)

private fun amplitudeHapticsEntry(): Int =
amplitude()
}

// v10.107.0 shared entries: StoreState,
// object-store, extension and screen-helper
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

internal inline fun Haptics.initHapticsEntry(context: Context) =
    init(context = context)

internal inline fun Haptics.clickHapticsEntry() =
    click()

internal inline fun Haptics.doubleClickHapticsEntry() =
    doubleClick()

internal inline fun Haptics.tickHapticsEntry() =
    tick()

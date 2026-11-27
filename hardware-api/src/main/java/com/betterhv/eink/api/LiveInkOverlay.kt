package com.betterhv.eink.api

import android.view.View

data class IntRect(val left: Int, val top: Int, val right: Int, val bottom: Int) {
  val width: Int get() = right - left
  val height: Int get() = bottom - top
}

enum class HardwareBrushKind { FOUNTAIN_PEN, PENCIL, MARKER }

data class HardwareBrushSpec(val kind: HardwareBrushKind, val argbColor: Int, val widthPx: Int)

data class LiveInkPoint(
  val viewX: Float,
  val viewY: Float,
  val pressureScalar: Float,
  val rawWidthPx: Float?,
  val timestampMs: Long,
)

data class LiveInkBatch(val points: List<LiveInkPoint>, val isPenUp: Boolean, val configuredWidthPx: Int)

interface BrushCalibration {
  val logicalWidthLevels: IntArray
  fun actualWidthPx(kind: HardwareBrushKind, widthLevel: Int): Float
  fun normalizeSampleScalar(kind: HardwareBrushKind, rawWidthPx: Float, configuredWidthPx: Int): Float
  fun effectivePageWidth(configuredWidthPx: Int, viewportScale: Float): Float
}

fun interface LiveInkBatchListener {
  fun onBatch(batch: LiveInkBatch)
}

/** Call session operations on the main thread, where batches are also delivered. */
interface LiveInkSession : AutoCloseable {
  fun setBrush(spec: HardwareBrushSpec)
  fun setOverlayEnabled(enabled: Boolean, clearOverlay: Boolean = true)
  fun clearOverlay()
  fun recover()
  override fun close()
}

interface LiveInkOverlay {
  /** Attach on the main thread. Registration begins once the host has a nonempty layout. */
  fun attach(
    hostView: View,
    initialBrush: HardwareBrushSpec,
    initialOverlayEnabled: Boolean,
    listener: LiveInkBatchListener,
  ): LiveInkSession
}

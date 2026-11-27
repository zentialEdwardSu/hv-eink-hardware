package com.betterhv.eink.hanvon

import com.betterhv.eink.api.BrushCalibration
import com.betterhv.eink.api.HardwareBrushKind
import com.betterhv.eink.api.HardwareBrushSpec

internal class HanvonBrushCalibration(private val model: String) : BrushCalibration {
  private val logicalWidths = intArrayOf(1, 5, 10, 15, 20)

  override val logicalWidthLevels: IntArray get() = logicalWidths.copyOf()

  override fun actualWidthPx(kind: HardwareBrushKind, widthLevel: Int): Float {
    val safeLevel = widthLevel.takeIf { it in logicalWidths.indices } ?: DEFAULT_WIDTH_LEVEL
    val logical = logicalWidths[safeLevel]
    val (minimum, maximum) = widthRange(kind)
    return minimum + (maximum - minimum) * ((logical - 1f) / 19f)
  }

  override fun normalizeSampleScalar(kind: HardwareBrushKind, rawWidthPx: Float, configuredWidthPx: Int): Float =
    when (kind) {
      HardwareBrushKind.FOUNTAIN_PEN -> rawWidthPx / configuredWidthPx.coerceAtLeast(1)
      HardwareBrushKind.PENCIL, HardwareBrushKind.MARKER -> 1f
    }

  override fun effectivePageWidth(configuredWidthPx: Int, viewportScale: Float): Float {
    require(configuredWidthPx > 0)
    require(viewportScale.isFinite() && viewportScale > 0f)
    return configuredWidthPx / viewportScale
  }

  private fun widthRange(kind: HardwareBrushKind): Pair<Float, Float> {
    val family = when {
      model.startsWith("C10", ignoreCase = true) -> DeviceFamily.C10
      model.startsWith("N10Pro", ignoreCase = true) ||
        model.startsWith("M10", ignoreCase = true) -> DeviceFamily.N10_PRO_OR_M10
      else -> DeviceFamily.OTHER
    }
    return when (family) {
      DeviceFamily.C10 -> when (kind) {
        HardwareBrushKind.PENCIL -> 2f to 21f
        HardwareBrushKind.FOUNTAIN_PEN -> 2f to 21f
        HardwareBrushKind.MARKER -> 15f to 54f
      }

      DeviceFamily.N10_PRO_OR_M10 -> when (kind) {
        HardwareBrushKind.PENCIL -> 3f to 30f
        HardwareBrushKind.FOUNTAIN_PEN -> 4f to 36f
        HardwareBrushKind.MARKER -> 30f to 80f
      }

      DeviceFamily.OTHER -> when (kind) {
        HardwareBrushKind.PENCIL -> 2f to 22f
        HardwareBrushKind.FOUNTAIN_PEN -> 3f to 26f
        HardwareBrushKind.MARKER -> 21f to 60f
      }
    }
  }

  private enum class DeviceFamily { C10, N10_PRO_OR_M10, OTHER }

  companion object {
    private const val DEFAULT_WIDTH_LEVEL = 1
    const val SERVICE_COLOR_BLACK = 1
    const val SERVICE_COLOR_WHITE = 2
    const val SERVICE_COLOR_DARK_GRAY = 3
    const val SERVICE_COLOR_LIGHT_GRAY = 4

    fun servicePen(kind: HardwareBrushKind): Int = when (kind) {
      HardwareBrushKind.FOUNTAIN_PEN -> 6
      HardwareBrushKind.PENCIL, HardwareBrushKind.MARKER -> 15
    }

    fun serviceColor(spec: HardwareBrushSpec, colorHardware: Boolean): Int {
      if (colorHardware) return spec.argbColor

      val rgb = spec.argbColor and 0x00FFFFFF
      if (rgb == 0x00FFFFFF) return SERVICE_COLOR_WHITE
      if (spec.kind == HardwareBrushKind.MARKER) {
        return if (rgb == 0) SERVICE_COLOR_DARK_GRAY else SERVICE_COLOR_LIGHT_GRAY
      }
      return if (rgb == 0) SERVICE_COLOR_BLACK else SERVICE_COLOR_DARK_GRAY
    }
  }
}

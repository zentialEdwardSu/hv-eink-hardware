package com.betterhv.eink.hanvon

import com.betterhv.eink.api.HardwareBrushKind
import com.betterhv.eink.api.HardwareBrushKind.FOUNTAIN_PEN
import com.betterhv.eink.api.HardwareBrushKind.MARKER
import com.betterhv.eink.api.HardwareBrushKind.PENCIL
import com.betterhv.eink.api.HardwareBrushSpec
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class HanvonBrushCalibrationTest {
  private val calibration = HanvonBrushCalibration("N10Pro")

  @Test
  fun allLogicalLevelsInterpolateWithinEachDeviceAndBrushRange() {
    val n10ProAndM10 = listOf(4f to 36f, 3f to 30f, 30f to 80f)
    val byModel = mapOf(
      "N10Pro" to n10ProAndM10,
      "m10S" to n10ProAndM10,
      "c10 Plus" to listOf(2f to 21f, 2f to 21f, 15f to 54f),
      "other" to listOf(3f to 26f, 2f to 22f, 21f to 60f),
    )
    val logical = intArrayOf(1, 5, 10, 15, 20)
    for ((model, ranges) in byModel) {
      val device = HanvonBrushCalibration(model)
      assertArrayEquals(logical, device.logicalWidthLevels)
      for ((kind, range) in HardwareBrushKind.entries.zip(ranges)) {
        val (min, max) = range
        logical.forEachIndexed { level, width ->
          assertEquals("$model $kind $level", min + (max - min) * ((width - 1f) / 19f),
            device.actualWidthPx(kind, level), 0f)
        }
        assertEquals(device.actualWidthPx(kind, 1), device.actualWidthPx(kind, -1), 0f)
        assertEquals(device.actualWidthPx(kind, 1), device.actualWidthPx(kind, logical.size), 0f)
      }
    }
  }

  @Test
  fun servicePensAndColorArgumentsMatchTheRom() {
    assertEquals(6, HanvonBrushCalibration.servicePen(FOUNTAIN_PEN))
    assertEquals(15, HanvonBrushCalibration.servicePen(PENCIL))
    assertEquals(15, HanvonBrushCalibration.servicePen(MARKER))

    val red = 0xFFFF0000.toInt()
    val black = 0xFF000000.toInt()
    val white = 0x66FFFFFF
    val markerBlack = 0x66000000
    val markerBlue = 0x4D005FFF

    fun color(kind: HardwareBrushKind, argb: Int, isColor: Boolean = false): Int =
      HanvonBrushCalibration.serviceColor(HardwareBrushSpec(kind, argb, 10), isColor)

    assertEquals(red, color(FOUNTAIN_PEN, red, true))
    assertEquals(markerBlue, color(MARKER, markerBlue, true))
    assertEquals(1, color(FOUNTAIN_PEN, black))
    assertEquals(2, color(PENCIL, white))
    assertEquals(2, color(MARKER, white))
    assertEquals(3, color(FOUNTAIN_PEN, red))
    assertEquals(3, color(MARKER, markerBlack))
    assertEquals(4, color(MARKER, markerBlue))
  }

  @Test
  fun fountainPenKeepsUnclippedRatioAndFixedBrushesIgnoreRawWidth() {
    assertEquals(0.5f, calibration.normalizeSampleScalar(FOUNTAIN_PEN, 5.5f, 11), 0f)
    assertEquals(1.25f, calibration.normalizeSampleScalar(FOUNTAIN_PEN, 5f, 4), 0f)
    assertEquals(-1.25f, calibration.normalizeSampleScalar(FOUNTAIN_PEN, -5f, 4), 0f)
    assertEquals(0f, calibration.normalizeSampleScalar(FOUNTAIN_PEN, 0f, 20), 0f)
    assertEquals(5f, calibration.normalizeSampleScalar(FOUNTAIN_PEN, 5f, 0), 0f)
    assertTrue(calibration.normalizeSampleScalar(FOUNTAIN_PEN, Float.NaN, 11).isNaN())
    for (raw in listOf(Float.NEGATIVE_INFINITY, -1f, 0f, 99f, Float.NaN)) {
      assertEquals(1f, calibration.normalizeSampleScalar(PENCIL, raw, 11), 0f)
      assertEquals(1f, calibration.normalizeSampleScalar(MARKER, raw, 11), 0f)
    }
  }

  @Test
  fun effectiveWidthsCancelViewportScalingAndValidateInputs() {
    fun resolved(configured: Int, vendor: Float, scale: Float): Float =
      calibration.effectivePageWidth(configured, scale) *
        calibration.normalizeSampleScalar(FOUNTAIN_PEN, vendor, configured)

    assertEquals(5.5f, resolved(11, 5.5f, 1f), 0.0001f)
    assertEquals(5.5f, resolved(23, 11f, 2f), 0.0001f)
    assertThrows(IllegalArgumentException::class.java) { calibration.effectivePageWidth(0, 1f) }
    for (scale in listOf(-1f, 0f, Float.NaN, Float.POSITIVE_INFINITY)) {
      assertThrows(IllegalArgumentException::class.java) { calibration.effectivePageWidth(5, scale) }
    }
  }
}

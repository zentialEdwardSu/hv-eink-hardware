package com.betterhv.eink.hanvon

import com.betterhv.eink.api.IntRect
import org.junit.Assert.assertEquals
import org.junit.Test

class HanvonPenGeometryTest {
  @Test
  fun screenOriginsUseCaseSensitiveVendorPrefixes() {
    listOf("N10Pro", "N10Pro-2", "M10", "M10S", "C10", "C10 Plus").forEach {
      assertEquals(it, 0, HanvonPenGeometry.getScreenOrgPos(it))
    }
    listOf("", "N10", "n10pro", "m10", "c10", " C10", "Other").forEach {
      assertEquals(it, 1, HanvonPenGeometry.getScreenOrgPos(it))
    }
  }

  @Test
  fun drawingAreaCoversEveryOriginAndRotation() {
    val bounds = IntRect(17, 71, 247, 293)
    val byOrigin = listOf(
      listOf(IntRect(71, 753, 293, 983), bounds, IntRect(1707, 17, 1929, 247), IntRect(753, 1707, 983, 1929)),
      listOf(IntRect(1707, 17, 1929, 247), IntRect(753, 1707, 983, 1929), IntRect(71, 753, 293, 983), bounds),
      listOf(bounds, IntRect(1707, 17, 1929, 247), IntRect(753, 1707, 983, 1929), IntRect(71, 753, 293, 983)),
    )

    for (origin in byOrigin.indices) {
      for (rotation in 0..3) {
        assertEquals(
          "origin=$origin rotation=$rotation",
          byOrigin[origin][rotation],
          HanvonPenGeometry.getPenDrawArea(bounds, rotation, origin, 1000, 2000),
        )
      }
    }
  }

  @Test
  fun orientationCoversKnownAndFallbackOriginFamilies() {
    val byOrigin = mapOf(
      0 to listOf(11, 12, 13, 14),
      1 to listOf(7, 8, 9, 10),
      2 to listOf(3, 4, 5, 6),
      -1 to listOf(7, 8, 9, 10),
      3 to listOf(7, 8, 9, 10),
    )
    for ((origin, expected) in byOrigin) {
      for (rotation in 0..3) {
        assertEquals(expected[rotation], HanvonPenGeometry.getPenOrientation(rotation, origin))
      }
      assertEquals(0, HanvonPenGeometry.getPenOrientation(-1, origin))
      assertEquals(0, HanvonPenGeometry.getPenOrientation(4, origin))
    }
  }

  @Test
  fun pointConversionPreservesFloatOperationOrderForEveryBranch() {
    val transforms = listOf(
      0x41820000 to 0xc1720000.toInt(),
      0x421b8000 to 0x4b7fff9c,
      0x4b7fffce to 0x4b7fff85,
      0x4b7fffb7 to 0xc2170000.toInt(),
    )
    val byOrigin = listOf(listOf(3, 0, 1, 2), listOf(1, 2, 3, 0), listOf(0, 1, 2, 3))
    for (origin in byOrigin.indices) {
      for (rotation in 0..3) {
        val expected = transforms[byOrigin[origin][rotation]]
        val actual = HanvonPenGeometry.pointSysToClient(
          33.25f, 55.875f, 17, 71, rotation, origin, 16_777_217, 16_777_219,
        )
        assertEquals("x origin=$origin rotation=$rotation", expected.first, actual[0].toRawBits())
        assertEquals("y origin=$origin rotation=$rotation", expected.second, actual[1].toRawBits())
      }
    }
  }

  @Test
  fun unknownOriginsAndRotationsReturnZeroAreaAndPreserveRawPointBits() {
    val bounds = IntRect(17, 71, 247, 293)
    val zero = IntRect(0, 0, 0, 0)
    val x = -0.0f
    val y = Float.fromBits(0x7fc01234)
    for (origin in -1..3) {
      for (rotation in -1..4) {
        if (origin in 0..2 && rotation in 0..3) continue
        assertEquals(zero, HanvonPenGeometry.getPenDrawArea(bounds, rotation, origin, 1000, 2000))
        val actual = HanvonPenGeometry.pointSysToClient(x, y, 17, 71, rotation, origin, 1000, 2000)
        assertEquals(x.toRawBits(), actual[0].toRawBits())
        assertEquals(y.toRawBits(), actual[1].toRawBits())
      }
    }
  }
}

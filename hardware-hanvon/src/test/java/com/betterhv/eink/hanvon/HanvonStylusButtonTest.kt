package com.betterhv.eink.hanvon

import android.annotation.SuppressLint
import android.view.KeyEvent
import android.view.MotionEvent
import com.betterhv.eink.api.StylusSideButton.NONE
import com.betterhv.eink.api.StylusSideButton.SIDE_1
import com.betterhv.eink.api.StylusSideButton.SIDE_2
import com.betterhv.eink.api.StylusSideButton.SIDE_3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HanvonStylusButtonTest {
  @Test
  fun vendorClassificationUsesExactStatesAndToolPriority() {
    assertEquals(6, HanvonStylusFunctionKey.HANVON_FUNCTION_TOOL_TYPE)
    assertTrue(HanvonStylusFunctionKey.isPressed(2, 0x20))
    assertTrue(HanvonStylusFunctionKey.isPressed(1, 0x20))
    assertTrue(HanvonStylusFunctionKey.isPressed(6, 0x40))
    assertFalse(HanvonStylusFunctionKey.isPressed(2, 0))
    assertFalse(HanvonStylusFunctionKey.isPressed(2, 0x40))
    assertEquals(NONE, HanvonStylusFunctionKey.classify(2, 0x21))
    assertEquals(SIDE_2, HanvonStylusFunctionKey.classify(2, 0x40))
    assertEquals(SIDE_3, HanvonStylusFunctionKey.classify(2, 0x80))
    assertEquals(NONE, HanvonStylusFunctionKey.classify(2, 0x100))
  }

  @Test
  fun fingerFallbackRequiresStylusSourceAndZeroButtons() {
    assertEquals(SIDE_1, HanvonStylusFunctionKey.classify(1, 0, 0x5002))
    assertEquals(NONE, HanvonStylusFunctionKey.classify(1, 0, 0x1002))
    assertEquals(NONE, HanvonStylusFunctionKey.classify(1, 1, 0x5002))
    assertEquals(NONE, HanvonStylusFunctionKey.classify(2, 0, 0x5002))
  }

  @Test
  fun clickClassificationPrefersExplicitBitsAndCombinesTrackedAndEventState() {
    assertEquals(SIDE_2, HanvonStylusFunctionKey.classifyClickModifier(6, 0x40))
    assertEquals(SIDE_3, HanvonStylusFunctionKey.classifyClickModifier(6, 0x80))
    assertEquals(SIDE_1, HanvonStylusFunctionKey.classifyClickModifier(6, 0))
    assertEquals(SIDE_3, HanvonStylusFunctionKey.classifyClickModifier(2, 0xA0))

    val tracker = HanvonStylusButtonTracker()
    tracker.observeMotionState(MotionEvent.ACTION_BUTTON_PRESS, 2, 0, 0x80, 0x5002)
    assertEquals(SIDE_3, tracker.resolveClickModifier(6, 0x40, 0x5002))
  }

  @Test
  fun actionButtonSurvivesDownAndGestureModifierSurvivesReleaseUntilConsumed() {
    val tracker = HanvonStylusButtonTracker()
    tracker.observeMotionState(MotionEvent.ACTION_BUTTON_PRESS, 2, 0, 0x20, 0x5002)
    tracker.observeMotionState(MotionEvent.ACTION_DOWN, 2, 0, 0, 0x5002)
    assertEquals(0x20, tracker.currentButtonState)
    assertEquals(SIDE_1, tracker.resolveClickModifier(2, 0, 0x5002))

    tracker.observeMotionState(MotionEvent.ACTION_BUTTON_RELEASE, 2, 0, 0x20, 0x5002)
    tracker.observeMotionState(MotionEvent.ACTION_UP, 2, 0, 0, 0x5002)
    assertEquals(0, tracker.currentButtonState)
    assertEquals(SIDE_1, tracker.resolveClickModifier(2, 0, 0x5002))
    assertEquals(SIDE_1, tracker.consumeClickModifier())
    assertEquals(NONE, tracker.currentClickModifier())
  }

  @Test
  fun consumptionClearsOnlyActionSideButtonsAndCancellationClearsTail() {
    val tracker = HanvonStylusButtonTracker()
    tracker.observeMotionState(MotionEvent.ACTION_BUTTON_PRESS, 2, 0, 0x1E0, 0x5002)
    assertEquals(SIDE_3, tracker.consumeClickModifier())
    assertEquals(0x100, tracker.currentButtonState)
    tracker.observeMotionState(MotionEvent.ACTION_CANCEL, 2, 0, 0, 0x5002)
    assertEquals(0, tracker.currentButtonState)
  }

  @SuppressLint("InlinedApi")
  @Test
  fun mapsDedicatedStylusKeysAndDescribesRawState() {
    val tracker = HanvonStylusButtonTracker()
    assertEquals(0x20, tracker.keyCodeToMask(KeyEvent.KEYCODE_STYLUS_BUTTON_PRIMARY))
    assertEquals(0x40, tracker.keyCodeToMask(KeyEvent.KEYCODE_STYLUS_BUTTON_SECONDARY))
    assertEquals(0x80, tracker.keyCodeToMask(KeyEvent.KEYCODE_STYLUS_BUTTON_TERTIARY))
    assertEquals(0x100, tracker.keyCodeToMask(KeyEvent.KEYCODE_STYLUS_BUTTON_TAIL))
    assertEquals(0, tracker.keyCodeToMask(KeyEvent.KEYCODE_BACK))
    assertEquals("none(0x0)", tracker.describeButtons(0))
    assertEquals("side1+side3(0xa0)", tracker.describeButtons(0xA0))
    assertEquals("unknown(0x400)", tracker.describeButtons(0x400))
  }
}

package com.betterhv.eink.hanvon

import android.view.KeyEvent
import com.betterhv.eink.api.BodyKeyId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HanvonBodyKeyControllerTest {
  @Test
  fun recognizesAllRawAndRemappedBodyKeys() {
    val controller = HanvonBodyKeyController()
    for ((index, semanticCode) in listOf(519, 522, 525, 516, 524, 526, 527, 531).withIndex()) {
      assertEquals(BodyKeyId.entries[index], controller.keyId(489 + index))
      assertEquals(BodyKeyId.entries[index], controller.keyId(semanticCode))
    }
    for (code in listOf(4, 488, 497, 498)) {
      assertNull(controller.keyId(code))
    }
  }

  @Test
  fun reportsOnePressAndConsumesKeyUpAndRepeats() {
    val logs = mutableListOf<Pair<String, String>>()
    val controller = HanvonBodyKeyController { tag, message -> logs += tag to message }
    val presses = mutableListOf<BodyKeyId>()
    val onPress: (BodyKeyId) -> Unit = { presses += it }

    assertTrue(controller.dispatch(489, KeyEvent.ACTION_DOWN, 0, 42, onPress))
    assertTrue(controller.dispatch(489, KeyEvent.ACTION_DOWN, 1, 42, onPress))
    assertTrue(controller.dispatch(489, KeyEvent.ACTION_UP, 0, 42, onPress))
    assertFalse(controller.dispatch(4, KeyEvent.ACTION_DOWN, 0, 42, onPress))
    assertEquals(listOf(BodyKeyId.K1), presses)
    assertEquals(listOf("HardwareKey" to "pressed key=K1 keyCode=489 scanCode=42"), logs)
  }
}

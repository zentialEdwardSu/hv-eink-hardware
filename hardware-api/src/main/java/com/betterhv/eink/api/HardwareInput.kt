package com.betterhv.eink.api

import android.content.Context
import android.view.KeyEvent
import android.view.MotionEvent

enum class BodyKeyId(val number: Int) {
  K1(1),
  K2(2),
  K3(3),
  K4(4),
  K5(5),
  K6(6),
  K7(7),
  K8(8),
}

enum class StylusSideButton(val logName: String) {
  NONE("none"),
  SIDE_1("side1"),
  SIDE_2("side2"),
  SIDE_3("side3"),
}

interface BodyKeyController {
  fun enterNoteKeyScene(context: Context)
  fun dispatchKeyEvent(event: KeyEvent, onPress: (BodyKeyId) -> Unit): Boolean
}

interface StylusButtonTracker {
  fun observeMotion(event: MotionEvent, channel: String)
  fun observeKey(event: KeyEvent)
  fun resolveClickModifier(event: MotionEvent): StylusSideButton
  fun currentClickModifier(): StylusSideButton
  fun consumeClickModifier(): StylusSideButton
}

package com.betterhv.eink.hanvon

import android.content.Context
import android.content.Intent
import android.view.KeyEvent
import com.betterhv.eink.api.BodyKeyController
import com.betterhv.eink.api.BodyKeyId
import com.betterhv.eink.api.HardwareLogger

/** Normalizes the raw and ROM-remapped N10 Pro body-key families. */
internal class HanvonBodyKeyController(private val logger: HardwareLogger? = null) : BodyKeyController {
  override fun enterNoteKeyScene(context: Context) {
    context.sendBroadcast(Intent(ACTION_SET_KEY_SCENE).putExtra(EXTRA_KEY_SCENE, NOTE_KEY_SCENE))
    logger?.log(TAG, "requested note key scene")
  }

  override fun dispatchKeyEvent(event: KeyEvent, onPress: (BodyKeyId) -> Unit): Boolean =
    dispatch(event.keyCode, event.action, event.repeatCount, event.scanCode, onPress)

  internal fun dispatch(
    keyCode: Int,
    action: Int,
    repeatCount: Int,
    scanCode: Int,
    onPress: (BodyKeyId) -> Unit,
  ): Boolean {
    val key = keyId(keyCode) ?: return false
    if (action == KeyEvent.ACTION_DOWN && repeatCount == 0) {
      logger?.log(TAG, "pressed key=K${key.number} keyCode=$keyCode scanCode=$scanCode")
      onPress(key)
    }
    return true
  }

  internal fun keyId(keyCode: Int): BodyKeyId? = when (keyCode) {
    in 489..496 -> BodyKeyId.entries[keyCode - 489]
    else -> semanticKeys[keyCode]
  }

  private companion object {
    const val TAG = "HardwareKey"
    const val ACTION_SET_KEY_SCENE = "hanvon.intent.setcurcustomkeytype"
    const val EXTRA_KEY_SCENE = "hanvon_setcurkeytype"
    const val NOTE_KEY_SCENE = 1

    val semanticKeys = mapOf(
      519 to BodyKeyId.K1,
      522 to BodyKeyId.K2,
      525 to BodyKeyId.K3,
      516 to BodyKeyId.K4,
      524 to BodyKeyId.K5,
      526 to BodyKeyId.K6,
      527 to BodyKeyId.K7,
      531 to BodyKeyId.K8,
    )
  }
}

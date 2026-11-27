package com.betterhv.eink.hanvon

import android.os.Handler
import android.os.Looper
import android.view.View
import com.betterhv.eink.api.HardwareBrushSpec
import com.betterhv.eink.api.HardwareLogger
import com.betterhv.eink.api.IntRect
import com.betterhv.eink.api.LiveInkBatchListener
import com.betterhv.eink.api.LiveInkOverlay
import com.betterhv.eink.api.LiveInkSession

internal class HanvonLiveInkOverlay(
  private val calibration: HanvonBrushCalibration,
  private val isColorDisplay: Boolean,
  private val logger: HardwareLogger?,
) : LiveInkOverlay {
  override fun attach(
    hostView: View,
    initialBrush: HardwareBrushSpec,
    initialOverlayEnabled: Boolean,
    listener: LiveInkBatchListener,
  ): LiveInkSession {
    val handler = Handler(Looper.getMainLooper())
    val metrics = hostView.context.resources.displayMetrics
    val screenWidth = metrics.widthPixels
    val screenHeight = metrics.heightPixels

    val session = HanvonLiveInkSession(
      acquireService = { HanvonRomPenService.fromContext(hostView.context) },
      hostGeometry = { hostView.geometry() },
      screenWidth = screenWidth,
      screenHeight = screenHeight,
      calibration = calibration,
      colorHardware = isColorDisplay,
      initialBrush = initialBrush,
      initialOverlayEnabled = initialOverlayEnabled,
      listener = listener,
      post = { handler.post(it) },
      logger = logger,
    )
    val layoutListener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> session.updateGeometry() }
    val attachListener = object : View.OnAttachStateChangeListener {
      override fun onViewAttachedToWindow(view: View) = session.start()
      override fun onViewDetachedFromWindow(view: View) = session.suspendRegistration()
    }
    hostView.addOnLayoutChangeListener(layoutListener)
    hostView.addOnAttachStateChangeListener(attachListener)
    session.onClose = {
      hostView.removeOnLayoutChangeListener(layoutListener)
      hostView.removeOnAttachStateChangeListener(attachListener)
    }
    session.start()
    return session
  }

  private fun View.geometry(): HanvonHostGeometry? {
    if (!isAttachedToWindow || width <= 0 || height <= 0) return null
    val rotation = display?.rotation ?: 0
    val location = IntArray(2)
    getLocationOnScreen(location)
    val bounds = IntRect(location[0], location[1], location[0] + width, location[1] + height)
    return HanvonHostGeometry(bounds, rotation)
  }
}

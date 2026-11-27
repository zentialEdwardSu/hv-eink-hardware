package com.betterhv.eink.hanvon

import com.betterhv.eink.api.BrushCalibration
import com.betterhv.eink.api.HardwareBrushSpec
import com.betterhv.eink.api.HardwareLogger
import com.betterhv.eink.api.IntRect
import com.betterhv.eink.api.LiveInkBatch
import com.betterhv.eink.api.LiveInkBatchListener
import com.betterhv.eink.api.LiveInkPoint
import com.betterhv.eink.api.LiveInkSession

internal data class HanvonHostGeometry(val bounds: IntRect, val rotation: Int)

internal class HanvonLiveInkSession(
  private val acquireService: () -> HanvonPenService?,
  private val hostGeometry: () -> HanvonHostGeometry?,
  private val screenWidth: Int,
  private val screenHeight: Int,
  private val calibration: BrushCalibration,
  private val colorHardware: Boolean,
  initialBrush: HardwareBrushSpec,
  initialOverlayEnabled: Boolean,
  private val listener: LiveInkBatchListener,
  private val post: (Runnable) -> Unit,
  private val logger: HardwareLogger? = null,
  private val now: () -> Long = System::currentTimeMillis,
) : LiveInkSession {
  private data class Registration(val service: HanvonPenService, val handle: Long, var area: IntRect)

  private var registration: Registration? = null
  private var generation = 0L
  private var closed = false
  private var activeBrush = initialBrush
  private var overlayEnabled = initialOverlayEnabled
  var onClose: (() -> Unit)? = null

  fun start() {
    if (closed || registration != null) return
    val host = hostGeometry() ?: return
    runCatching {
      val service = acquireService() ?: error("getSystemService(hvpen) returned null")
      val area = HanvonPenGeometry.getPenDrawArea(
        host.bounds,
        host.rotation,
        service.originPos,
        screenWidth,
        screenHeight,
      )
      val registeredGeneration = ++generation
      val handle = service.initService(area) { up, points -> acceptBatch(registeredGeneration, up, points) }
      registration = Registration(service, handle, area)
      applyBrush(service, handle)
      service.enablePen(handle, overlayEnabled)
      service.setDrawStatus(handle, PEN_MODE)
      service.setAreaActive(handle, true)
    }.onFailure {
      reportFailure("initService", it)
      suspendRegistration()
    }
  }

  fun updateGeometry() {
    if (closed) return
    val current = registration
    if (current == null) {
      start()
      return
    }
    val host = hostGeometry() ?: return
    val area = HanvonPenGeometry.getPenDrawArea(
      host.bounds,
      host.rotation,
      current.service.originPos,
      screenWidth,
      screenHeight,
    )
    if (area == current.area) return
    runCatching {
      current.service.setDrawArea(current.handle, area)
      current.area = area
    }.onFailure { reportFailure("setDrawArea", it) }
  }

  override fun setBrush(spec: HardwareBrushSpec) {
    if (closed) return
    activeBrush = spec
    registration?.let { applyBrush(it.service, it.handle) }
  }

  private fun applyBrush(service: HanvonPenService, handle: Long) {
    val spec = activeBrush
    service.setPen(handle, HanvonBrushCalibration.servicePen(spec.kind))
    service.setPenColor(handle, HanvonBrushCalibration.serviceColor(spec, colorHardware))
    service.setPenWidth(handle, spec.widthPx)
  }

  override fun setOverlayEnabled(enabled: Boolean, clearOverlay: Boolean) {
    if (closed) return
    overlayEnabled = enabled
    registration?.let { (service, handle) ->
      service.enablePen(handle, enabled)
      if (clearOverlay) service.resetData()
    }
  }

  override fun clearOverlay() {
    registration?.service?.resetData()
  }

  override fun recover() {
    if (closed) return
    val current = registration
    if (current == null) {
      start()
      return
    }
    val (service, handle) = current
    runCatching {
      applyBrush(service, handle)
      service.setAreaActive(handle, true)
      service.enablePen(handle, overlayEnabled)
      service.resetData()
    }.onFailure {
      reportFailure("recover", it)
      suspendRegistration()
      start()
    }
  }

  override fun close() {
    if (closed) return
    closed = true
    suspendRegistration()
    onClose?.invoke()
    onClose = null
  }

  fun suspendRegistration() {
    val (service, handle) = registration ?: return
    registration = null
    generation++
    runCatching { service.endService(handle) }.onFailure { reportFailure("endService", it) }
  }

  private fun acceptBatch(registeredGeneration: Long, up: Boolean, points: FloatArray?) {
    if (points == null || points.isEmpty()) return
    if (points.size.toFloat() != points[0] * 3.0f + 1.0f) {
      logger?.log(TAG, "batch up=$up n=${points[0].toInt()} len=${points.size} (unexpected layout, skipped)")
      return
    }
    val snapshot = points.copyOf()
    post(Runnable {
      if (generation == registeredGeneration && overlayEnabled) {
        registration?.let { deliverBatch(it.service.originPos, up, snapshot) }
      }
    })
  }

  private fun deliverBatch(originPos: Int, up: Boolean, raw: FloatArray) {
    val count = raw[0].toInt()
    if (count <= 0 || count > (raw.size - 1) / 3) return
    val timestamp = now()
    val host = hostGeometry() ?: return
    val spec = activeBrush
    val points = List(count) { index ->
      val base = index * 3
      val width = raw[base + 3]
      val point = HanvonPenGeometry.pointSysToClient(
        raw[base + 1],
        raw[base + 2],
        host.bounds.left,
        host.bounds.top,
        host.rotation,
        originPos,
        screenWidth,
        screenHeight,
      )
      val scalar = calibration.normalizeSampleScalar(spec.kind, width, spec.widthPx)
      LiveInkPoint(point[0], point[1], scalar, width, timestamp)
    }
    listener.onBatch(LiveInkBatch(points, up, spec.widthPx))
  }

  private fun reportFailure(operation: String, failure: Throwable) {
    logger?.log(TAG, "ERROR $operation: ${failure.javaClass.simpleName}: ${failure.message}")
  }

  private companion object {
    const val TAG = "HanvonLiveInk"
    const val PEN_MODE = 0
  }
}

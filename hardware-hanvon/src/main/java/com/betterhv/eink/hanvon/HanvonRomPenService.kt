package com.betterhv.eink.hanvon

import android.content.Context
import android.os.HvPenDrawListener
import android.os.HvPenDrawManager
import com.betterhv.eink.api.IntRect

/** Keeps ROM framework linkage at the point where a supported device attaches a live ink view. */
internal class HanvonRomPenService(private val manager: HvPenDrawManager) : HanvonPenService {
  override val originPos: Int = HvPenDrawManager.getScreenOrgPos()
  private var listener: HvPenDrawListener? = null

  override fun initService(area: IntRect, onBatch: (Boolean, FloatArray?) -> Unit): Long {
    check(listener == null)
    val callback = HvPenDrawListener { up, points -> onBatch(up, points) }
    val handle = manager.initService(area.left, area.top, area.right, area.bottom, callback)
    listener = callback
    return handle
  }

  override fun endService(handle: Long) {
    val callback = listener ?: return
    listener = null
    manager.endService(handle, callback)
  }

  override fun setPen(handle: Long, pen: Int) = manager.setPen(handle, pen)
  override fun setPenColor(handle: Long, color: Int) = manager.setPenColor(handle, color)
  override fun setPenWidth(handle: Long, width: Int) = manager.setPenWidth(handle, width)
  override fun enablePen(handle: Long, enabled: Boolean) = manager.enablePen(handle, enabled)
  override fun setDrawArea(handle: Long, area: IntRect) =
    manager.setDrawArea(handle, area.left, area.top, area.right, area.bottom)
  override fun setDrawStatus(handle: Long, status: Int) = manager.setDrawStatus(handle, status)
  override fun setAreaActive(handle: Long, active: Boolean) = manager.setAreaActive(handle, active)
  override fun resetData() = manager.resetData()

  companion object {
    fun fromContext(context: Context): HanvonPenService? =
      (context.getSystemService("hvpen") as? HvPenDrawManager)?.let(::HanvonRomPenService)
  }
}

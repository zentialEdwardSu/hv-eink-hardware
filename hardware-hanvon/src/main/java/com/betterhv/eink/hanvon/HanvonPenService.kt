package com.betterhv.eink.hanvon

import com.betterhv.eink.api.IntRect

/** The session can run on the JVM without linking to the ROM framework. */
internal interface HanvonPenService {
  val originPos: Int
  fun initService(area: IntRect, onBatch: (Boolean, FloatArray?) -> Unit): Long
  fun endService(handle: Long)
  fun setPen(handle: Long, pen: Int)
  fun setPenColor(handle: Long, color: Int)
  fun setPenWidth(handle: Long, width: Int)
  fun enablePen(handle: Long, enabled: Boolean)
  fun setDrawArea(handle: Long, area: IntRect)
  fun setDrawStatus(handle: Long, status: Int)
  fun setAreaActive(handle: Long, active: Boolean)
  fun resetData()
}

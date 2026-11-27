package com.betterhv.eink.hanvon

import com.betterhv.eink.api.HardwareBrushKind.FOUNTAIN_PEN
import com.betterhv.eink.api.HardwareBrushKind.MARKER
import com.betterhv.eink.api.HardwareBrushSpec
import com.betterhv.eink.api.IntRect
import com.betterhv.eink.api.LiveInkBatch
import com.betterhv.eink.api.LiveInkPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HanvonLiveInkSessionTest {
  @Test
  fun initializesConvertsOnMainQueueClearsRecoversAndClosesInOrder() {
    val fixture = Fixture()
    val (session, service, posted, batches) = fixture
    session.start()
    assertEquals(
      listOf("init", "pen:6", "color:1", "width:4", "enable:true", "mode:0", "active:true"),
      service.calls,
    )
    assertEquals(IntRect(20, 930, 140, 990), service.area)

    val points = floatArrayOf(2f, 71.25f, 930.5f, 5f, 81.5f, 923.75f, 0f)
    service.callbacks.single()(true, points)
    points[1] = -99f
    assertTrue(batches.isEmpty())
    posted.removeFirst().run()
    val expectedPoints = listOf(
      LiveInkPoint(59.5f, 51.25f, 1.25f, 5f, 123L),
      LiveInkPoint(66.25f, 61.5f, 0f, 0f, 123L),
    )
    assertEquals(LiveInkBatch(expectedPoints, true, 4), batches.single())

    service.calls.clear()
    session.clearOverlay()
    session.recover()
    session.close()
    session.close()
    assertEquals(
      listOf("reset", "pen:6", "color:1", "width:4", "active:true", "enable:true", "reset", "end"),
      service.calls,
    )
  }

  @Test
  fun appliesBrushAndOverlayChangesAndRejectsMalformedOrStaleBatches() {
    val (session, service, posted, batches) = Fixture()
    session.start()
    service.calls.clear()
    val callback = service.callbacks.single()
    callback(false, null)
    callback(false, floatArrayOf())
    callback(false, floatArrayOf(2f, 1f, 2f, 3f))
    callback(false, floatArrayOf(Float.NaN, 1f, 2f, 3f))
    assertTrue(posted.isEmpty())
    callback(true, floatArrayOf(0f))
    posted.removeFirst().run()
    assertTrue(batches.isEmpty())

    session.setBrush(HardwareBrushSpec(MARKER, 0x4D005FFF, 12))
    session.setOverlayEnabled(false, clearOverlay = false)
    session.setOverlayEnabled(true)
    callback(false, floatArrayOf(1f, 20f, 900f, -5f))
    posted.removeFirst().run()
    assertEquals(LiveInkBatch(listOf(LiveInkPoint(90f, 0f, 1f, -5f, 123L)), false, 12), batches.single())
    callback(false, floatArrayOf(1f, 20f, 900f, 5f))
    session.close()
    posted.removeFirst().run()
    assertEquals(1, batches.size)
    assertEquals(listOf("pen:15", "color:4", "width:12", "enable:false", "enable:true", "reset", "end"), service.calls)
  }

  @Test
  fun failedRecoveryReleasesOldHandleAndRegistersWithCurrentSettings() {
    val (session, service, posted, batches) = Fixture()
    session.start()
    session.setOverlayEnabled(false)
    service.calls.clear()
    service.failActivation = true
    val staleCallback = service.callbacks.single()
    staleCallback(false, floatArrayOf(1f, 35f, 940f, 5f))

    session.recover()
    assertEquals(
      listOf(
        "pen:6", "color:1", "width:4", "active:true", "end",
        "init", "pen:6", "color:1", "width:4", "enable:false", "mode:0", "active:true",
      ),
      service.calls,
    )
    posted.removeFirst().run()
    assertTrue(batches.isEmpty())
    assertEquals(2, service.callbacks.size)
    session.close()
  }

  @Test
  fun defersRegistrationUntilGeometryIsAvailableAndReusesSettingsAfterDetach() {
    val fixture = Fixture()
    val (session, service) = fixture
    fixture.host = null
    session.start()
    session.setOverlayEnabled(false)
    assertTrue(service.calls.isEmpty())

    fixture.host = HanvonHostGeometry(IntRect(10, 20, 70, 140), rotation = 1)
    session.start()
    assertEquals(IntRect(10, 20, 70, 140), service.area)
    assertEquals(
      listOf("init", "pen:6", "color:1", "width:4", "enable:false", "mode:0", "active:true"),
      service.calls,
    )
    session.suspendRegistration()
    session.start()
    assertEquals(2, service.callbacks.size)
    fixture.host = HanvonHostGeometry(IntRect(10, 20, 170, 240), rotation = 1)
    session.updateGeometry()
    assertEquals(IntRect(10, 20, 170, 240), service.area)
    assertTrue(service.calls.last() == "area")
    session.close()
  }

  private class Fixture {
    val service = RecordingService()
    val posted = ArrayDeque<Runnable>()
    val batches = mutableListOf<LiveInkBatch>()
    var host: HanvonHostGeometry? = HanvonHostGeometry(IntRect(10, 20, 70, 140), rotation = 0)

    val session = HanvonLiveInkSession(
      acquireService = { service },
      hostGeometry = { host },
      screenWidth = 1000,
      screenHeight = 2000,
      calibration = HanvonBrushCalibration("N10Pro"),
      colorHardware = false,
      initialBrush = HardwareBrushSpec(FOUNTAIN_PEN, 0xFF000000.toInt(), 4),
      initialOverlayEnabled = true,
      listener = { batches += it },
      post = { posted.addLast(it) },
      now = { 123L },
    )

    operator fun component1() = session
    operator fun component2() = service
    operator fun component3() = posted
    operator fun component4() = batches
  }

  private class RecordingService : HanvonPenService {
    override val originPos = 0
    val calls = mutableListOf<String>()
    val callbacks = mutableListOf<(Boolean, FloatArray?) -> Unit>()
    var area: IntRect? = null
    var failActivation = false

    override fun initService(area: IntRect, onBatch: (Boolean, FloatArray?) -> Unit): Long {
      this.area = area
      callbacks += onBatch
      calls += "init"
      return callbacks.size.toLong()
    }

    override fun endService(handle: Long) = record(handle, "end")
    override fun setPen(handle: Long, pen: Int) = record(handle, "pen:$pen")
    override fun setPenColor(handle: Long, color: Int) = record(handle, "color:$color")
    override fun setPenWidth(handle: Long, width: Int) = record(handle, "width:$width")
    override fun enablePen(handle: Long, enabled: Boolean) = record(handle, "enable:$enabled")
    override fun setDrawArea(handle: Long, area: IntRect) {
      this.area = area
      record(handle, "area")
    }
    override fun setDrawStatus(handle: Long, status: Int) = record(handle, "mode:$status")

    override fun setAreaActive(handle: Long, active: Boolean) {
      record(handle, "active:$active")
      if (failActivation) {
        failActivation = false
        error("The old handle is stale")
      }
    }

    override fun resetData() {
      calls += "reset"
    }

    private fun record(handle: Long, call: String) {
      assertEquals(callbacks.size.toLong(), handle)
      calls += call
    }
  }
}

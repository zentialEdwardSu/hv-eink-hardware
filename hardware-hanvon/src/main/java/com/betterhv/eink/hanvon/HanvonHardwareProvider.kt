package com.betterhv.eink.hanvon

import android.content.Context
import com.betterhv.eink.api.DeviceIdentity
import com.betterhv.eink.api.EinkDeviceHardware
import com.betterhv.eink.api.EinkHardwareProvider
import com.betterhv.eink.api.HardwareLogger
import com.betterhv.eink.api.LiveInkOverlay

class HanvonHardwareProvider : EinkHardwareProvider {
  override fun createIfSupported(
    context: Context,
    identity: DeviceIdentity,
    logger: HardwareLogger?,
  ): EinkDeviceHardware? {
    if (!matchesIdentity(identity) && runCatching { context.getSystemService("hvpen") }.getOrNull() == null) {
      return null
    }
    return HanvonDeviceHardware(identity.model, logger)
  }

  internal fun matchesIdentity(identity: DeviceIdentity): Boolean =
    identity.manufacturer.contains("Hanvon", ignoreCase = true) ||
      identity.model.contains("Hanvon", ignoreCase = true) ||
      listOf("N10Pro", "M10", "C10").any { identity.model.startsWith(it, ignoreCase = true) }
}

private class HanvonDeviceHardware(model: String, logger: HardwareLogger?) : EinkDeviceHardware {
  override val vendorId: String = "hanvon"
  override val isColorDisplay: Boolean get() = HanvonDisplayProbe.isColorDevice
  override val brushCalibration = HanvonBrushCalibration(model)
  override val bodyKeys = HanvonBodyKeyController(logger)
  override val stylusButtons = HanvonStylusButtonTracker(logger)
  override val liveInkOverlay: LiveInkOverlay by lazy { HanvonLiveInkOverlay(brushCalibration, isColorDisplay, logger) }
}

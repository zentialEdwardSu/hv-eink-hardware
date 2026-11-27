package com.betterhv.eink.api

import android.content.Context

data class DeviceIdentity(val manufacturer: String, val model: String, val device: String)

fun interface HardwareLogger {
  fun log(tag: String, message: String)
}

interface EinkDeviceHardware {
  val vendorId: String
  val isColorDisplay: Boolean
  val liveInkOverlay: LiveInkOverlay
  val brushCalibration: BrushCalibration
  val bodyKeys: BodyKeyController
  val stylusButtons: StylusButtonTracker
}

interface EinkHardwareProvider {
  fun createIfSupported(context: Context, identity: DeviceIdentity, logger: HardwareLogger? = null): EinkDeviceHardware?
}

class EinkHardwareRegistry(private val providers: List<EinkHardwareProvider>) {
  fun resolve(context: Context, identity: DeviceIdentity, logger: HardwareLogger? = null): EinkDeviceHardware? =
    providers.firstNotNullOfOrNull { it.createIfSupported(context, identity, logger) }
}

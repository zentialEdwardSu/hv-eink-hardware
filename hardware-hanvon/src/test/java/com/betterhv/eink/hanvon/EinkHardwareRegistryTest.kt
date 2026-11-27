package com.betterhv.eink.hanvon

import android.content.Context
import android.content.ContextWrapper
import com.betterhv.eink.api.DeviceIdentity
import com.betterhv.eink.api.EinkDeviceHardware
import com.betterhv.eink.api.EinkHardwareProvider
import com.betterhv.eink.api.EinkHardwareRegistry
import com.betterhv.eink.api.HardwareLogger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class EinkHardwareRegistryTest {
  @Test
  fun resolvesMatchingHanvonIdentityOrServiceAndRejectsUnrelatedDevices() {
    val registry = EinkHardwareRegistry(listOf(HanvonHardwareProvider()))
    val unknown = DeviceIdentity("Other", "Tablet", "tablet")

    assertNull(registry.resolve(ServiceContext(), unknown))
    assertEquals("hanvon", registry.resolve(ServiceContext(Any()), unknown)?.vendorId)

    val supported = listOf(
      DeviceIdentity("HANVON", "Reader", "reader"),
      unknown.copy(model = "Hanvon Note"),
      unknown.copy(model = "n10pro Plus"),
      unknown.copy(model = "M10S"),
      unknown.copy(model = "c10 Color"),
    )
    for (identity in supported) {
      val hardware = requireNotNull(registry.resolve(ServiceContext(), identity))
      assertEquals("hanvon", hardware.vendorId)
      assertSame(hardware.stylusButtons, hardware.stylusButtons)
    }
  }

  @Test
  fun usesFirstMatchingProviderAndForwardsContextIdentityAndLogger() {
    val context = ServiceContext()
    val identity = DeviceIdentity("Hanvon", "N10Pro", "n10")
    val logger = HardwareLogger { _, _ -> }
    val hardware = requireNotNull(HanvonHardwareProvider().createIfSupported(context, identity))
    val calls = mutableListOf<Int>()

    fun provider(index: Int, result: EinkDeviceHardware?) = object : EinkHardwareProvider {
      override fun createIfSupported(
        context: Context,
        identity: DeviceIdentity,
        logger: HardwareLogger?,
      ): EinkDeviceHardware? {
        assertSame(expectedContext, context)
        assertEquals(expectedIdentity, identity)
        assertSame(expectedLogger, logger)
        calls += index
        return result
      }

      private val expectedContext get() = context
      private val expectedIdentity = identity
      private val expectedLogger = logger
    }

    val registry = EinkHardwareRegistry(listOf(provider(1, null), provider(2, hardware), provider(3, hardware)))
    assertSame(hardware, registry.resolve(context, identity, logger))
    assertEquals(listOf(1, 2), calls)
    assertNull(EinkHardwareRegistry(emptyList()).resolve(context, identity))
  }

  private class ServiceContext(private val penService: Any? = null) : ContextWrapper(null) {
    override fun getSystemService(name: String): Any? {
      assertTrue(name == "hvpen")
      return penService
    }
  }
}

package com.example

import com.example.config.SkipperConfig
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun testSkipperConfigDefaults() {
    val config = SkipperConfig()
    assertTrue("Should enforce single click per target", config.enforceSingleClickPerTarget)
    assertEquals("Close appearance delay should default to 5000ms (5s)", 5000L, config.closeAppearanceDelayMs)
    assertEquals("Rotations per batch should default to 10", 10, config.rotationsPerBatch)
    assertEquals("Batch rest duration should default to 60000ms (1 minute)", 60000L, config.batchRestDurationMs)
  }
}

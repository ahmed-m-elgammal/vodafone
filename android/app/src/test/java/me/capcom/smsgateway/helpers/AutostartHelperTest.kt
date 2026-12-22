package me.capcom.smsgateway.helpers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutostartHelperTest {

    @Test
    fun `a known manufacturer maps to its own autostart screen`() {
        assertEquals(
            "com.miui.securitycenter",
            AutostartHelper.targetFor("Xiaomi")?.packageName,
        )
        assertEquals(
            "com.samsung.android.sm.ui.battery.BatteryActivity",
            AutostartHelper.targetFor("samsung")?.className,
        )
    }

    @Test
    fun `the manufacturer match ignores case and surrounding spaces`() {
        assertEquals(AutostartHelper.targetFor("oppo"), AutostartHelper.targetFor(" OPPO "))
    }

    @Test
    fun `a phone without a separate switch gets no hint`() {
        assertNull(AutostartHelper.targetFor("Google"))
        assertFalse(AutostartHelper.needsAutostartHint(null))
    }

    @Test
    fun `every listed brand names a package and an activity`() {
        val brands = listOf(
            "xiaomi", "redmi", "poco", "oppo", "realme", "vivo", "iqoo",
            "huawei", "honor", "samsung", "oneplus", "asus",
        )

        brands.forEach { brand ->
            val target = AutostartHelper.targetFor(brand)
            assertNotNull("no target for $brand", target)
            assertTrue(target!!.packageName.contains('.'))
            assertTrue(target.className.contains('.'))
        }
    }
}

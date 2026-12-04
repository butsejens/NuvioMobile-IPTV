package com.nuvio.app.features.player

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlayerNightModeTest {

    @Test
    fun theButtonCyclesOffLightMediumStrongAndBackToOff() {
        assertEquals(NightMode.LIGHT, NightMode.OFF.next())
        assertEquals(NightMode.MEDIUM, NightMode.LIGHT.next())
        assertEquals(NightMode.STRONG, NightMode.MEDIUM.next())
        assertEquals(NightMode.OFF, NightMode.STRONG.next())
    }

    @Test
    fun anUnknownStoredValueMeansOff() {
        assertEquals(NightMode.OFF, NightMode.fromSettingValue(null))
        assertEquals(NightMode.OFF, NightMode.fromSettingValue("loud"))
        assertEquals(NightMode.STRONG, NightMode.fromSettingValue("strong"))
    }

    @Test
    fun theMpvFilterCarriesItsLabelSoItCanBeRemovedAgain() {
        assertTrue(PlayerNightMode.mpvFilter(NightMode.MEDIUM).startsWith(PlayerNightMode.MPV_FILTER_LABEL))
        assertTrue("makeup=5.62" in PlayerNightMode.mpvFilter(NightMode.STRONG))
    }
}

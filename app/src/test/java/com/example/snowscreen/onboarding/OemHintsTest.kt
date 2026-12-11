package com.hoangbinhan.snowscreen.onboarding

import org.junit.Assert.assertEquals
import org.junit.Test

class OemHintsTest {

    @Test
    fun xiaomiFamilyMapsToXiaomi() {
        assertEquals(Oem.XIAOMI, OemHints.detect("Xiaomi"))
        assertEquals(Oem.XIAOMI, OemHints.detect("redmi"))
        assertEquals(Oem.XIAOMI, OemHints.detect("POCO"))
    }

    @Test
    fun oppoAndRealmeMapToOppo() {
        assertEquals(Oem.OPPO, OemHints.detect("OPPO"))
        assertEquals(Oem.OPPO, OemHints.detect("realme"))
    }

    @Test
    fun samsungMapsToSamsung() {
        assertEquals(Oem.SAMSUNG, OemHints.detect("samsung"))
    }

    @Test
    fun unknownOrBlankMapsToGeneric() {
        assertEquals(Oem.GENERIC, OemHints.detect("Google"))
        assertEquals(Oem.GENERIC, OemHints.detect(""))
        assertEquals(Oem.GENERIC, OemHints.detect("  "))
    }
}

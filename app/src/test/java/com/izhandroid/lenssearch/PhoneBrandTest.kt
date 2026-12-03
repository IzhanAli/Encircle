package com.izhandroid.lenssearch

import com.izhandroid.lenssearch.assist.PhoneBrand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhoneBrandTest {

    @Test
    fun detectsFamilyAndDisplayName() {
        assertEquals(PhoneBrand.Match(PhoneBrand.PIXEL, "Pixel"), PhoneBrand.detect("Google", "google"))
        assertEquals(PhoneBrand.Match(PhoneBrand.SAMSUNG, "Samsung"), PhoneBrand.detect("samsung", "samsung"))
        assertEquals(PhoneBrand.Match(PhoneBrand.COLOROS, "realme"), PhoneBrand.detect("realme", "realme"))
    }

    @Test
    fun subBrandWinsOverParentManufacturer() {
        assertEquals(PhoneBrand.Match(PhoneBrand.XIAOMI, "POCO"), PhoneBrand.detect("Xiaomi", "POCO"))
        assertEquals(PhoneBrand.Match(PhoneBrand.XIAOMI, "Redmi"), PhoneBrand.detect("", "Redmi"))
        assertEquals(PhoneBrand.Match(PhoneBrand.VIVO, "iQOO"), PhoneBrand.detect("vivo", "iQOO"))
        assertEquals(PhoneBrand.Match(PhoneBrand.COLOROS, "OnePlus"), PhoneBrand.detect("OnePlus", "OnePlus"))
    }

    @Test
    fun unknownBrandFallsBackToManufacturer() {
        assertEquals(PhoneBrand.Match(PhoneBrand.XIAOMI, "Xiaomi"), PhoneBrand.detect("Xiaomi", "Mi"))
    }

    @Test
    fun unknownOrMissingIsNull() {
        assertNull(PhoneBrand.detect("Fairphone", "Fairphone"))
        assertNull(PhoneBrand.detect(null, null))
    }
}

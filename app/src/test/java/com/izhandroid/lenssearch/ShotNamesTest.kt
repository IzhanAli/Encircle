package com.izhandroid.lenssearch

import com.izhandroid.lenssearch.capture.ShotNames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ShotNamesTest {
    private val id = "0123456789abcdef0123"

    @Test
    fun displayNameRoundTrips() {
        val name = ShotNames.displayName(id, "image/jpeg")
        assertEquals("lens-$id.jpg", name)
        assertEquals(id, ShotNames.idFrom(name))
    }

    @Test
    fun extensionFollowsMimeType() {
        assertEquals("png", ShotNames.extensionFor("image/png"))
        assertEquals("webp", ShotNames.extensionFor("image/webp"))
        assertEquals("jpg", ShotNames.extensionFor("image/jpeg"))
    }

    @Test
    fun foreignOrMalformedNamesAreRejected() {
        assertNull(ShotNames.idFrom("../lens-$id.jpg"))
        assertNull(ShotNames.idFrom("lens-$id.jpg.exe"))
        assertNull(ShotNames.idFrom("lens-${id.uppercase()}.jpg"))
        assertNull(ShotNames.idFrom("lens-short.jpg"))
        assertNull(ShotNames.idFrom("photo.jpg"))
    }
}

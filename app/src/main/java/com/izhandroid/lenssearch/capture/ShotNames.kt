package com.izhandroid.lenssearch.capture

/** Pure naming rules for capture URIs, kept free of Android types so they're unit-testable. */
object ShotNames {
    private const val PREFIX = "lens-"
    private val NAME = Regex("^lens-([0-9a-f]{20})\\.(jpg|png|webp)$")

    fun displayName(id: String, mimeType: String): String = "$PREFIX$id.${extensionFor(mimeType)}"

    /** Returns the capture id inside a display name, or null if the name isn't one of ours. */
    fun idFrom(displayName: String): String? = NAME.matchEntire(displayName)?.groupValues?.get(1)

    fun extensionFor(mimeType: String): String = when (mimeType) {
        "image/png" -> "png"
        "image/webp" -> "webp"
        else -> "jpg"
    }
}

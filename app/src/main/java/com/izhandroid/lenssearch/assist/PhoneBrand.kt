package com.izhandroid.lenssearch.assist

import androidx.annotation.StringRes
import com.izhandroid.lenssearch.R

/**
 * Where the digital-assistant setting usually lives on each phone family. Skins move it
 * around between versions, so the guide presents these as "usually" and always pairs them
 * with the Settings-search tip, which works everywhere.
 */
enum class PhoneBrand(
    @param:StringRes val label: Int,
    @param:StringRes val path: Int,
    @param:StringRes val keyTip: Int?,
    /** Lowercase Build.MANUFACTURER / Build.BRAND value → how that brand writes its name. */
    private val makers: Map<String, String>,
) {
    PIXEL(R.string.brand_pixel, R.string.path_pixel, R.string.key_pixel, mapOf("google" to "Pixel")),
    SAMSUNG(R.string.brand_samsung, R.string.path_samsung, R.string.key_samsung, mapOf("samsung" to "Samsung")),
    XIAOMI(
        R.string.brand_xiaomi, R.string.path_xiaomi, R.string.key_xiaomi,
        mapOf("xiaomi" to "Xiaomi", "redmi" to "Redmi", "poco" to "POCO"),
    ),
    COLOROS(
        R.string.brand_coloros, R.string.path_coloros, R.string.key_coloros,
        mapOf("oneplus" to "OnePlus", "oppo" to "OPPO", "realme" to "realme"),
    ),
    MOTOROLA(R.string.brand_motorola, R.string.path_motorola, null, mapOf("motorola" to "Motorola")),
    VIVO(R.string.brand_vivo, R.string.path_vivo, null, mapOf("vivo" to "vivo", "iqoo" to "iQOO")),
    NOTHING(R.string.brand_nothing, R.string.path_nothing, null, mapOf("nothing" to "Nothing")),
    ;

    /** A detected phone: its settings family plus the brand name to show the user. */
    data class Match(val family: PhoneBrand, val name: String)

    companion object {
        /**
         * Matches [android.os.Build.BRAND] first (sub-brands like POCO keep the parent
         * manufacturer), then [android.os.Build.MANUFACTURER]. Null when unknown.
         */
        fun detect(manufacturer: String?, brand: String?): Match? {
            for (raw in listOfNotNull(brand, manufacturer)) {
                val key = raw.trim().lowercase()
                for (family in entries) {
                    family.makers[key]?.let { return Match(family, it) }
                }
            }
            return null
        }
    }
}

package com.example.model

import androidx.compose.ui.graphics.Color

enum class FingerprintGeometry(val label: String) {
    LIQUID_PRISM("Liquid Glass"),
    QUANTUM_RIPPLE("Quantum Ripple"),
    NEBULA_VORTEX("Nebula Vortex"),
    CYBER_HEX("Cyber Matrix"),
    AURORA_RIBBON("Aurora Wave"),
    SOLAR_FLARE("Solar Corona"),
    BIO_SCANNER("Biometric Scan"),
    CRYSTAL_SHARD("Crystal Facets"),
    DOT_MATRIX("Nothing Dots"),
    SAKURA_ORBIT("Orbital Petals"),
}

enum class BiometricSoundProfile(val label: String, val baseHz: Float) {
    LIQUID_CHIME("Liquid Chime", 523.25f),
    CRYSTAL_BELL("Crystal Bell", 659.25f),
    CYBER_PULSE("Cyber Pulse", 392.00f),
    SUB_BASS("Sub Resonance", 164.81f),
    QUANTUM_SPARK("Quantum Spark", 783.99f),
    SOFT_MARIMBA("Warm Wood", 440.00f),
    SCIFI_WARP("Sci-Fi Warp", 329.63f),
    ZEN_BOWL("Zen Bowl", 293.66f),
    HOLO_SHIMMER("Holo Shimmer", 587.33f),
    RETRO_SYNTH("Retro Synth", 493.88f),
}

data class FingerprintAnimationDesign(
    val id: String,
    val number: Int,
    val name: String,
    val category: String,
    val geometry: FingerprintGeometry,
    val primaryColor: Color,
    val secondaryColor: Color,
    val ringCount: Int,
    val particleCount: Int,
    val spinFactor: Float,
    val pulseSpeed: Float,
    val soundProfile: BiometricSoundProfile,
    val pitchMultiplier: Float,
)

object FingerprintCatalog {

    private data class ColorSignature(
        val name: String,
        val category: String,
        val primary: Color,
        val secondary: Color,
        val sound: BiometricSoundProfile,
    )

    private val signatures = listOf(
        ColorSignature("Liquid Pearl", "Liquid Glass", Color(0xFF38BDF8), Color(0xFFE0F2FE), BiometricSoundProfile.LIQUID_CHIME),
        ColorSignature("Realme Aqua", "Liquid Glass", Color(0xFF06B6D4), Color(0xFF818CF8), BiometricSoundProfile.HOLO_SHIMMER),
        ColorSignature("Solar Flare", "Nature", Color(0xFFF59E0B), Color(0xFFEF4444), BiometricSoundProfile.SUB_BASS),
        ColorSignature("Emerald Mist", "Nature", Color(0xFF10B981), Color(0xFFA7F3D0), BiometricSoundProfile.ZEN_BOWL),
        ColorSignature("Cyber Neon", "Sci-Fi", Color(0xFF00F5D4), Color(0xFFFF2A85), BiometricSoundProfile.CYBER_PULSE),
        ColorSignature("Cosmic Violet", "Sci-Fi", Color(0xFFA855F7), Color(0xFF3B82F6), BiometricSoundProfile.SCIFI_WARP),
        ColorSignature("Crimson Cinema", "Movies", Color(0xFFF43F5E), Color(0xFFFB923C), BiometricSoundProfile.RETRO_SYNTH),
        ColorSignature("Arctic Frost", "Minimal", Color(0xFF60A5FA), Color(0xFFF8FAFC), BiometricSoundProfile.CRYSTAL_BELL),
        ColorSignature("Terracotta Gold", "Nature", Color(0xFFD96B43), Color(0xFFFCD34D), BiometricSoundProfile.SOFT_MARIMBA),
        ColorSignature("Hologram Core", "Sci-Fi", Color(0xFFEC4899), Color(0xFF22D3EE), BiometricSoundProfile.QUANTUM_SPARK),
    )

    private val geometrySuffixes = mapOf(
        FingerprintGeometry.LIQUID_PRISM to "Glass",
        FingerprintGeometry.QUANTUM_RIPPLE to "Ripple",
        FingerprintGeometry.NEBULA_VORTEX to "Vortex",
        FingerprintGeometry.CYBER_HEX to "Hex",
        FingerprintGeometry.AURORA_RIBBON to "Aurora",
        FingerprintGeometry.SOLAR_FLARE to "Corona",
        FingerprintGeometry.BIO_SCANNER to "Scanner",
        FingerprintGeometry.CRYSTAL_SHARD to "Shard",
        FingerprintGeometry.DOT_MATRIX to "Matrix",
        FingerprintGeometry.SAKURA_ORBIT to "Orbit",
    )

    /** 108 unique fingerprint sensor animations (10x10 matrix + 8 signature editions). */
    val animations: List<FingerprintAnimationDesign> = buildList {
        var index = 1
        FingerprintGeometry.entries.forEachIndexed { gIdx, geom ->
            signatures.forEachIndexed { sIdx, sig ->
                val num = index++
                add(
                    FingerprintAnimationDesign(
                        id = "fp_${num.toString().padStart(3, '0')}",
                        number = num,
                        name = "${sig.name} ${geometrySuffixes[geom]}",
                        category = sig.category,
                        geometry = geom,
                        primaryColor = sig.primary,
                        secondaryColor = sig.secondary,
                        ringCount = 3 + ((gIdx + sIdx) % 4),
                        particleCount = 12 + ((gIdx * 3 + sIdx * 5) % 24),
                        spinFactor = (if ((gIdx + sIdx) % 2 == 0) 1f else -1f) * (0.7f + (sIdx % 4) * 0.25f),
                        pulseSpeed = 0.85f + ((gIdx + sIdx) % 5) * 0.14f,
                        soundProfile = sig.sound,
                        pitchMultiplier = 0.86f + ((gIdx * 7 + sIdx) % 8) * 0.05f,
                    )
                )
            }
        }

        // 8 Bonus Flagship Signature Editions (#101 - #108)
        val bonus = listOf(
            Triple("Realme Liquid Crown", "Liquid Glass", FingerprintGeometry.LIQUID_PRISM),
            Triple("Starlight Hyperdrive", "Sci-Fi", FingerprintGeometry.NEBULA_VORTEX),
            Triple("Tron Gridlock", "Movies", FingerprintGeometry.CYBER_HEX),
            Triple("Nothing Pure Pulse", "Minimal", FingerprintGeometry.DOT_MATRIX),
            Triple("Monsoon Raindrop", "Nature", FingerprintGeometry.QUANTUM_RIPPLE),
            Triple("Dune Spice Halo", "Movies", FingerprintGeometry.SOLAR_FLARE),
            Triple("Kyoto Blossom", "Nature", FingerprintGeometry.SAKURA_ORBIT),
            Triple("Diamond Prism Ultra", "Liquid Glass", FingerprintGeometry.CRYSTAL_SHARD),
        )
        bonus.forEachIndexed { bIdx, (title, cat, geom) ->
            val sig = signatures[(bIdx * 3) % signatures.size]
            val num = index++
            add(
                FingerprintAnimationDesign(
                    id = "fp_${num.toString().padStart(3, '0')}",
                    number = num,
                    name = title,
                    category = cat,
                    geometry = geom,
                    primaryColor = sig.primary,
                    secondaryColor = sig.secondary,
                    ringCount = 6,
                    particleCount = 32,
                    spinFactor = 1.45f,
                    pulseSpeed = 1.2f,
                    soundProfile = BiometricSoundProfile.entries[bIdx % BiometricSoundProfile.entries.size],
                    pitchMultiplier = 1.0f + bIdx * 0.03f,
                )
            )
        }
    }

    val categories: List<String> = listOf("All", "Liquid Glass", "Sci-Fi", "Nature", "Movies", "Minimal")

    fun byId(id: String?): FingerprintAnimationDesign =
        animations.firstOrNull { it.id == id } ?: animations.first()
}

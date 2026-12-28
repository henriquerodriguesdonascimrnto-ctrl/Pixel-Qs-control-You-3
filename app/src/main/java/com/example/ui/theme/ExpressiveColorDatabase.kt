package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.sqrt

/**
 * 100% solid opaque color tokens for Material 3 Expressive Pixel QS surfaces.
 * Zero transparency, zero blur, high contrast for crisp 60fps rendering.
 */
data class ExpressiveColorTokens(
    val panelBackground: Color,
    val surfaceCard: Color,
    val surfaceCardElevated: Color,
    val tileInactive: Color,
    val tileActive: Color,
    val onTileActive: Color,
    val onTileInactive: Color,
    val overlayTileInactive: Color,
    val overlayOnTileInactive: Color,
    val iconContainerActive: Color,
    val iconContainerInactive: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val sliderActive: Color,
    val sliderInactive: Color,
    val sliderThumb: Color,
    val accentPrimary: Color,
    val onAccentPrimary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val outline: Color,
    val statusBarTint: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color,
    val isDark: Boolean
)

data class ExpressivePalette(
    val id: String,
    val name: String,
    val seedHex: Int,
    val light: ExpressiveColorTokens,
    val dark: ExpressiveColorTokens
) {
    val seedColor: Color get() = Color(0xFF000000L or (seedHex.toLong() and 0xFFFFFFL))

    fun tokens(darkTheme: Boolean): ExpressiveColorTokens = if (darkTheme) dark else light
}

object ExpressiveColorDatabase {

    private fun buildPalette(
        id: String,
        name: String,
        seed: Int,
        // Light tones
        lBg: Long,
        lCard: Long,
        lCardElev: Long,
        lTileOff: Long,
        lTileOn: Long,
        lOnTileOn: Long,
        lOnTileOff: Long,
        lSecCont: Long,
        lOnSecCont: Long,
        lAccent: Long,
        lOnAccent: Long,
        lText: Long,
        lSubtext: Long,
        lOutline: Long,
        // Dark tones
        dBg: Long,
        dCard: Long,
        dCardElev: Long,
        dTileOff: Long,
        dTileOn: Long,
        dOnTileOn: Long,
        dOnTileOff: Long,
        dSecCont: Long,
        dOnSecCont: Long,
        dAccent: Long,
        dOnAccent: Long,
        dText: Long,
        dSubtext: Long,
        dOutline: Long
    ): ExpressivePalette = ExpressivePalette(
        id = id,
        name = name,
        seedHex = seed,
        light = ExpressiveColorTokens(
            panelBackground = Color(lBg),
            surfaceCard = Color(lCard),
            surfaceCardElevated = Color(0xFFEBECEF),
            // Neutral inactive tiles in Light app screens (no greenish/blue cast)
            tileInactive = Color(0xFFECEEF1),
            // Deep, vibrant, saturated Material You primary in Light theme (Pixel official QPR1)
            tileActive = Color(lAccent),
            onTileActive = Color(0xFFFFFFFF),
            onTileInactive = Color(0xFF1A1C1E),
            // 70% pure translucent white default for inactive tiles in Light Control Center overlay
            overlayTileInactive = Color(0xB3FFFFFF),
            overlayOnTileInactive = Color(0xFF1A1C1E),
            iconContainerActive = Color(0xFFFFFFFF),
            iconContainerInactive = Color(0xFFE4E6EA),
            secondaryContainer = Color(lSecCont),
            onSecondaryContainer = Color(lOnSecCont),
            sliderActive = Color(lAccent),
            sliderInactive = Color(0x8CFFFFFF),
            sliderThumb = Color(lAccent),
            accentPrimary = Color(lAccent),
            onAccentPrimary = Color(0xFFFFFFFF),
            textPrimary = Color(lText),
            textSecondary = Color(lSubtext),
            outline = Color(lOutline),
            statusBarTint = Color(lBg),
            dangerContainer = Color(0xFFFFDAD6),
            onDangerContainer = Color(0xFF410002),
            isDark = false
        ),
        dark = ExpressiveColorTokens(
            panelBackground = Color(dBg),
            surfaceCard = Color(dCard),
            surfaceCardElevated = Color(0xFF262629),
            // Pure neutral dark gray inactive tiles (no green/blue cast)
            tileInactive = Color(0xFF28282B),
            // Keep Dark Theme active Material You colors exactly as before
            tileActive = Color(dTileOn),
            onTileActive = Color(dOnTileOn),
            onTileInactive = Color(0xFFFFFFFF),
            // 70% pure neutral dark gray default for inactive tiles in Dark Control Center overlay
            overlayTileInactive = Color(0xB3242426),
            overlayOnTileInactive = Color(0xFFFFFFFF),
            iconContainerActive = Color(dOnTileOn),
            iconContainerInactive = Color(0xFF2C2C30),
            secondaryContainer = Color(dSecCont),
            onSecondaryContainer = Color(dOnSecCont),
            sliderActive = Color(dTileOn),
            sliderInactive = Color(0x8C242426),
            sliderThumb = Color(dTileOn),
            accentPrimary = Color(dAccent),
            onAccentPrimary = Color(dOnAccent),
            textPrimary = Color(dText),
            textSecondary = Color(dSubtext),
            outline = Color(dOutline),
            statusBarTint = Color(dBg),
            dangerContainer = Color(0xFF93000A),
            onDangerContainer = Color(0xFFFFDAD6),
            isDark = true
        )
    )

    /**
     * 24 curated solid pastel Material 3 Expressive palettes inspired by Google Pixel Android 16.
     */
    val palettes: List<ExpressivePalette> = listOf(
        // 1. Lavanda Pixel
        buildPalette(
            id = "lavanda_pixel", name = "Lavanda Pixel", seed = 0x7E8CE0,
            lBg = 0xFFEEF0FA, lCard = 0xFFFFFFFF, lCardElev = 0xFFE4E7F5,
            lTileOff = 0xFFDDE1F2, lTileOn = 0xFFB8C4FF, lOnTileOn = 0xFF172254, lOnTileOff = 0xFF282D42,
            lSecCont = 0xFFDCE1F9, lOnSecCont = 0xFF1E2646, lAccent = 0xFF4557A6, lOnAccent = 0xFFFFFFFF,
            lText = 0xFF1A1C28, lSubtext = 0xFF53586E, lOutline = 0xFFC5CAE0,
            dBg = 0xFF11131C, dCard = 0xFF1C202E, dCardElev = 0xFF262B3D,
            dTileOff = 0xFF282D40, dTileOn = 0xFFB8C4FF, dOnTileOn = 0xFF152052, dOnTileOff = 0xFFE3E6F4,
            dSecCont = 0xFF2E3550, dOnSecCont = 0xFFDCE1F9, dAccent = 0xFFB8C4FF, dOnAccent = 0xFF152052,
            dText = 0xFFE6E8F4, dSubtext = 0xFFA8AEC4, dOutline = 0xFF3E445C
        ),
        // 2. Céu de Aurora
        buildPalette(
            id = "ceu_aurora", name = "Céu de Aurora", seed = 0x5CA9F5,
            lBg = 0xFFECF4FC, lCard = 0xFFFFFFFF, lCardElev = 0xFFDFECF8,
            lTileOff = 0xFFD7E6F5, lTileOn = 0xFFA7D4FF, lOnTileOn = 0xFF00325A, lOnTileOff = 0xFF233240,
            lSecCont = 0xFFD4E7FA, lOnSecCont = 0xFF14304A, lAccent = 0xFF1967A8, lOnAccent = 0xFFFFFFFF,
            lText = 0xFF161D24, lSubtext = 0xFF4A5B6B, lOutline = 0xFFBBD0E3,
            dBg = 0xFF0F151C, dCard = 0xFF1A222C, dCardElev = 0xFF232E3B,
            dTileOff = 0xFF24303D, dTileOn = 0xFFA7D4FF, dOnTileOn = 0xFF003159, dOnTileOff = 0xFFDEE9F4,
            dSecCont = 0xFF233B52, dOnSecCont = 0xFFD1E8FF, dAccent = 0xFFA7D4FF, dOnAccent = 0xFF003159,
            dText = 0xFFE2EBF4, dSubtext = 0xFFA1B4C6, dOutline = 0xFF3A4A5B
        ),
        // 3. Menta Botânica
        buildPalette(
            id = "menta_botanica", name = "Menta Botânica", seed = 0x5CC9A7,
            lBg = 0xFFECF7F3, lCard = 0xFFFFFFFF, lCardElev = 0xFFDCF0E9,
            lTileOff = 0xFFD4EAE2, lTileOn = 0xFF9EE5CC, lOnTileOn = 0xFF00382B, lOnTileOff = 0xFF21362F,
            lSecCont = 0xFFCFEDE2, lOnSecCont = 0xFF10382D, lAccent = 0xFF0E765B, lOnAccent = 0xFFFFFFFF,
            lText = 0xFF151E1B, lSubtext = 0xFF485E56, lOutline = 0xFFB6D4C9,
            dBg = 0xFF0E1614, dCard = 0xFF182420, dCardElev = 0xFF21312B,
            dTileOff = 0xFF22332D, dTileOn = 0xFF96E3C8, dOnTileOn = 0xFF003829, dOnTileOff = 0xFFDCEEE7,
            dSecCont = 0xFF1F3E34, dOnSecCont = 0xFFC5F2E1, dAccent = 0xFF96E3C8, dOnAccent = 0xFF003829,
            dText = 0xFFE0EFEA, dSubtext = 0xFF9CB8AE, dOutline = 0xFF354C44
        ),
        // 4. Sálvia Serena
        buildPalette(
            id = "salvia_serena", name = "Sálvia Serena", seed = 0x7BA378,
            lBg = 0xFFF0F5EF, lCard = 0xFFFFFFFF, lCardElev = 0xFFE3ECE1,
            lTileOff = 0xFFDCE6D9, lTileOn = 0xFFB6DEB1, lOnTileOn = 0xFF123612, lOnTileOff = 0xFF2A3629,
            lSecCont = 0xFFDCE9D9, lOnSecCont = 0xFF1E361D, lAccent = 0xFF3C6E3B, lOnAccent = 0xFFFFFFFF,
            lText = 0xFF181D17, lSubtext = 0xFF4F5A4E, lOutline = 0xFFC2CEC0,
            dBg = 0xFF111510, dCard = 0xFF1B211A, dCardElev = 0xFF252E24,
            dTileOff = 0xFF263025, dTileOn = 0xFFB6DEB1, dOnTileOn = 0xFF123612, dOnTileOff = 0xFFE2ECE0,
            dSecCont = 0xFF2B3D29, dOnSecCont = 0xFFD5EBD2, dAccent = 0xFFB6DEB1, dOnAccent = 0xFF123612,
            dText = 0xFFE4ECE2, dSubtext = 0xFFA5B5A2, dOutline = 0xFF3C493A
        ),
        // 5. Pêssego Solar
        buildPalette(
            id = "pessego_solar", name = "Pêssego Solar", seed = 0xF59F76,
            lBg = 0xFFFDF2EC, lCard = 0xFFFFFFFF, lCardElev = 0xFFF8E5DB,
            lTileOff = 0xFFF2DDD2, lTileOn = 0xFFFFC8AE, lOnTileOn = 0xFF4A1D06, lOnTileOff = 0xFF3E2C23,
            lSecCont = 0xFFFAE0D2, lOnSecCont = 0xFF442211, lAccent = 0xFFAA4E22, lOnAccent = 0xFFFFFFFF,
            lText = 0xFF221915, lSubtext = 0xFF665147, lOutline = 0xFFDFC4B7,
            dBg = 0xFF18120F, dCard = 0xFF251B16, dCardElev = 0xFF32251E,
            dTileOff = 0xFF34261F, dTileOn = 0xFFFFC4A8, dOnTileOn = 0xFF4A1D06, dOnTileOff = 0xFFF3E4DC,
            dSecCont = 0xFF472C1E, dOnSecCont = 0xFFFFDBC9, dAccent = 0xFFFFC4A8, dOnAccent = 0xFF4A1D06,
            dText = 0xFFF4E6DF, dSubtext = 0xFFC2AAA0, dOutline = 0xFF543F35
        ),
        // 6. Rosa Quartzo
        buildPalette(
            id = "rosa_quartzo", name = "Rosa Quartzo", seed = 0xEB8FB2,
            lBg = 0xFFFDF0F5, lCard = 0xFFFFFFFF, lCardElev = 0xFFF7E1EA,
            lTileOff = 0xFFF0D9E3, lTileOn = 0xFFFFC2DA, lOnTileOn = 0xFF4E102B, lOnTileOff = 0xFF3F2932,
            lSecCont = 0xFFF9DCE8, lOnSecCont = 0xFF47182C, lAccent = 0xFFA53B68, lOnAccent = 0xFFFFFFFF,
            lText = 0xFF22171C, lSubtext = 0xFF664E59, lOutline = 0xFFDEC1CE,
            dBg = 0xFF171014, dCard = 0xFF241A1F, dCardElev = 0xFF31232A,
            dTileOff = 0xFF33242C, dTileOn = 0xFFFFBBD6, dOnTileOn = 0xFF4D102A, dOnTileOff = 0xFFF2E2E9,
            dSecCont = 0xFF472233, dOnSecCont = 0xFFFFD8E7, dAccent = 0xFFFFBBD6, dOnAccent = 0xFF4D102A,
            dText = 0xFFF3E4EB, dSubtext = 0xFFC0A3B0, dOutline = 0xFF523B46
        ),
        // 7. Orquídea Suave
        buildPalette(
            id = "orquidea_suave", name = "Orquídea Suave", seed = 0xBA82E8,
            lBg = 0xFFF5EFFB, lCard = 0xFFFFFFFF, lCardElev = 0xFFEBDEF6,
            lTileOff = 0xFFE5D7F2, lTileOn = 0xFFDEC0FF, lOnTileOn = 0xFF36115B, lOnTileOff = 0xFF352842,
            lSecCont = 0xFFEBDCFB, lOnSecCont = 0xFF31194A, lAccent = 0xFF723DA8, lOnAccent = 0xFFFFFFFF,
            lText = 0xFF1D1724, lSubtext = 0xFF5C4E6B, lOutline = 0xFFCFC0DE,
            dBg = 0xFF14101A, dCard = 0xFF201A28, dCardElev = 0xFF2B2336,
            dTileOff = 0xFF2D2438, dTileOn = 0xFFDCBCFF, dOnTileOn = 0xFF35105A, dOnTileOff = 0xFFECE2F5,
            dSecCont = 0xFF3D2754, dOnSecCont = 0xFFEFDBFF, dAccent = 0xFFDCBCFF, dOnAccent = 0xFF35105A,
            dText = 0xFFEDE4F5, dSubtext = 0xFFB6A5C7, dOutline = 0xFF4B3D5C
        ),
        // 8. Limão Siciliano
        buildPalette(
            id = "limao_siciliano", name = "Limão Siciliano", seed = 0xD7C74B,
            lBg = 0xFFF8F6E8, lCard = 0xFFFFFFFF, lCardElev = 0xFFF0ECCF,
            lTileOff = 0xFFE9E4C5, lTileOn = 0xFFEEE087, lOnTileOn = 0xFF362F00, lOnTileOff = 0xFF373521,
            lSecCont = 0xFFF2ECC4, lOnSecCont = 0xFF342E08, lAccent = 0xFF6B600C, lOnAccent = 0xFFFFFFFF,
            lText = 0xFF1D1C14, lSubtext = 0xFF5C5941, lOutline = 0xFFD1CCA9,
            dBg = 0xFF14140D, dCard = 0xFF212016, dCardElev = 0xFF2C2A1E,
            dTileOff = 0xFF2E2C1F, dTileOn = 0xFFE6D77B, dOnTileOn = 0xFF342D00, dOnTileOff = 0xFFEEECE0,
            dSecCont = 0xFF3D3919, dOnSecCont = 0xFFF5EBAA, dAccent = 0xFFE6D77B, dOnAccent = 0xFF342D00,
            dText = 0xFFECEAE0, dSubtext = 0xFFB5B29A, dOutline = 0xFF4A4733
        ),
        // 9. Coral Suave
        buildPalette(
            id = "coral_suave", name = "Coral Suave", seed = 0xED7B72,
            lBg = 0xFFFDF1F0, lCard = 0xFFFFFFFF, lCardElev = 0xFFF8E2E0,
            lTileOff = 0xFFF2D9D6, lTileOn = 0xFFFFBCB6, lOnTileOn = 0xFF4E1410, lOnTileOff = 0xFF3E2927,
            lSecCont = 0xFFFADDD9, lOnSecCont = 0xFF471B17, lAccent = 0xFFA63D36, lOnAccent = 0xFFFFFFFF,
            lText = 0xFF221817, lSubtext = 0xFF664F4D, lOutline = 0xFFDEC1BE,
            dBg = 0xFF181110, dCard = 0xFF251A19, dCardElev = 0xFF322422,
            dTileOff = 0xFF342523, dTileOn = 0xFFFFB5AE, dOnTileOn = 0xFF4E1410, dOnTileOff = 0xFFF3E2E0,
            dSecCont = 0xFF4A2522, dOnSecCont = 0xFFFFD8D4, dAccent = 0xFFFFB5AE, dOnAccent = 0xFF4E1410,
            dText = 0xFFF4E4E2, dSubtext = 0xFFC2A6A3, dOutline = 0xFF543D3B
        ),
        // 10. Água Marinha
        buildPalette(
            id = "agua_marinha", name = "Água Marinha", seed = 0x45C0D6,
            lBg = 0xFFECF6F8, lCard = 0xFFFFFFFF, lCardElev = 0xFFDAEEF2,
            lTileOff = 0xFFD2E7EC, lTileOn = 0xFF9AE3EF, lOnTileOn = 0xFF00363E, lOnTileOff = 0xFF213538,
            lSecCont = 0xFFCFEBF0, lOnSecCont = 0xFF10363D, lAccent = 0xFF0E6F7E, lOnAccent = 0xFFFFFFFF,
            lText = 0xFF141D1F, lSubtext = 0xFF475C61, lOutline = 0xFFB4CFD4,
            dBg = 0xFF0E1517, dCard = 0xFF182326, dCardElev = 0xFF213034,
            dTileOff = 0xFF223236, dTileOn = 0xFF92E0EC, dOnTileOn = 0xFF00363E, dOnTileOff = 0xFFDCEDF0,
            dSecCont = 0xFF1B3C42, dOnSecCont = 0xFFC2F0F7, dAccent = 0xFF92E0EC, dOnAccent = 0xFF00363E,
            dText = 0xFFE0EEF0, dSubtext = 0xFF9CB7BC, dOutline = 0xFF344B50
        ),
        // 11. Âmbar Dourado
        buildPalette(
            id = "ambar_dourado", name = "Âmbar Dourado", seed = 0xE6AD4C,
            lBg = 0xFFFBF4E9, lCard = 0xFFFFFFFF, lCardElev = 0xFFF5E8D2,
            lTileOff = 0xFFEEE0C7, lTileOn = 0xFFFFD996, lOnTileOn = 0xFF402900, lOnTileOff = 0xFF3A3020,
            lSecCont = 0xFFF6E4C4, lOnSecCont = 0xFF3B2806, lAccent = 0xFF8C600E, lOnAccent = 0xFFFFFFFF,
            lText = 0xFF201B14, lSubtext = 0xFF615543, lOutline = 0xFFD9C9AD,
            dBg = 0xFF16130D, dCard = 0xFF231E15, dCardElev = 0xFF2F281C,
            dTileOff = 0xFF312A1E, dTileOn = 0xFFF7CE82, dOnTileOn = 0xFF3E2800, dOnTileOff = 0xFFF1E8DA,
            dSecCont = 0xFF423217, dOnSecCont = 0xFFFFE4B5, dAccent = 0xFFF7CE82, dOnAccent = 0xFF3E2800,
            dText = 0xFFF2EADF, dSubtext = 0xFFBDB09C, dOutline = 0xFF4F4332
        ),
        // 12. Pistache Fresco
        buildPalette(
            id = "pistache_fresco", name = "Pistache Fresco", seed = 0x9FC763,
            lBg = 0xFFF2F6EB, lCard = 0xFFFFFFFF, lCardElev = 0xFFE5EED7,
            lTileOff = 0xFFDDE7CE, lTileOn = 0xFFC8E698, lOnTileOn = 0xFF1E3600, lOnTileOff = 0xFF2D3620,
            lSecCont = 0xFFE0ECCD, lOnSecCont = 0xFF23360B, lAccent = 0xFF4C6E19, lOnAccent = 0xFFFFFFFF,
            lText = 0xFF191E14, lSubtext = 0xFF515B43, lOutline = 0xFFC3CEB1,
            dBg = 0xFF12150E, dCard = 0xFF1D2217, dCardElev = 0xFF272F1F,
            dTileOff = 0xFF293121, dTileOn = 0xFFC4E393, dOnTileOn = 0xFF1D3500, dOnTileOff = 0xFFE5EDE0,
            dSecCont = 0xFF32401E, dOnSecCont = 0xFFDDF2BA, dAccent = 0xFFC4E393, dOnAccent = 0xFF1D3500,
            dText = 0xFFE6EEE0, dSubtext = 0xFFAAB69B, dOutline = 0xFF404C34
        ),
        // 13. Azul Índigo
        buildPalette(
            id = "azul_indigo", name = "Azul Índigo", seed = 0x526AD4,
            lBg = 0xFFECEFF9, lCard = 0xFFFFFFFF, lCardElev = 0xFFDDE3F6,
            lTileOff = 0xFFD5DCF0, lTileOn = 0xFFB0C0FF, lOnTileOn = 0xFF0E2068, lOnTileOff = 0xFF232B45,
            lSecCont = 0xFFD6DDF7, lOnSecCont = 0xFF162457, lAccent = 0xFF354CB5, lOnAccent = 0xFFFFFFFF,
            lText = 0xFF161926, lSubtext = 0xFF4B536E, lOutline = 0xFFBAC3E0,
            dBg = 0xFF0E111B, dCard = 0xFF181D2C, dCardElev = 0xFF22293D,
            dTileOff = 0xFF232A3F, dTileOn = 0xFFB0C0FF, dOnTileOn = 0xFF0E2068, dOnTileOff = 0xFFE0E5F5,
            dSecCont = 0xFF24315C, dOnSecCont = 0xFFD8E0FF, dAccent = 0xFFB0C0FF, dOnAccent = 0xFF0E2068,
            dText = 0xFFE3E7F5, dSubtext = 0xFFA1ABC8, dOutline = 0xFF394360
        ),
        // 14. Ameixa Pastel
        buildPalette(
            id = "ameixa_pastel", name = "Ameixa Pastel", seed = 0xA86AA8,
            lBg = 0xFFF7EFF7, lCard = 0xFFFFFFFF, lCardElev = 0xFFEDE0ED,
            lTileOff = 0xFFE7D8E7, lTileOn = 0xFFE8B8E8, lOnTileOn = 0xFF421042, lOnTileOff = 0xFF3B283B,
            lSecCont = 0xFFEDD9ED, lOnSecCont = 0xFF3C193C, lAccent = 0xFF7D3B7D, lOnAccent = 0xFFFFFFFF,
            lText = 0xFF201720, lSubtext = 0xFF614D61, lOutline = 0xFFD4C0D4,
            dBg = 0xFF151015, dCard = 0xFF221A22, dCardElev = 0xFF2E232E,
            dTileOff = 0xFF302430, dTileOn = 0xFFE5B4E5, dOnTileOn = 0xFF410F41, dOnTileOff = 0xFFEEE0EE,
            dSecCont = 0xFF442644, dOnSecCont = 0xFFF5D8F5, dAccent = 0xFFE5B4E5, dOnAccent = 0xFF410F41,
            dText = 0xFFEFE2EF, dSubtext = 0xFFBA9FBA, dOutline = 0xFF4E3B4E
        ),
        // 15. Ciano Glacial
        buildPalette(
            id = "ciano_glacial", name = "Ciano Glacial", seed = 0x62C9D9,
            lBg = 0xFFEEF7F9, lCard = 0xFFFFFFFF, lCardElev = 0xFFDFEFF2,
            lTileOff = 0xFFD7E8EC, lTileOn = 0xFFA2E8F2, lOnTileOn = 0xFF00373E, lOnTileOff = 0xFF22363A,
            lSecCont = 0xFFD4ECF0, lOnSecCont = 0xFF13363B, lAccent = 0xFF156E7A, lOnAccent = 0xFFFFFFFF,
            lText = 0xFF151E20, lSubtext = 0xFF485D61, lOutline = 0xFFB8D1D6,
            dBg = 0xFF0D1517, dCard = 0xFF172225, dCardElev = 0xFF212F33,
            dTileOff = 0xFF223136, dTileOn = 0xFF9BE4EF, dOnTileOn = 0xFF00373E, dOnTileOff = 0xFFDFEEF0,
            dSecCont = 0xFF1B3C42, dOnSecCont = 0xFFC5F2F8, dAccent = 0xFF9BE4EF, dOnAccent = 0xFF00373E,
            dText = 0xFFE1EEF0, dSubtext = 0xFF9DB8BD, dOutline = 0xFF344B50
        ),
        // 16. Terracota Calma
        buildPalette(
            id = "terracota_calma", name = "Terracota Calma", seed = 0xCC7B5D,
            lBg = 0xFFF9F1EE, lCard = 0xFFFFFFFF, lCardElev = 0xFFF1E2DC,
            lTileOff = 0xFFEAD9D2, lTileOn = 0xFFF4C0AE, lOnTileOn = 0xFF471C0B, lOnTileOff = 0xFF3B2B25,
            lSecCont = 0xFFF2DDD5, lOnSecCont = 0xFF402014, lAccent = 0xFF93482B, lOnAccent = 0xFFFFFFFF,
            lText = 0xFF201916, lSubtext = 0xFF61504A, lOutline = 0xFFD6C1B9,
            dBg = 0xFF17110F, dCard = 0xFF241B18, dCardElev = 0xFF302420,
            dTileOff = 0xFF322521, dTileOn = 0xFFF0BCA9, dOnTileOn = 0xFF461B0A, dOnTileOff = 0xFFF0E2DC,
            dSecCont = 0xFF45291E, dOnSecCont = 0xFFFCDCD0, dAccent = 0xFFF0BCA9, dOnAccent = 0xFF461B0A,
            dText = 0xFFF1E4DF, dSubtext = 0xFFBEA79F, dOutline = 0xFF513F38
        ),
        // 17. Verde Floresta
        buildPalette(
            id = "verde_floresta", name = "Verde Floresta", seed = 0x459C68,
            lBg = 0xFFECF5EF, lCard = 0xFFFFFFFF, lCardElev = 0xFFDCEBE1,
            lTileOff = 0xFFD4E5DA, lTileOn = 0xFF9CE0B6, lOnTileOn = 0xFF00391D, lOnTileOff = 0xFF213629,
            lSecCont = 0xFFCFE9D8, lOnSecCont = 0xFF103820, lAccent = 0xFF1B703D, lOnAccent = 0xFFFFFFFF,
            lText = 0xFF141E18, lSubtext = 0xFF475C4F, lOutline = 0xFFB5CFBF,
            dBg = 0xFF0E1611, dCard = 0xFF18241C, dCardElev = 0xFF213127,
            dTileOff = 0xFF223328, dTileOn = 0xFF95DCA8, dOnTileOn = 0xFF00391B, dOnTileOff = 0xFFDCEEE2,
            dSecCont = 0xFF1E3E2A, dOnSecCont = 0xFFC4F2D3, dAccent = 0xFF95DCA8, dOnAccent = 0xFF00391B,
            dText = 0xFFE0EFE5, dSubtext = 0xFF9CB8A6, dOutline = 0xFF344C3D
        ),
        // 18. Café com Leite
        buildPalette(
            id = "cafe_com_leite", name = "Café com Leite", seed = 0xA88A72,
            lBg = 0xFFF5F1ED, lCard = 0xFFFFFFFF, lCardElev = 0xFFEBE4DD,
            lTileOff = 0xFFE4DCD4, lTileOn = 0xFFDFC7B3, lOnTileOn = 0xFF3A2615, lOnTileOff = 0xFF362E27,
            lSecCont = 0xFFECE2D9, lOnSecCont = 0xFF36271A, lAccent = 0xFF70543E, lOnAccent = 0xFFFFFFFF,
            lText = 0xFF1E1A17, lSubtext = 0xFF5D534B, lOutline = 0xFFCFC4BA,
            dBg = 0xFF141210, dCard = 0xFF201D1A, dCardElev = 0xFF2B2723,
            dTileOff = 0xFF2D2925, dTileOn = 0xFFDBC3AF, dOnTileOn = 0xFF392514, dOnTileOff = 0xFFEDE6DF,
            dSecCont = 0xFF3D3127, dOnSecCont = 0xFFF2DFCF, dAccent = 0xFFDBC3AF, dOnAccent = 0xFF392514,
            dText = 0xFFEEE8E2, dSubtext = 0xFFB8ACA2, dOutline = 0xFF4B423B
        ),
        // 19. Azul Ardósia
        buildPalette(
            id = "azul_ardosia", name = "Azul Ardósia", seed = 0x67809F,
            lBg = 0xFFEEF2F6, lCard = 0xFFFFFFFF, lCardElev = 0xFFE1E8F0,
            lTileOff = 0xFFD9E1EA, lTileOn = 0xFFB8CDE8, lOnTileOn = 0xFF152940, lOnTileOff = 0xFF28313B,
            lSecCont = 0xFFDAE4EF, lOnSecCont = 0xFF1E2F42, lAccent = 0xFF415B78, lOnAccent = 0xFFFFFFFF,
            lText = 0xFF171C21, lSubtext = 0xFF4F5A66, lOutline = 0xFFC0CAD6,
            dBg = 0xFF101317, dCard = 0xFF1B2026, dCardElev = 0xFF252C34,
            dTileOff = 0xFF262E37, dTileOn = 0xFFB4CAE6, dOnTileOn = 0xFF15283E, dOnTileOff = 0xFFE2E8F0,
            dSecCont = 0xFF293645, dOnSecCont = 0xFFD6E5F7, dAccent = 0xFFB4CAE6, dOnAccent = 0xFF15283E,
            dText = 0xFFE4EAF0, dSubtext = 0xFFA4B0BD, dOutline = 0xFF3C4752
        ),
        // 20. Magenta Framboesa
        buildPalette(
            id = "magenta_framboesa", name = "Magenta Framboesa", seed = 0xD96A9A,
            lBg = 0xFFFBF0F4, lCard = 0xFFFFFFFF, lCardElev = 0xFFF5E0E8,
            lTileOff = 0xFFEED8E0, lTileOn = 0xFFFFB8D4, lOnTileOn = 0xFF4F0E2B, lOnTileOff = 0xFF3D2730,
            lSecCont = 0xFFF7DAE5, lOnSecCont = 0xFF48172B, lAccent = 0xFFA03262, lOnAccent = 0xFFFFFFFF,
            lText = 0xFF21161B, lSubtext = 0xFF644D57, lOutline = 0xFFDCBFC9,
            dBg = 0xFF171013, dCard = 0xFF241A1E, dCardElev = 0xFF312329,
            dTileOff = 0xFF33242B, dTileOn = 0xFFFFB2D0, dOnTileOn = 0xFF4F0E2A, dOnTileOff = 0xFFF2E2E8,
            dSecCont = 0xFF472031, dOnSecCont = 0xFFFFD8E6, dAccent = 0xFFFFB2D0, dOnAccent = 0xFF4F0E2A,
            dText = 0xFFF3E4EA, dSubtext = 0xFFC0A2AE, dOutline = 0xFF523A44
        ),
        // 21. Areia Quente
        buildPalette(
            id = "areia_quente", name = "Areia Quente", seed = 0xD1B68E,
            lBg = 0xFFF7F3ED, lCard = 0xFFFFFFFF, lCardElev = 0xFFEEE8DD,
            lTileOff = 0xFFE7E0D4, lTileOn = 0xFFEAD4AF, lOnTileOn = 0xFF3C2A0E, lOnTileOff = 0xFF363026,
            lSecCont = 0xFFF0E6D7, lOnSecCont = 0xFF382B16, lAccent = 0xFF7A613B, lOnAccent = 0xFFFFFFFF,
            lText = 0xFF1F1B16, lSubtext = 0xFF5E564A, lOutline = 0xFFD2C9BA,
            dBg = 0xFF15130F, dCard = 0xFF211E18, dCardElev = 0xFF2D2921,
            dTileOff = 0xFF2F2B23, dTileOn = 0xFFE6CFA9, dOnTileOn = 0xFF3B290D, dOnTileOff = 0xFFEEE9E0,
            dSecCont = 0xFF403524, dOnSecCont = 0xFFF5E6CC, dAccent = 0xFFE6CFA9, dOnAccent = 0xFF3B290D,
            dText = 0xFFEEEAE2, dSubtext = 0xFFB9B0A0, dOutline = 0xFF4D4639
        ),
        // 22. Grafite Minimal
        buildPalette(
            id = "grafite_minimal", name = "Grafite Minimal", seed = 0x80868B,
            lBg = 0xFFF1F3F4, lCard = 0xFFFFFFFF, lCardElev = 0xFFE5E8EB,
            lTileOff = 0xFFDDE1E4, lTileOn = 0xFFC5CCD3, lOnTileOn = 0xFF181C20, lOnTileOff = 0xFF2D3135,
            lSecCont = 0xFFE0E3E7, lOnSecCont = 0xFF1F2327, lAccent = 0xFF474E56, lOnAccent = 0xFFFFFFFF,
            lText = 0xFF191C1F, lSubtext = 0xFF545B62, lOutline = 0xFFC5CBD0,
            dBg = 0xFF111214, dCard = 0xFF1C1E21, dCardElev = 0xFF26292D,
            dTileOff = 0xFF282B30, dTileOn = 0xFFC5CCD3, dOnTileOn = 0xFF181C20, dOnTileOff = 0xFFE4E7EA,
            dSecCont = 0xFF30343A, dOnSecCont = 0xFFE2E6EA, dAccent = 0xFFC5CCD3, dOnAccent = 0xFF181C20,
            dText = 0xFFE6E9EC, dSubtext = 0xFFA5ACB3, dOutline = 0xFF41464D
        ),
        // 23. Esmeralda Suave
        buildPalette(
            id = "esmeralda_suave", name = "Esmeralda Suave", seed = 0x2FAF95,
            lBg = 0xFFECF6F4, lCard = 0xFFFFFFFF, lCardElev = 0xFFDCEEE9,
            lTileOff = 0xFFD3E8E2, lTileOn = 0xFF93E3D0, lOnTileOn = 0xFF00372E, lOnTileOff = 0xFF1F3530,
            lSecCont = 0xFFCEEBE4, lOnSecCont = 0xFF0D372F, lAccent = 0xFF006D5C, lOnAccent = 0xFFFFFFFF,
            lText = 0xFF141E1C, lSubtext = 0xFF465C57, lOutline = 0xFFB3D1CA,
            dBg = 0xFF0D1614, dCard = 0xFF172421, dCardElev = 0xFF20312D,
            dTileOff = 0xFF21332F, dTileOn = 0xFF8CDCCB, dOnTileOn = 0xFF00372E, dOnTileOff = 0xFFDCEDE9,
            dSecCont = 0xFF193E37, dOnSecCont = 0xFFBDF2E6, dAccent = 0xFF8CDCCB, dOnAccent = 0xFF00372E,
            dText = 0xFFE0EFEA, dSubtext = 0xFF9BB8B1, dOutline = 0xFF334C46
        ),
        // 24. Pôr do Sol
        buildPalette(
            id = "por_do_sol", name = "Pôr do Sol", seed = 0xF08B63,
            lBg = 0xFFFDF2EC, lCard = 0xFFFFFFFF, lCardElev = 0xFFF8E3D9,
            lTileOff = 0xFFF2DAD0, lTileOn = 0xFFFFC1A3, lOnTileOn = 0xFF4C1B05, lOnTileOff = 0xFF3E2A22,
            lSecCont = 0xFFFADED0, lOnSecCont = 0xFF461F0E, lAccent = 0xFFB04A20, lOnAccent = 0xFFFFFFFF,
            lText = 0xFF221814, lSubtext = 0xFF664F45, lOutline = 0xFFDFC1B4,
            dBg = 0xFF18110E, dCard = 0xFF251A16, dCardElev = 0xFF32241E,
            dTileOff = 0xFF34251F, dTileOn = 0xFFFFBB99, dOnTileOn = 0xFF4C1B05, dOnTileOff = 0xFFF3E2DA,
            dSecCont = 0xFF49291B, dOnSecCont = 0xFFFFD9C7, dAccent = 0xFFFFBB99, dOnAccent = 0xFF4C1B05,
            dText = 0xFFF4E4DD, dSubtext = 0xFFC2A79B, dOutline = 0xFF543E34
        )
    )

    val defaultPalette: ExpressivePalette = palettes.first()

    fun getById(id: String?): ExpressivePalette =
        palettes.firstOrNull { it.id == id } ?: defaultPalette

    /**
     * HSV circular hue-first perceptual matching against the 24 pastel palettes.
     * Prevents dark/navy blue colors from drifting into green/mint palettes due to RGB green-weighting.
     */
    fun findClosestPalette(colorInt: Int): ExpressivePalette {
        val inHsv = FloatArray(3)
        android.graphics.Color.colorToHSV(colorInt or 0xFF000000.toInt(), inHsv)
        val inH = inHsv[0]
        val inS = inHsv[1]

        // Nearly achromatic wallpapers -> pick Grafite Minimal directly
        if (inS < 0.11f) {
            return getById("grafite_minimal")
        }

        val palHsv = FloatArray(3)
        return palettes.minByOrNull { palette ->
            android.graphics.Color.colorToHSV(palette.seedHex or 0xFF000000.toInt(), palHsv)
            val pH = palHsv[0]
            val pS = palHsv[1]

            // Penalize matching a saturated color against Grafite Minimal
            if (pS < 0.10f) return@minByOrNull 999f

            val rawDiff = kotlin.math.abs(inH - pH)
            val hueDiff = kotlin.math.min(rawDiff, 360f - rawDiff) // 0..180
            val satDiff = kotlin.math.abs(inS - pS) * 40f // moderate tie-breaker (0..40)

            hueDiff * 2.2f + satDiff
        } ?: defaultPalette
    }
}

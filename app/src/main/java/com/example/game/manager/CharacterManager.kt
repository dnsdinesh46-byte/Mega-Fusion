package com.example.game.manager

import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.game.model.CreatureDefinition
import com.example.game.model.CreatureSkinItem
import com.example.game.model.GameMode
import com.example.game.model.GameThemeItem
import kotlin.random.Random

/**
 * CharacterManager: Owns the 11 original Brainrot-inspired evolution stages,
 * drop spawn weighting, unlockable skins, arena moods/themes, and mode artwork.
 */
object CharacterManager {

    const val MAX_STAGE = 10 // 0..10 = 11 creatures

    val evolutions: List<CreatureDefinition> = listOf(
        CreatureDefinition(
            stage = 0,
            name = "Spudling",
            title = "Tiny Potato Creature",
            personality = "Blinks one eye at a time. Zero thoughts, maximum vibes.",
            radius = 34f,
            baseScore = 10,
            primaryColor = Color(0xFFD99B52),
            secondaryColor = Color(0xFF9C6226),
            highlightColor = Color(0xFFFFE0B2),
            accentColor = Color(0xFF66BB6A),
            eyeStyle = 0
        ),
        CreatureDefinition(
            stage = 1,
            name = "Berrybloop",
            title = "Strawberry Monster",
            personality = "Sweet on the outside, chaotic sugar goblin inside.",
            radius = 42f,
            baseScore = 25,
            primaryColor = Color(0xFFFF3860),
            secondaryColor = Color(0xFFB71C3A),
            highlightColor = Color(0xFFFF9EB1),
            accentColor = Color(0xFF4CAF50),
            eyeStyle = 1
        ),
        CreatureDefinition(
            stage = 2,
            name = "Nana-Boing",
            title = "Banana Buddy",
            personality = "Bounces 30% higher when nobody is looking.",
            radius = 50f,
            baseScore = 50,
            primaryColor = Color(0xFFFFE033),
            secondaryColor = Color(0xFFD99B00),
            highlightColor = Color(0xFFFFF9C4),
            accentColor = Color(0xFF6D4C41),
            eyeStyle = 2
        ),
        CreatureDefinition(
            stage = 3,
            name = "Zestzilla",
            title = "Orange Beast",
            personality = "Loud, tangy, and always ready to rumble.",
            radius = 59f,
            baseScore = 90,
            primaryColor = Color(0xFFFF7A1A),
            secondaryColor = Color(0xFFC84300),
            highlightColor = Color(0xFFFFCC80),
            accentColor = Color(0xFF2E7D32),
            eyeStyle = 3
        ),
        CreatureDefinition(
            stage = 4,
            name = "Pina-Knight",
            title = "Pineapple Warrior",
            personality = "Defends the glass arena with spiky tropical honor.",
            radius = 69f,
            baseScore = 150,
            primaryColor = Color(0xFFFFC107),
            secondaryColor = Color(0xFFC67C00),
            highlightColor = Color(0xFFFFF176),
            accentColor = Color(0xFF00BFA5),
            eyeStyle = 4
        ),
        CreatureDefinition(
            stage = 5,
            name = "Coco-Rex",
            title = "Coconut King",
            personality = "Wears a tiny crown. Refuses to crack under pressure.",
            radius = 76f,
            baseScore = 240,
            primaryColor = Color(0xFF8D5524),
            secondaryColor = Color(0xFF4E2A0E),
            highlightColor = Color(0xFFD7A87E),
            accentColor = Color(0xFFFFD54F),
            eyeStyle = 5
        ),
        CreatureDefinition(
            stage = 6,
            name = "Melon-Chomp",
            title = "Watermelon Monster",
            personality = "Chomps through gravity with juicy summer energy.",
            radius = 88f,
            baseScore = 380,
            primaryColor = Color(0xFF1DB954),
            secondaryColor = Color(0xFF0A662B),
            highlightColor = Color(0xFFA5F7BE),
            accentColor = Color(0xFFFF4068),
            eyeStyle = 6
        ),
        CreatureDefinition(
            stage = 7,
            name = "Drago-Fury",
            title = "Dragon Fruit Beast",
            personality = "Breathes neon lime confetti when excited.",
            radius = 101f,
            baseScore = 600,
            primaryColor = Color(0xFFE91E8C),
            secondaryColor = Color(0xFF8E0B52),
            highlightColor = Color(0xFFFF85CA),
            accentColor = Color(0xFF76FF03),
            eyeStyle = 7
        ),
        CreatureDefinition(
            stage = 8,
            name = "Prismo-Blob",
            title = "Rainbow Fusion Creature",
            personality = "Pure jelly prism energy humming in 7 colors.",
            radius = 115f,
            baseScore = 950,
            primaryColor = Color(0xFF00D2FF),
            secondaryColor = Color(0xFF8E2DE2),
            highlightColor = Color(0xFFFFFFFF),
            accentColor = Color(0xFFFFEB3B),
            eyeStyle = 8
        ),
        CreatureDefinition(
            stage = 9,
            name = "Hyper-Brainz",
            title = "Ultra Mega Brainrot",
            personality = "1000 IQ cosmic meme overlord crackling with plasma.",
            radius = 131f,
            baseScore = 1500,
            primaryColor = Color(0xFF6C2BFF),
            secondaryColor = Color(0xFF1A0066),
            highlightColor = Color(0xFF80F8FF),
            accentColor = Color(0xFF00E5FF),
            eyeStyle = 9
        ),
        CreatureDefinition(
            stage = 10,
            name = "OMEGA BOSS",
            title = "LEGENDARY MEGA FUSION BOSS",
            personality = "The supreme celestial fusion titan! Two together trigger a SUPERNOVA!",
            radius = 148f,
            baseScore = 2500,
            primaryColor = Color(0xFFFFB300),
            secondaryColor = Color(0xFFD500F9),
            highlightColor = Color(0xFFFFFDE7),
            accentColor = Color(0xFF00E5FF),
            eyeStyle = 10
        )
    )

    val themes: List<GameThemeItem> = listOf(
        GameThemeItem(
            id = "candy_sky",
            name = "Candy Sky",
            subtitle = "Pastel clouds & floating islands",
            cost = 0,
            bgDrawableRes = R.drawable.img_bg_candy_sky_1797352000219,
            containerTint = Color(0x38FFFFFF),
            containerBorder = Color(0xCCFFF8F0),
            topGlow = Color(0x66FFB5E8),
            floorColor = Color(0x55FF80AB)
        ),
        GameThemeItem(
            id = "sunset_galaxy",
            name = "Sunset Galaxy",
            subtitle = "Dreamy sunset clouds & stardust",
            cost = 0,
            bgDrawableRes = R.drawable.img_mood_sunset_galaxy,
            containerTint = Color(0x422B104E),
            containerBorder = Color(0xCCFF8A65),
            topGlow = Color(0x66FF4081),
            floorColor = Color(0x66FF6E40)
        ),
        GameThemeItem(
            id = "sakura_dream",
            name = "Sakura Blossom",
            subtitle = "Sunlit petals & golden lanterns",
            cost = 150,
            bgDrawableRes = R.drawable.img_mood_sakura_dream,
            containerTint = Color(0x38FFE4EC),
            containerBorder = Color(0xCCFF80AB),
            topGlow = Color(0x66FFD54F),
            floorColor = Color(0x55F48FB1)
        ),
        GameThemeItem(
            id = "neon_arcade",
            name = "Cosmic Aurora",
            subtitle = "Glowing twilight crystals & stars",
            cost = 200,
            bgDrawableRes = R.drawable.img_bg_neon_arcade_1797352000197,
            containerTint = Color(0x451D0E42),
            containerBorder = Color(0xCC9D4EDD),
            topGlow = Color(0x6600E5FF),
            floorColor = Color(0x667B2CBF)
        ),
        GameThemeItem(
            id = "tropical_lagoon",
            name = "Tropical Lagoon",
            subtitle = "Sunlit turquoise cove & bubbles",
            cost = 350,
            bgDrawableRes = R.drawable.img_bg_tropical_lagoon_1797352001968,
            containerTint = Color(0x36004D5B),
            containerBorder = Color(0xCC80DEEA),
            topGlow = Color(0x66FFF59D),
            floorColor = Color(0x5500ACC1)
        )
    )

    val skins: List<CreatureSkinItem> = listOf(
        CreatureSkinItem(
            id = "classic_gloss",
            name = "Glossy Toy",
            subtitle = "Rich 3D vinyl shine & candy shading",
            cost = 0,
            previewColor = Color(0xFFFFCA28)
        ),
        CreatureSkinItem(
            id = "neon_cyber",
            name = "Cyber Jelly",
            subtitle = "Electric neon rim-glow & luminous eyes",
            cost = 250,
            previewColor = Color(0xFF00E5FF)
        ),
        CreatureSkinItem(
            id = "pastel_plush",
            name = "Pastel Mochi",
            subtitle = "Soft marshmallow cream highlights",
            cost = 300,
            previewColor = Color(0xFFFF80AB)
        )
    )

    fun get(stage: Int): CreatureDefinition =
        evolutions[stage.coerceIn(0, MAX_STAGE)]

    fun themeById(id: String): GameThemeItem =
        themes.firstOrNull { it.id == id } ?: themes.first()

    fun skinById(id: String): CreatureSkinItem =
        skins.firstOrNull { it.id == id } ?: skins.first()

    fun modeArtworkRes(mode: GameMode): Int = when (mode) {
        GameMode.CLASSIC -> R.drawable.img_bg_candy_sky_1797352000219
        GameMode.TIME_CHALLENGE -> R.drawable.img_bg_neon_arcade_1797352000197
        GameMode.ZERO_G -> R.drawable.img_mode_zerog_bubble
        GameMode.FEVER_BLITZ -> R.drawable.img_mode_fever_blitz
        GameMode.ZEN -> R.drawable.img_bg_tropical_lagoon_1797352001968
        GameMode.CHALLENGE -> R.drawable.img_hero_fusion_island_1797353339694
    }

    /**
     * Generates a fun, balanced upcoming drop stage (only early tiers 0..4),
     * gradually expanding up to stage 4 as the player achieves higher stages in the match.
     */
    fun rollNextDropStage(highestStageInRun: Int, random: Random = Random): Int {
        val maxDrop = when {
            highestStageInRun >= 6 -> 4
            highestStageInRun >= 4 -> 3
            highestStageInRun >= 2 -> 2
            else -> 1
        }
        val roll = random.nextFloat()
        return when (maxDrop) {
            1 -> if (roll < 0.65f) 0 else 1
            2 -> when {
                roll < 0.44f -> 0
                roll < 0.78f -> 1
                else -> 2
            }
            3 -> when {
                roll < 0.34f -> 0
                roll < 0.64f -> 1
                roll < 0.86f -> 2
                else -> 3
            }
            else -> when {
                roll < 0.28f -> 0
                roll < 0.54f -> 1
                roll < 0.76f -> 2
                roll < 0.91f -> 3
                else -> 4
            }
        }
    }
}

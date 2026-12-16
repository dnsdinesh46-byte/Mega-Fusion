package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.game.manager.CharacterManager
import com.example.game.manager.GameManager
import com.example.game.manager.ProgressionManager
import com.example.game.model.AppScreen
import com.example.game.model.GameMode
import com.example.ui.components.CoinPill
import com.example.ui.components.CreatureAvatar
import com.example.ui.components.GlassIconButton
import com.example.ui.components.JuicyGameButton
import com.example.ui.components.LevelBadgePill
import com.example.ui.theme.FusionCyan
import com.example.ui.theme.FusionDeepViolet
import com.example.ui.theme.FusionMagenta
import com.example.ui.theme.FusionMint
import com.example.ui.theme.FusionPurple
import com.example.ui.theme.FusionSunGold
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun MainMenuScreen(gameManager: GameManager) {
    val progress by gameManager.progress.collectAsStateWithLifecycle()
    val theme = CharacterManager.themeById(progress.selectedThemeId)
    val canClaimDaily = ProgressionManager.canClaimDailyReward(progress)
    val hasClaimableMissions = progress.missions.any { !it.claimed && it.progress >= it.target } ||
        progress.achievements.any { !it.claimed && it.progress >= it.target }

    val infinite = rememberInfiniteTransition(label = "menu_anim")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "menu_phase"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.98f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
        label = "play_pulse"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed themed background artwork
        Image(
            painter = painterResource(id = theme.bgDrawableRes),
            contentDescription = stringResource(R.string.cd_game_background),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x5212052E), Color(0x1E12052E), Color(0x9C12052E))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ---- CLEAN TOP HUD BAR ----
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LevelBadgePill(
                        level = progress.level,
                        xpFraction = ProgressionManager.levelProgressFraction(progress)
                    )
                    CoinPill(coins = progress.coins)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlassIconButton(
                        icon = if (progress.settings.sfxEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = stringResource(R.string.cd_sound_toggle),
                        onClick = { gameManager.toggleQuickSound() },
                        testTag = "menu_sound_toggle",
                        tint = if (progress.settings.sfxEnabled) FusionCyan else Color.White.copy(alpha = 0.5f),
                        size = 42.dp
                    )
                    GlassIconButton(
                        icon = if (progress.settings.musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                        contentDescription = stringResource(R.string.cd_music_toggle),
                        onClick = { gameManager.toggleQuickMusic() },
                        testTag = "menu_music_toggle",
                        tint = if (progress.settings.musicEnabled) FusionSunGold else Color.White.copy(alpha = 0.5f),
                        size = 42.dp
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                        onClick = { gameManager.openSettings() },
                        testTag = "menu_settings_button",
                        size = 42.dp
                    )
                }
            }

            // ---- ILLUSTRATED HERO SHOWCASE CARD WITH ANIMATED MASCOTS ----
            HeroArtworkBanner(
                phase = phase,
                skinId = progress.selectedSkinId,
                bestScore = progress.bestScoreClassic
            )

            // ---- PRIMARY PLAY CTA ----
            JuicyGameButton(
                text = "PLAY NOW",
                icon = Icons.Rounded.PlayArrow,
                onClick = { gameManager.startGame(GameMode.CLASSIC) },
                testTag = "menu_play_button",
                topColor = FusionMint,
                bottomColor = Color(0xFF00A844),
                borderColor = Color(0xFFB9F6CA),
                textColor = FusionDeepViolet,
                height = 64.dp,
                fontSizeSp = 25,
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .scale(pulse)
            )

            // ---- COLORFUL ILLUSTRATED 4-MODE QUICK CAROUSEL ----
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "GAME MODES",
                        style = MaterialTheme.typography.labelLarge,
                        color = FusionSunGold
                    )
                    Text(
                        text = "View All ›",
                        style = MaterialTheme.typography.labelMedium,
                        color = FusionCyan,
                        modifier = Modifier
                            .testTag("menu_modes_button")
                            .clickable { gameManager.openModeSelector() }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(GameMode.entries) { mode ->
                        QuickModeArtCard(
                            mode = mode,
                            bestScore = progress.bestScoreFor(mode),
                            completedChallenges = progress.completedChallenges.size,
                            onClick = {
                                if (mode == GameMode.CHALLENGE) {
                                    gameManager.openModeSelector()
                                } else {
                                    gameManager.startGame(mode)
                                }
                            }
                        )
                    }
                }
            }

            // ---- SLEEK FLOATING GLASS BOTTOM DOCK ----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xDD271057), Color(0xDD1A0B3B))))
                    .border(
                        width = 1.6.dp,
                        brush = Brush.horizontalGradient(listOf(FusionCyan.copy(0.7f), FusionMagenta.copy(0.7f), FusionSunGold.copy(0.7f))),
                        shape = RoundedCornerShape(26.dp)
                    )
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockNavItem(
                    label = "Dex",
                    icon = Icons.Rounded.GridView,
                    accent = FusionCyan,
                    testTag = "menu_collection_button",
                    onClick = { gameManager.navigateTo(AppScreen.COLLECTION) }
                )
                DockNavItem(
                    label = "Daily",
                    icon = Icons.Rounded.CardGiftcard,
                    accent = FusionSunGold,
                    badgeDot = canClaimDaily,
                    testTag = "menu_daily_button",
                    onClick = { gameManager.openDailyRewards() }
                )
                DockNavItem(
                    label = "Quests",
                    icon = Icons.Rounded.Flag,
                    accent = FusionMagenta,
                    badgeDot = hasClaimableMissions,
                    testTag = "menu_missions_button",
                    onClick = { gameManager.navigateTo(AppScreen.MISSIONS) }
                )
                DockNavItem(
                    label = "Ranks",
                    icon = Icons.Rounded.Leaderboard,
                    accent = FusionMint,
                    testTag = "menu_leaderboard_button",
                    onClick = { gameManager.navigateTo(AppScreen.LEADERBOARD) }
                )
                DockNavItem(
                    label = "Themes",
                    icon = Icons.Rounded.Palette,
                    accent = Color(0xFFE0AAFF),
                    testTag = "menu_shop_button",
                    onClick = { gameManager.navigateTo(AppScreen.SHOP) }
                )
            }
        }
    }
}

@Composable
private fun HeroArtworkBanner(
    phase: Float,
    skinId: String,
    bestScore: Int
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(255.dp),
        contentAlignment = Alignment.Center
    ) {
        // Framed gorgeous illustrated Hero Island Artwork
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp)
                .shadow(18.dp, RoundedCornerShape(32.dp), ambientColor = FusionMagenta, spotColor = FusionCyan)
                .clip(RoundedCornerShape(32.dp))
                .border(
                    width = 3.dp,
                    brush = Brush.linearGradient(listOf(FusionCyan, FusionSunGold, FusionMagenta, FusionMint)),
                    shape = RoundedCornerShape(32.dp)
                )
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_fusion_island_1797353339694),
                contentDescription = "Mega Fusion Fantasy Island",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Soft bottom scrim for razor-sharp title legibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0x221A073D), Color(0x551A073D), Color(0xCC180638))
                        )
                    )
            )

            // Stylized Title & Subtitle inside banner
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp, start = 16.dp, end = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.game_title_top),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 38.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color(0xFF31065E),
                        modifier = Modifier.offset(y = 3.dp),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.game_title_top),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 38.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = FusionSunGold,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Brush.horizontalGradient(listOf(FusionMagenta, FusionPurple, FusionCyan)))
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.game_subtitle),
                            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.4.sp, fontSize = 12.sp),
                            color = Color.White
                        )
                    }
                    if (bestScore > 0) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xCC1B0A3E))
                                .border(1.2.dp, FusionSunGold, RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = FusionSunGold, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "$bestScore",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Animated 3D Mascots breaking out of the frame for dynamic depth!
        CreatureAvatar(
            stage = 10, // Omega Boss crowning top-center
            skinId = skinId,
            timeSec = phase,
            modifier = Modifier
                .size(82.dp)
                .align(Alignment.TopCenter)
                .offset(y = (-6f + sin(phase) * 6f).dp)
        )
        CreatureAvatar(
            stage = 6, // Melon-Chomp top-left
            skinId = skinId,
            timeSec = phase + 1.4f,
            modifier = Modifier
                .size(64.dp)
                .align(Alignment.TopStart)
                .offset(x = 8.dp, y = (16f + sin(phase + 1.4f) * 6f).dp)
        )
        CreatureAvatar(
            stage = 7, // Drago-Fury top-right
            skinId = skinId,
            timeSec = phase + 2.6f,
            modifier = Modifier
                .size(64.dp)
                .align(Alignment.TopEnd)
                .offset(x = (-8).dp, y = (16f + sin(phase + 2.6f) * 6f).dp)
        )
    }
}

@Composable
private fun QuickModeArtCard(
    mode: GameMode,
    bestScore: Int,
    completedChallenges: Int,
    onClick: () -> Unit
) {
    val accent = Color(mode.accentHex)
    val bgRes = when (mode) {
        GameMode.CLASSIC -> R.drawable.img_bg_candy_sky_1797352000219
        GameMode.TIME_CHALLENGE -> R.drawable.img_bg_neon_arcade_1797352000197
        GameMode.ZEN -> R.drawable.img_bg_tropical_lagoon_1797352001968
        GameMode.CHALLENGE -> R.drawable.img_hero_fusion_island_1797353339694
    }
    val icon = when (mode) {
        GameMode.CLASSIC -> Icons.Rounded.EmojiEvents
        GameMode.TIME_CHALLENGE -> Icons.Rounded.Timer
        GameMode.ZEN -> Icons.Rounded.SelfImprovement
        GameMode.CHALLENGE -> Icons.Rounded.Flag
    }
    val meta = if (mode == GameMode.CHALLENGE) "$completedChallenges/5 Clear" else if (bestScore > 0) "Best $bestScore" else "Tap to play"

    Box(
        modifier = Modifier
            .width(136.dp)
            .height(92.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(2.dp, accent.copy(alpha = 0.9f), RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Image(
            painter = painterResource(id = bgRes),
            contentDescription = mode.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x33140630), Color(0xCC140630))
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = FusionDeepViolet, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(
                    text = mode.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun DockNavItem(
    label: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    badgeDot: Boolean = false
) {
    Box(
        modifier = Modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1
            )
        }
        if (badgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(FusionMagenta)
                    .border(1.5.dp, Color.White, CircleShape)
            )
        }
    }
}

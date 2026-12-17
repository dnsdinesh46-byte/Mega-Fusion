package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.manager.CharacterManager
import com.example.game.manager.GameManager
import com.example.game.manager.ProgressionManager
import com.example.game.model.GameMode
import com.example.game.model.RewardClaimSummary
import com.example.ui.theme.CoinGold
import com.example.ui.theme.FusionCyan
import com.example.ui.theme.FusionDeepViolet
import com.example.ui.theme.FusionMagenta
import com.example.ui.theme.FusionMint
import com.example.ui.theme.FusionSunGold

@Composable
fun ModeSelectDialog(gameManager: GameManager) {
    val progress by gameManager.progress.collectAsStateWithLifecycle()
    var showChallenges by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC0D0420))
            .clickable(onClick = { gameManager.closeModeSelector() })
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            borderColor = FusionCyan,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 430.dp)
                .clickable(enabled = false, onClick = {})
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showChallenges) "CHALLENGE STAGES" else "SELECT GAME MOOD",
                        style = MaterialTheme.typography.headlineMedium,
                        color = FusionSunGold
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close",
                        onClick = {
                            if (showChallenges) showChallenges = false else gameManager.closeModeSelector()
                        },
                        size = 48.dp
                    )
                }

                Spacer(Modifier.height(12.dp))

                if (!showChallenges) {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.heightIn(max = 410.dp)
                    ) {
                        item {
                            ModeCardRow(
                                mode = GameMode.CLASSIC,
                                icon = Icons.Rounded.EmojiEvents,
                                bestLabel = "Best: ${progress.bestScoreClassic}",
                                testTag = "mode_classic_button",
                                onClick = { gameManager.startGame(GameMode.CLASSIC) }
                            )
                        }
                        item {
                            ModeCardRow(
                                mode = GameMode.TIME_CHALLENGE,
                                icon = Icons.Rounded.Timer,
                                bestLabel = "Best: ${progress.bestScoreTime}",
                                testTag = "mode_time_button",
                                onClick = { gameManager.startGame(GameMode.TIME_CHALLENGE) }
                            )
                        }
                        item {
                            ModeCardRow(
                                mode = GameMode.ZERO_G,
                                icon = Icons.Rounded.AutoAwesome,
                                bestLabel = "Best: ${progress.bestScoreZeroG}",
                                testTag = "mode_zerog_button",
                                onClick = { gameManager.startGame(GameMode.ZERO_G) }
                            )
                        }
                        item {
                            ModeCardRow(
                                mode = GameMode.FEVER_BLITZ,
                                icon = Icons.Rounded.Bolt,
                                bestLabel = "Best: ${progress.bestScoreFever}",
                                testTag = "mode_fever_button",
                                onClick = { gameManager.startGame(GameMode.FEVER_BLITZ) }
                            )
                        }
                        item {
                            ModeCardRow(
                                mode = GameMode.ZEN,
                                icon = Icons.Rounded.SelfImprovement,
                                bestLabel = "Best: ${progress.bestScoreZen}",
                                testTag = "mode_zen_button",
                                onClick = { gameManager.startGame(GameMode.ZEN) }
                            )
                        }
                        item {
                            ModeCardRow(
                                mode = GameMode.CHALLENGE,
                                icon = Icons.Rounded.Flag,
                                bestLabel = "${progress.completedChallenges.size}/${ProgressionManager.challengeStages.size} Cleared",
                                testTag = "mode_challenge_button",
                                onClick = { showChallenges = true }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(340.dp)
                    ) {
                        items(ProgressionManager.challengeStages, key = { it.index }) { stage ->
                            val cleared = progress.completedChallenges.contains(stage.index)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("challenge_stage_${stage.index}")
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color(0xAA25124F))
                                    .border(
                                        1.5.dp,
                                        if (cleared) FusionMint else FusionCyan.copy(alpha = 0.7f),
                                        RoundedCornerShape(18.dp)
                                    )
                                    .clickable { gameManager.startGame(GameMode.CHALLENGE, stage) }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stage.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text(stage.description, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.8f))
                                    Text(
                                        "Reward: +${stage.rewardCoins} Coins • +${stage.rewardXp} XP",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CoinGold
                                    )
                                }
                                if (cleared) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Cleared", tint = FusionMint, modifier = Modifier.size(28.dp))
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "Play", tint = FusionSunGold, modifier = Modifier.size(26.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeCardRow(
    mode: GameMode,
    icon: ImageVector,
    bestLabel: String,
    testTag: String,
    onClick: () -> Unit
) {
    val accent = Color(mode.accentHex)
    val bgRes = CharacterManager.modeArtworkRes(mode)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clip(RoundedCornerShape(22.dp))
            .border(2.dp, accent.copy(alpha = 0.9f), RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Image(
            painter = painterResource(id = bgRes),
            contentDescription = mode.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xDD1A083D), Color(0xBB210C4B), Color(0x99160733))
                    )
                )
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = mode.title, tint = FusionDeepViolet, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(mode.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(accent.copy(alpha = 0.24f))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = mode.badgeTag,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                            color = accent
                        )
                    }
                }
                Text(mode.subtitle, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.88f))
            }
            Text(
                text = bestLabel,
                style = MaterialTheme.typography.labelMedium,
                color = accent
            )
        }
    }
}

@Composable
fun DailyRewardsDialog(gameManager: GameManager) {
    val progress by gameManager.progress.collectAsStateWithLifecycle()
    val canClaim = ProgressionManager.canClaimDailyReward(progress)
    val streakDay = ProgressionManager.nextDailyStreakDay(progress)
    val currentDayIndex = (streakDay - 1).coerceIn(0, 6)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC0D0420))
            .clickable(onClick = { gameManager.closeDailyRewards() })
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            borderColor = FusionSunGold,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 410.dp)
                .clickable(enabled = false, onClick = {})
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = FusionSunGold, modifier = Modifier.size(26.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("DAILY REWARDS", style = MaterialTheme.typography.headlineMedium, color = FusionSunGold)
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xAA3A156B))
                                .border(1.dp, FusionMagenta.copy(alpha = 0.7f), RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = FusionSunGold, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            val streakLabel = if (canClaim) {
                                "DAY $streakDay GIFT READY!"
                            } else {
                                "${progress.dailyLoginStreak}-DAY STREAK ACTIVE"
                            }
                            Text(
                                text = streakLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                    GlassIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close",
                        onClick = { gameManager.closeDailyRewards() },
                        size = 48.dp
                    )
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (i in 0..3) {
                        val day = ProgressionManager.dailyRewards[i]
                        DailyDayTile(
                            day = day.day,
                            coins = day.coins,
                            xp = day.xp,
                            claimed = i < currentDayIndex || (!canClaim && i == currentDayIndex),
                            isToday = canClaim && i == currentDayIndex,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (i in 4..6) {
                        val day = ProgressionManager.dailyRewards[i]
                        DailyDayTile(
                            day = day.day,
                            coins = day.coins,
                            xp = day.xp,
                            claimed = i < currentDayIndex || (!canClaim && i == currentDayIndex),
                            isToday = canClaim && i == currentDayIndex,
                            modifier = Modifier.weight(if (i == 6) 1.35f else 1f)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                JuicyGameButton(
                    text = if (canClaim) "CLAIM TODAY'S GIFT!" else "COME BACK TOMORROW!",
                    onClick = {
                        if (canClaim) gameManager.claimDailyReward() else gameManager.closeDailyRewards()
                    },
                    testTag = "daily_claim_button",
                    topColor = if (canClaim) FusionMint else Color(0xFF5A438A),
                    bottomColor = if (canClaim) Color(0xFF00B248) else Color(0xFF3A2466),
                    borderColor = if (canClaim) Color(0xFFB9F6CA) else Color.White.copy(alpha = 0.4f),
                    textColor = if (canClaim) FusionDeepViolet else Color.White,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun DailyDayTile(
    day: Int,
    coins: Int,
    xp: Int,
    claimed: Boolean,
    isToday: Boolean,
    modifier: Modifier
) {
    val border = when {
        isToday -> FusionSunGold
        claimed -> FusionMint
        else -> Color.White.copy(alpha = 0.28f)
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isToday) Color(0xDD4C228F) else Color(0x991E0D42))
            .border(if (isToday) 2.2.dp else 1.2.dp, border, RoundedCornerShape(16.dp))
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("DAY $day", style = MaterialTheme.typography.labelSmall, color = if (isToday) FusionSunGold else FusionCyan)
        Spacer(Modifier.height(4.dp))
        if (claimed) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = "Claimed", tint = FusionMint, modifier = Modifier.size(22.dp))
            Text("CLAIMED", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), color = FusionMint)
        } else {
            Text("+$coins", style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.ExtraBold), color = CoinGold, textAlign = TextAlign.Center)
            Text("COINS • +${xp}XP", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = Color.White.copy(alpha = 0.8f), textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun RewardClaimDialog(
    summary: RewardClaimSummary,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC0D0420))
            .clickable(onClick = onDismiss)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            borderColor = FusionSunGold,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .clickable(enabled = false, onClick = {})
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(FusionSunGold, FusionMagenta))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Reward claimed",
                        tint = FusionDeepViolet,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = summary.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = FusionSunGold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (summary.coins > 0) {
                        RewardBurstChip(
                            icon = Icons.Rounded.MonetizationOn,
                            valueText = "+${summary.coins}",
                            label = "COINS",
                            accent = CoinGold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (summary.xp > 0) {
                        RewardBurstChip(
                            icon = Icons.Rounded.Star,
                            valueText = "+${summary.xp}",
                            label = "XP",
                            accent = FusionCyan,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                summary.newLevel?.let { lvl ->
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Brush.horizontalGradient(listOf(FusionMint, FusionCyan)))
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "LEVEL UP! NOW LV.$lvl (+40 BONUS COINS)",
                            style = MaterialTheme.typography.labelLarge,
                            color = FusionDeepViolet
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                JuicyGameButton(
                    text = "AWESOME!",
                    onClick = onDismiss,
                    testTag = "reward_claim_dismiss_button",
                    topColor = FusionMint,
                    bottomColor = Color(0xFF00B248),
                    borderColor = Color(0xFFB9F6CA),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun RewardBurstChip(
    icon: ImageVector,
    valueText: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0x991E0D42))
            .border(1.5.dp, accent.copy(alpha = 0.85f), RoundedCornerShape(18.dp))
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(26.dp))
        Spacer(Modifier.height(4.dp))
        Text(valueText, style = MaterialTheme.typography.titleLarge, color = Color.White)
        Text(label, style = MaterialTheme.typography.labelSmall, color = accent)
    }
}

@Composable
fun SettingsDialog(gameManager: GameManager) {
    val progress by gameManager.progress.collectAsStateWithLifecycle()
    val s = progress.settings

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC0D0420))
            .clickable(onClick = { gameManager.closeSettings() })
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            borderColor = FusionMagenta,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 390.dp)
                .clickable(enabled = false, onClick = {})
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("SETTINGS", style = MaterialTheme.typography.headlineMedium, color = FusionSunGold)
                    GlassIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close",
                        onClick = { gameManager.closeSettings() },
                        size = 48.dp
                    )
                }

                SettingToggleRow(
                    label = "Sound Effects",
                    checked = s.sfxEnabled,
                    onCheckedChange = { enabled -> gameManager.updateSettings { it.copy(sfxEnabled = enabled) } }
                )
                Slider(
                    value = s.sfxVolume,
                    onValueChange = { v -> gameManager.updateSettings { it.copy(sfxVolume = v) } },
                    enabled = s.sfxEnabled,
                    colors = SliderDefaults.colors(
                        thumbColor = FusionCyan,
                        activeTrackColor = FusionCyan
                    )
                )

                SettingToggleRow(
                    label = "Background Music",
                    checked = s.musicEnabled,
                    onCheckedChange = { enabled -> gameManager.updateSettings { it.copy(musicEnabled = enabled) } }
                )
                Slider(
                    value = s.musicVolume,
                    onValueChange = { v -> gameManager.updateSettings { it.copy(musicVolume = v) } },
                    enabled = s.musicEnabled,
                    colors = SliderDefaults.colors(
                        thumbColor = FusionSunGold,
                        activeTrackColor = FusionSunGold
                    )
                )

                SettingToggleRow(
                    label = "Haptic Vibration",
                    checked = s.hapticsEnabled,
                    onCheckedChange = { enabled -> gameManager.updateSettings { it.copy(hapticsEnabled = enabled) } }
                )
                SettingToggleRow(
                    label = "Lite Effects (Battery Saver)",
                    checked = s.reducedEffects,
                    onCheckedChange = { enabled -> gameManager.updateSettings { it.copy(reducedEffects = enabled) } }
                )

                val billingManager = LocalBillingManager.current
                if (billingManager != null) {
                    JuicyGameButton(
                        text = if (progress.adsRemoved) "AD-FREE ACTIVE • RESTORE" else "RESTORE PURCHASES",
                        icon = Icons.Rounded.Refresh,
                        onClick = { billingManager.restorePurchases(userInitiated = true) },
                        testTag = "settings_restore_purchases_button",
                        topColor = FusionCyan,
                        bottomColor = Color(0xFF0091EA),
                        borderColor = Color(0xFFB3E5FC),
                        textColor = FusionDeepViolet,
                        height = 48.dp,
                        fontSizeSp = 14,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(4.dp))
                JuicyGameButton(
                    text = "DONE",
                    onClick = { gameManager.closeSettings() },
                    testTag = "settings_done_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium, color = Color.White)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = FusionDeepViolet,
                checkedTrackColor = FusionMint
            )
        )
    }
}

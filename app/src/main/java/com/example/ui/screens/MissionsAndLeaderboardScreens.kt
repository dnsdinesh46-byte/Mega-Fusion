package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.game.manager.CharacterManager
import com.example.game.manager.GameManager
import com.example.game.manager.ProgressionManager
import com.example.game.model.GameMode
import com.example.game.model.PlayerProgress
import com.example.ui.components.CoinPill
import com.example.ui.components.CreatureAvatar
import com.example.ui.components.GlassCard
import com.example.ui.components.JuicyGameButton
import com.example.ui.theme.CoinGold
import com.example.ui.theme.FusionCyan
import com.example.ui.theme.FusionDeepViolet
import com.example.ui.theme.FusionMagenta
import com.example.ui.theme.FusionMint
import com.example.ui.theme.FusionSunGold
import kotlinx.coroutines.delay

@Composable
fun MissionsScreen(gameManager: GameManager) {
    val progress by gameManager.progress.collectAsStateWithLifecycle()
    val theme = CharacterManager.themeById(progress.selectedThemeId)
    var selectedTab by remember { mutableIntStateOf(0) }

    var secondsToReset by remember { mutableLongStateOf(ProgressionManager.secondsUntilMidnight()) }
    LaunchedEffect(Unit) {
        while (true) {
            secondsToReset = ProgressionManager.secondsUntilMidnight()
            delay(1000L)
        }
    }

    BackHandler { gameManager.handleBackPress() }

    val claimableDailyCount = ProgressionManager.claimableDailyCount(progress)
    val claimableAchCount = ProgressionManager.claimableAchievementCount(progress)

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = theme.bgDrawableRes),
            contentDescription = stringResource(R.string.cd_game_background),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(modifier = Modifier.fillMaxSize().background(Color(0x9912062B)))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SubScreenTopBar(
                    title = "MISSIONS & TROPHIES",
                    subtitle = "Complete goals for Coins, XP & Chests",
                    onBack = { gameManager.handleBackPress() },
                    modifier = Modifier.weight(1f)
                )
                CoinPill(coins = progress.coins)
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0x991C0B3F))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ToggleTab("Daily Quests", selectedTab == 0, Modifier.weight(1f)) { selectedTab = 0 }
                ToggleTab("Trophies", selectedTab == 1, Modifier.weight(1f)) { selectedTab = 1 }
            }

            Spacer(Modifier.height(12.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (selectedTab == 0) {
                    item(key = "milestone_chests") {
                        DailyMilestoneChestsCard(
                            progress = progress,
                            countdownText = ProgressionManager.formatCountdown(secondsToReset),
                            onClaimChest = { tier -> gameManager.claimDailyMilestoneChest(tier) }
                        )
                    }
                    if (claimableDailyCount >= 2) {
                        item(key = "claim_all_daily") {
                            JuicyGameButton(
                                text = "CLAIM ALL ($claimableDailyCount READY!)",
                                icon = Icons.Rounded.AutoAwesome,
                                onClick = { gameManager.claimAllDailyRewards() },
                                testTag = "claim_all_missions_button",
                                topColor = FusionMint,
                                bottomColor = Color(0xFF00B248),
                                borderColor = Color(0xFFB9F6CA),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    items(progress.missions, key = { it.id }) { m ->
                        val ready = !m.claimed && m.progress >= m.target
                        val icon = when {
                            m.id.contains("combo") -> Icons.Rounded.Bolt
                            m.id.contains("powerup") -> Icons.Rounded.AutoAwesome
                            m.id.contains("stage") -> Icons.Rounded.Stars
                            else -> Icons.Rounded.Flag
                        }
                        ProgressRewardCard(
                            title = m.title,
                            subtitle = "+${m.rewardCoins} Coins • +${m.rewardXp} XP",
                            progress = m.progress,
                            target = m.target,
                            claimed = m.claimed,
                            ready = ready,
                            icon = icon,
                            testTag = "claim_mission_${m.id}",
                            onClaim = { gameManager.claimMission(m.id) }
                        )
                    }
                } else {
                    if (claimableAchCount >= 2) {
                        item(key = "claim_all_ach") {
                            JuicyGameButton(
                                text = "CLAIM ALL TROPHIES ($claimableAchCount READY!)",
                                icon = Icons.Rounded.EmojiEvents,
                                onClick = { gameManager.claimAllAchievements() },
                                testTag = "claim_all_achievements_button",
                                topColor = FusionSunGold,
                                bottomColor = Color(0xFFFF8F00),
                                borderColor = Color(0xFFFFF59D),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    items(progress.achievements, key = { it.id }) { a ->
                        val ready = !a.claimed && a.progress >= a.target
                        ProgressRewardCard(
                            title = a.title,
                            subtitle = "${a.description} (+${a.rewardCoins} Coins • +80 XP)",
                            progress = a.progress,
                            target = a.target,
                            claimed = a.claimed,
                            ready = ready,
                            icon = Icons.Rounded.EmojiEvents,
                            testTag = "claim_ach_${a.id}",
                            onClaim = { gameManager.claimAchievement(a.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyMilestoneChestsCard(
    progress: PlayerProgress,
    countdownText: String,
    onClaimChest: (Int) -> Unit
) {
    val claimed = ProgressionManager.claimedMissionCount(progress)
    val total = progress.missions.size.coerceAtLeast(5)
    val frac = (claimed.toFloat() / total.toFloat()).coerceIn(0f, 1f)

    GlassCard(borderColor = FusionSunGold.copy(alpha = 0.85f)) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = FusionSunGold, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("DAILY BONUS CHESTS", style = MaterialTheme.typography.titleMedium, color = FusionSunGold)
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x9924114E))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = "Reset countdown", tint = FusionCyan, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Resets $countdownText",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = FusionCyan
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.18f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(frac)
                            .height(10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Brush.horizontalGradient(listOf(FusionMagenta, FusionSunGold, FusionMint)))
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "$claimed/$total Claimed",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MilestoneChestButton(
                    title = "Silver Chest",
                    rewardLabel = "+${ProgressionManager.CHEST_3_COINS}c • +${ProgressionManager.CHEST_3_XP}xp",
                    required = ProgressionManager.CHEST_3_REQUIRED,
                    claimedCount = claimed,
                    alreadyClaimed = progress.dailyChest3Claimed,
                    accent = FusionCyan,
                    testTag = "milestone_chest_3",
                    onClick = { onClaimChest(ProgressionManager.CHEST_3_REQUIRED) },
                    modifier = Modifier.weight(1f)
                )
                MilestoneChestButton(
                    title = "Grand Chest",
                    rewardLabel = "+${ProgressionManager.CHEST_5_COINS}c • +${ProgressionManager.CHEST_5_XP}xp",
                    required = ProgressionManager.CHEST_5_REQUIRED,
                    claimedCount = claimed,
                    alreadyClaimed = progress.dailyChest5Claimed,
                    accent = FusionSunGold,
                    testTag = "milestone_chest_5",
                    onClick = { onClaimChest(ProgressionManager.CHEST_5_REQUIRED) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MilestoneChestButton(
    title: String,
    rewardLabel: String,
    required: Int,
    claimedCount: Int,
    alreadyClaimed: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ready = !alreadyClaimed && claimedCount >= required
    val borderColor = when {
        ready -> FusionMint
        alreadyClaimed -> accent.copy(alpha = 0.6f)
        else -> Color.White.copy(alpha = 0.25f)
    }
    Row(
        modifier = modifier
            .testTag(testTag)
            .defaultMinSize(minHeight = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (ready) Color(0xCC0D5A36) else Color(0x881A0B3B))
            .border(if (ready) 2.dp else 1.2.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(enabled = ready, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = when {
                alreadyClaimed -> Icons.Rounded.CheckCircle
                ready -> Icons.Rounded.CardGiftcard
                else -> Icons.Rounded.Lock
            },
            contentDescription = title,
            tint = when {
                alreadyClaimed || ready -> FusionMint
                else -> accent.copy(alpha = 0.7f)
            },
            modifier = Modifier.size(26.dp)
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1)
            Text(
                text = when {
                    alreadyClaimed -> "Opened!"
                    ready -> "TAP TO OPEN!"
                    else -> "$claimedCount/$required • $rewardLabel"
                },
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = if (ready) FusionMint else CoinGold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ProgressRewardCard(
    title: String,
    subtitle: String,
    progress: Int,
    target: Int,
    claimed: Boolean,
    ready: Boolean,
    icon: ImageVector,
    testTag: String,
    onClaim: () -> Unit
) {
    val frac = (progress.toFloat() / target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    GlassCard(borderColor = if (ready) FusionMint else Color.White.copy(alpha = 0.35f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            if (ready) listOf(FusionMint, FusionCyan)
                            else listOf(FusionMagenta.copy(alpha = 0.45f), FusionCyan.copy(alpha = 0.45f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (ready) FusionDeepViolet else Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = CoinGold)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.2f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(frac)
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Brush.horizontalGradient(listOf(FusionCyan, FusionMint)))
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "$progress/$target",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }

            Spacer(Modifier.width(10.dp))

            when {
                claimed -> {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Claimed",
                        tint = FusionMint,
                        modifier = Modifier.size(30.dp)
                    )
                }
                ready -> {
                    JuicyGameButton(
                        text = "CLAIM",
                        onClick = onClaim,
                        testTag = testTag,
                        topColor = FusionMint,
                        bottomColor = Color(0xFF00B248),
                        borderColor = Color(0xFFB9F6CA),
                        height = 48.dp,
                        fontSizeSp = 13
                    )
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x44FFFFFF))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${(frac * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LeaderboardScreen(gameManager: GameManager) {
    val progress by gameManager.progress.collectAsStateWithLifecycle()
    val theme = CharacterManager.themeById(progress.selectedThemeId)
    var selectedMode by remember { mutableStateOf<GameMode?>(null) }

    BackHandler { gameManager.handleBackPress() }

    val entries = remember(progress.leaderboard, selectedMode) {
        if (selectedMode == null) progress.leaderboard
        else progress.leaderboard.filter { it.mode == selectedMode }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = theme.bgDrawableRes),
            contentDescription = stringResource(R.string.cd_game_background),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(modifier = Modifier.fillMaxSize().background(Color(0x9912062B)))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
        ) {
            SubScreenTopBar(
                title = "HALL OF FUSION",
                subtitle = "Your personal local records & stats",
                onBack = { gameManager.handleBackPress() }
            )

            Spacer(Modifier.height(12.dp))

            GlassCard(borderColor = FusionSunGold.copy(alpha = 0.7f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CareerMiniStat("CLASSIC BEST", progress.bestScoreClassic.toString(), FusionSunGold)
                    CareerMiniStat("TOTAL MERGES", progress.totalMerges.toString(), FusionMint)
                    CareerMiniStat("BEST COMBO", "x${progress.bestComboEver}", FusionMagenta)
                    CareerMiniStat("GAMES", progress.totalGamesPlayed.toString(), FusionCyan)
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    ModeFilterChip("All Moods", selectedMode == null) { selectedMode = null }
                }
                items(GameMode.entries) { mode ->
                    ModeFilterChip(mode.title, selectedMode == mode) { selectedMode = mode }
                }
            }

            Spacer(Modifier.height(10.dp))

            if (entries.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = FusionSunGold, modifier = Modifier.size(48.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("No Records Yet!", style = MaterialTheme.typography.titleLarge, color = Color.White)
                            Text(
                                "Play a match to lock in your highest Mega Fusion scores!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.8f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 20.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(entries) { idx, entry ->
                        val medalColor = when (idx) {
                            0 -> FusionSunGold
                            1 -> Color(0xFFE0E0E0)
                            2 -> Color(0xFFFFAB70)
                            else -> FusionCyan
                        }
                        GlassCard(borderColor = medalColor.copy(alpha = 0.65f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(medalColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "#${idx + 1}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = FusionDeepViolet
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                CreatureAvatar(
                                    stage = entry.highestStage,
                                    skinId = progress.selectedSkinId,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${entry.score} PTS",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${entry.mode.title} • ${CharacterManager.get(entry.highestStage).name} • x${entry.bestCombo}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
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
private fun CareerMiniStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = color)
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
    }
}

@Composable
private fun ModeFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(50))
            .background(if (selected) FusionSunGold else Color(0x9924114E))
            .border(1.2.dp, if (selected) Color.White else Color.White.copy(alpha = 0.35f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) FusionDeepViolet else Color.White
        )
    }
}

@Composable
private fun ToggleTab(text: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) Brush.horizontalGradient(listOf(FusionCyan, FusionMint))
                else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) FusionDeepViolet else Color.White
        )
    }
}

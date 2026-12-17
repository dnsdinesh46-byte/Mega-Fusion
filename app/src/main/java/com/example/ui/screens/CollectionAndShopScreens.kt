package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.game.manager.AdManager
import com.example.game.manager.CharacterManager
import com.example.game.manager.GameManager
import com.example.game.manager.InAppProduct
import com.example.game.manager.StoreProductUi
import com.example.ui.components.AdBannerBar
import com.example.ui.components.CoinPill
import com.example.ui.components.LocalAdManager
import com.example.ui.components.LocalBillingManager
import com.example.ui.components.findActivity
import com.example.ui.components.CreatureAvatar
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.theme.CoinGold
import com.example.ui.theme.FusionCyan
import com.example.ui.theme.FusionDeepViolet
import com.example.ui.theme.FusionMagenta
import com.example.ui.theme.FusionMint
import com.example.ui.theme.FusionSunGold
import kotlin.math.PI

@Composable
fun CollectionScreen(gameManager: GameManager) {
    val progress by gameManager.progress.collectAsStateWithLifecycle()
    val theme = CharacterManager.themeById(progress.selectedThemeId)
    val infinite = rememberInfiniteTransition(label = "col_anim")
    val animTime by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart),
        label = "col_time"
    )

    BackHandler { gameManager.handleBackPress() }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = theme.bgDrawableRes),
            contentDescription = stringResource(R.string.cd_game_background),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x9912062B))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .widthIn(max = 580.dp)
                .align(Alignment.Center)
        ) {
            SubScreenTopBar(
                title = "CREATURE COLLECTION",
                subtitle = "${progress.discoveredStages.size} / ${CharacterManager.evolutions.size} Discovered",
                onBack = { gameManager.handleBackPress() }
            )

            Spacer(Modifier.height(12.dp))

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 152.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 18.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(CharacterManager.evolutions, key = { it.stage }) { def ->
                    val unlocked = progress.discoveredStages.contains(def.stage)
                    GlassCard(
                        borderColor = if (unlocked) def.primaryColor.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.25f)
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
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (unlocked) def.primaryColor else Color(0x55FFFFFF))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "LV.${def.stage + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (unlocked) FusionDeepViolet else Color.White
                                    )
                                }
                                Text(
                                    text = "+${def.baseScore} pts",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FusionSunGold
                                )
                            }

                            Spacer(Modifier.height(6.dp))

                            CreatureAvatar(
                                stage = def.stage,
                                skinId = progress.selectedSkinId,
                                locked = !unlocked,
                                timeSec = animTime,
                                modifier = Modifier.size(86.dp)
                            )

                            Spacer(Modifier.height(6.dp))

                            Text(
                                text = if (unlocked) def.name else "???",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (unlocked) def.title else "Merge higher to discover!",
                                style = MaterialTheme.typography.labelSmall,
                                color = FusionCyan,
                                textAlign = TextAlign.Center
                            )
                            if (unlocked) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = def.personality,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                                    color = Color.White.copy(alpha = 0.78f),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShopScreen(gameManager: GameManager) {
    val progress by gameManager.progress.collectAsStateWithLifecycle()
    val currentTheme = CharacterManager.themeById(progress.selectedThemeId)
    var selectedTab by remember { mutableIntStateOf(0) }

    BackHandler { gameManager.handleBackPress() }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = currentTheme.bgDrawableRes),
            contentDescription = stringResource(R.string.cd_game_background),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x9912062B))
        )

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
                    title = "MOODS & SKINS",
                    subtitle = "Spend coins you earn by merging!",
                    onBack = { gameManager.handleBackPress() },
                    modifier = Modifier.weight(1f)
                )
                CoinPill(coins = progress.coins)
            }

            Spacer(Modifier.height(12.dp))

            // Tab selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0x991C0B3F))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ShopTabButton("Moods", selectedTab == 0, Modifier.weight(1f).testTag("shop_tab_moods")) { selectedTab = 0 }
                ShopTabButton("Skins", selectedTab == 1, Modifier.weight(1f).testTag("shop_tab_skins")) { selectedTab = 1 }
                ShopTabButton("Store", selectedTab == 2, Modifier.weight(1f).testTag("shop_tab_store")) { selectedTab = 2 }
            }

            Spacer(Modifier.height(10.dp))

            val shopAdManager = LocalAdManager.current
            val billingManager = LocalBillingManager.current
            val shopActivity = LocalContext.current.findActivity()
            val storeProducts = billingManager?.storeProducts?.collectAsStateWithLifecycle()?.value
                ?: InAppProduct.entries.map {
                    StoreProductUi(it, "Play Store", false)
                }
            if (shopAdManager != null) {
                GlassCard(
                    borderColor = FusionSunGold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_watch_ad_button")
                        .clickable {
                            shopAdManager.showRewardedOrInterstitial(
                                activity = shopActivity,
                                preferRewardedInterstitial = false,
                                onRewardEarned = { coins ->
                                    gameManager.grantAdRewardCoins(coins, "Video Coin Bonus")
                                },
                                onUnavailable = { gameManager.showAdUnavailableMessage() }
                            )
                        }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayCircle,
                                contentDescription = "Watch ad",
                                tint = FusionSunGold,
                                modifier = Modifier.size(34.dp)
                            )
                            Column {
                                Text(
                                    text = "FREE +${AdManager.AD_REWARD_COINS} COINS",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = FusionSunGold
                                )
                                Text(
                                    text = "Watch a short video to boost your stash!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.horizontalGradient(listOf(FusionSunGold, Color(0xFFFF8F00))))
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "WATCH",
                                style = MaterialTheme.typography.labelLarge,
                                color = FusionDeepViolet
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (selectedTab == 0) {
                    items(CharacterManager.themes, key = { it.id }) { item ->
                        val unlocked = progress.unlockedThemes.contains(item.id)
                        val equipped = progress.selectedThemeId == item.id
                        GlassCard(
                            borderColor = if (equipped) FusionMint else item.containerBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("theme_item_${item.id}")
                                .clickable { gameManager.selectOrBuyTheme(item.id) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painter = painterResource(id = item.bgDrawableRes),
                                    contentDescription = item.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(2.dp, item.containerBorder, RoundedCornerShape(16.dp))
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.titleLarge, color = Color.White)
                                    Text(item.subtitle, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.78f))
                                }
                                ShopActionBadge(unlocked = unlocked, equipped = equipped, cost = item.cost)
                            }
                        }
                    }
                } else if (selectedTab == 1) {
                    items(CharacterManager.skins, key = { it.id }) { skin ->
                        val unlocked = progress.unlockedSkins.contains(skin.id)
                        val equipped = progress.selectedSkinId == skin.id
                        GlassCard(
                            borderColor = if (equipped) FusionMint else skin.previewColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("skin_item_${skin.id}")
                                .clickable { gameManager.selectOrBuySkin(skin.id) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CreatureAvatar(
                                    stage = 7,
                                    skinId = skin.id,
                                    modifier = Modifier.size(72.dp)
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(skin.name, style = MaterialTheme.typography.titleLarge, color = Color.White)
                                    Text(skin.subtitle, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.78f))
                                }
                                ShopActionBadge(unlocked = unlocked, equipped = equipped, cost = skin.cost)
                            }
                        }
                    }
                } else {
                    items(storeProducts, key = { it.item.productId }) { productUi ->
                        val item = productUi.item
                        val isOwned = item.removesAds && progress.adsRemoved
                        val cardAccent = when {
                            isOwned -> FusionMint
                            item.removesAds -> FusionMagenta
                            item.badge != null -> FusionSunGold
                            else -> FusionCyan
                        }
                        GlassCard(
                            borderColor = cardAccent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("iap_item_${item.productId}")
                                .clickable(enabled = !isOwned && billingManager != null) {
                                    billingManager?.launchPurchase(shopActivity, item.productId)
                                }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(cardAccent.copy(alpha = 0.18f))
                                        .border(1.5.dp, cardAccent, RoundedCornerShape(16.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (item.removesAds) Icons.Rounded.WorkspacePremium else Icons.Rounded.MonetizationOn,
                                        contentDescription = item.title,
                                        tint = cardAccent,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    item.badge?.let { badge ->
                                        Text(
                                            text = badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cardAccent
                                        )
                                    }
                                    Text(item.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text(
                                        text = item.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (isOwned) Brush.horizontalGradient(listOf(FusionMint, Color(0xFF00C853)))
                                            else Brush.horizontalGradient(listOf(cardAccent, FusionSunGold))
                                        )
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isOwned) "OWNED" else productUi.formattedPrice,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = FusionDeepViolet
                                    )
                                }
                            }
                        }
                    }

                    item(key = "restore_purchases") {
                        GlassCard(
                            borderColor = FusionCyan.copy(alpha = 0.7f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("iap_restore_button")
                                .clickable {
                                    billingManager?.restorePurchases(userInitiated = true)
                                }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Restore purchases",
                                    tint = FusionCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "RESTORE GOOGLE PLAY PURCHASES",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = FusionCyan
                                )
                            }
                        }
                    }
                }
            }

            AdBannerBar(modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ShopTabButton(
    text: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) Brush.horizontalGradient(listOf(FusionMagenta, FusionSunGold))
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

@Composable
private fun ShopActionBadge(unlocked: Boolean, equipped: Boolean, cost: Int) {
    val bg = when {
        equipped -> FusionMint
        unlocked -> FusionCyan
        else -> CoinGold
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (equipped) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = FusionDeepViolet, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("EQUIPPED", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = FusionDeepViolet)
        } else if (unlocked) {
            Text("SELECT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = FusionDeepViolet)
        } else {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = FusionDeepViolet, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(3.dp))
            Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = FusionDeepViolet, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(2.dp))
            Text("$cost", style = MaterialTheme.typography.labelLarge, color = FusionDeepViolet)
        }
    }
}

@Composable
fun SubScreenTopBar(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.cd_back),
            onClick = onBack,
            testTag = "subscreen_back_button",
            size = 48.dp
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = FusionSunGold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f)
            )
        }
    }
}

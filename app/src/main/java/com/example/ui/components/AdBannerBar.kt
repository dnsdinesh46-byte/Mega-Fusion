package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.game.manager.AdManager
import com.example.game.manager.BillingManager
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView

val LocalAdManager = staticCompositionLocalOf<AdManager?> { null }
val LocalBillingManager = staticCompositionLocalOf<BillingManager?> { null }

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Adaptive anchored AdMob banner composable with automatic lifecycle cleanup.
 * Hidden automatically when the user owns the Remove Ads non-consumable purchase.
 */
@Composable
fun AdBannerBar(
    modifier: Modifier = Modifier
) {
    val adManager = LocalAdManager.current ?: return
    val adsDisabled by adManager.adsDisabled.collectAsState()
    if (adsDisabled) return
    val context = LocalContext.current
    var adViewRef by remember { mutableStateOf<AdView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            try {
                adViewRef?.destroy()
            } catch (_: Throwable) {
            }
            adViewRef = null
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .testTag("admob_banner_container"),
        contentAlignment = Alignment.Center
    ) {
        val widthDp = maxWidth.value.toInt().coerceIn(300, 468)
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { ctx ->
                AdView(ctx).apply {
                    try {
                        setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(ctx, widthDp))
                        adUnitId = adManager.bannerAdUnitId
                        adListener = object : AdListener() {}
                        loadAd(AdRequest.Builder().build())
                    } catch (_: Throwable) {
                    }
                    adViewRef = this
                }
            }
        )
    }
}

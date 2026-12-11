package com.hoangbinhan.snowscreen.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.clip
import com.hoangbinhan.snowscreen.R
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

private val Cyan = Color(0xFF00E5FF)
private val Ink = Color(0xFF0F172A)

/**
 * @param onWatchAdClick null hides the "watch ad" option (Pro users / ads disabled).
 * @param adLoading true while the rewarded ad is still loading: option is shown but disabled.
 * @param saleBadge holiday sale label from Remote Config (null hides it).
 * @param originalPrice regular price shown struck through during a sale (null hides it).
 */
@Composable
fun ProUnlockDialog(
    priceText: String? = null,
    headline: String,
    subheadline: String,
    ctaLabel: String,
    onDismiss: () -> Unit,
    onUnlockClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onWatchAdClick: (() -> Unit)? = null,
    adLoading: Boolean = false,
    saleBadge: String? = null,
    originalPrice: String? = null
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF1E293B),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 28.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Animated preview of what Pro adds (lights, fireworks, gifts, snow pile)
                HolidayPaywallPreview()

                // Badge icon + short title on one row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Cyan.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "🔓", fontSize = 22.sp)
                    }
                    Text(
                        text = headline,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFE0F7FA),
                        maxLines = 1
                    )
                }

                Text(
                    text = subheadline,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF94A3B8),
                    textAlign = TextAlign.Center
                )

                // Feature checklist
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Ink,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProFeatureRow(stringResource(R.string.pro_feature_holiday_lights))
                        ProFeatureRow(stringResource(R.string.pro_feature_fireworks))
                        ProFeatureRow(stringResource(R.string.pro_feature_snow_pile))
                        ProFeatureRow(stringResource(R.string.pro_feature_density))
                        ProFeatureRow(stringResource(R.string.pro_feature_speed))
                        ProFeatureRow(stringResource(R.string.pro_feature_wind))
                        ProFeatureRow(stringResource(R.string.pro_feature_shape_colors))
                        ProFeatureRow(stringResource(R.string.pro_feature_3d_snow))
                        ProFeatureRow(stringResource(R.string.pro_feature_no_ads))
                        ProFeatureRow(stringResource(R.string.pro_feature_lifetime))
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Holiday sale, switched on from Remote Config while the Play price is lowered
                if (saleBadge != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFD62828)
                        ) {
                            Text(
                                text = "🎁 $saleBadge",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                        if (originalPrice != null) {
                            Text(
                                text = originalPrice,
                                color = Color(0xFF94A3B8),
                                fontSize = 14.sp,
                                textDecoration = TextDecoration.LineThrough
                            )
                        }
                    }
                }

                // Primary action
                Button(
                    onClick = onUnlockClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Ink)
                ) {
                    Text(
                        text = if (priceText != null) "$ctaLabel - $priceText" else ctaLabel,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Secondary: rewarded ad (always present when ads are on; disabled while loading)
                if (onWatchAdClick != null) {
                    OutlinedButton(
                        onClick = onWatchAdClick,
                        enabled = !adLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, if (adLoading) Color(0xFF475569) else Cyan.copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color(0xFF80D8FF),
                            disabledContentColor = Color(0xFF64748B)
                        )
                    ) {
                        Text(
                            text = if (adLoading) stringResource(R.string.ad_loading) else stringResource(R.string.watch_ad_trial_option),
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }

                TextButton(
                    onClick = onRestoreClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.restore_purchase),
                        color = Color(0xFF80D8FF),
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ProFeatureRow(featureText: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(text = "✓", color = Cyan, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text(
            text = featureText,
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFE0F7FA),
            fontWeight = FontWeight.Medium
        )
    }
}

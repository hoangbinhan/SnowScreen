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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

private val Cyan = Color(0xFF00E5FF)
private val Ink = Color(0xFF0F172A)

/**
 * @param onWatchAdClick null hides the "watch ad" option (Pro users / ads disabled).
 * @param adLoading true while the rewarded ad is still loading: option is shown but disabled.
 */
@Composable
fun ProUnlockDialog(
    priceText: String? = null,
    onDismiss: () -> Unit,
    onUnlockClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onWatchAdClick: (() -> Unit)? = null,
    adLoading: Boolean = false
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
                        text = "Go Pro",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFE0F7FA),
                        maxLines = 1
                    )
                }

                Text(
                    text = "Full control over your snowfall, with no ads.",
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
                        ProFeatureRow("Custom snow density")
                        ProFeatureRow("Custom fall speed & flake size")
                        ProFeatureRow("Custom wind & drift")
                        ProFeatureRow("Remove all ads")
                        ProFeatureRow("One-time purchase, lifetime access")
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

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
                        text = if (priceText != null) "Unlock Pro - $priceText" else "Unlock Pro",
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
                            text = if (adLoading) "Loading ad..." else "Watch an ad to unlock this session",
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
                        text = "Restore Purchase",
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

package com.hoangbinhan.snowscreen.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Building blocks for the home screen. They take plain strings and lambdas (no R or Context)
 * so the screen keeps all state and billing logic, and these stay easy to restyle in one place.
 */

/** One palette for the whole home screen: night blue, ice accent, gold for Pro. */
object SnowPalette {
    val BackgroundTop = Color(0xFF0B132B)
    val BackgroundMid = Color(0xFF14203D)
    val BackgroundBottom = Color(0xFF1F3350)
    val Card = Color(0xFF16233F)
    val CardBorder = Color(0xFF2A3A5C)
    val CardRaised = Color(0xFF1D2D4D)
    val Ice = Color(0xFF4DD0E1)
    val IceSoft = Color(0xFF80D8FF)
    val TextPrimary = Color(0xFFF1F7FF)
    val TextSecondary = Color(0xFF9FB0C8)
    val TextMuted = Color(0xFF64748B)
    val Gold = Color(0xFFFFC94D)
    val OnGold = Color(0xFF2B2100)
    val Running = Color(0xFF69F0AE)
    val Paused = Color(0xFFFFB74D)
    val Warning = Color(0xFF7F1D1D)
    val WarningText = Color(0xFFFECACA)

    val backgroundBrush: Brush
        get() = Brush.verticalGradient(listOf(BackgroundTop, BackgroundMid, BackgroundBottom))
}

/** Spacing used across the home screen, so every section lines up. */
object SnowSpacing {
    val screen = 20.dp
    val section = 20.dp
    val cardPadding = 18.dp
    val item = 10.dp
}

private val CardShape = RoundedCornerShape(20.dp)
private val TileShape = RoundedCornerShape(16.dp)

/** A titled block of the home screen: header outside, content inside a card. */
@Composable
fun HomeSection(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SnowSpacing.item)) {
        SectionHeader(title = title, subtitle = subtitle, trailing = trailing)
        content()
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SnowPalette.TextPrimary
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SnowPalette.TextSecondary
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

/** Plain card used for lists and grouped settings. */
@Composable
fun SnowCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        color = SnowPalette.Card,
        border = BorderStroke(1.dp, SnowPalette.CardBorder)
    ) {
        Column(
            modifier = Modifier.padding(SnowSpacing.cardPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )
    }
}

/** The one gold marker for anything that needs Pro: a lock and the word PRO. */
@Composable
fun ProLockBadge(label: String, modifier: Modifier = Modifier, locked: Boolean = true) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(SnowPalette.Gold)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        if (locked) Text("🔒", fontSize = 9.sp)
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            color = SnowPalette.OnGold,
            letterSpacing = 0.6.sp
        )
    }
}

/**
 * The big on/off for the overlay. The whole card is one switch, so it reads the same to
 * TalkBack and to a thumb. [onToggle] runs the same start/stop logic the old button did.
 */
@Composable
fun PowerHero(
    isRunning: Boolean,
    isPaused: Boolean,
    statusPill: String,
    statusTitle: String,
    actionHint: String,
    accessibilityLabel: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = when {
        !isRunning -> SnowPalette.TextSecondary
        isPaused -> SnowPalette.Paused
        else -> SnowPalette.Running
    }
    val ringColor by animateColorAsState(
        targetValue = if (isRunning) SnowPalette.Ice else SnowPalette.CardBorder,
        label = "powerRing"
    )
    val glow by animateFloatAsState(targetValue = if (isRunning) 0.28f else 0.08f, label = "powerGlow")

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = accessibilityLabel
                stateDescription = statusTitle
            }
            .toggleable(value = isRunning, role = Role.Switch, onValueChange = { onToggle() }),
        shape = RoundedCornerShape(28.dp),
        color = SnowPalette.Card,
        border = BorderStroke(1.dp, if (isRunning) SnowPalette.Ice.copy(alpha = 0.5f) else SnowPalette.CardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(SnowPalette.Ice.copy(alpha = glow))
                    .border(3.dp, ringColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(70.dp)
                        .clip(CircleShape)
                        .background(if (isRunning) SnowPalette.Ice else SnowPalette.CardRaised),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "❄️", fontSize = 30.sp, modifier = Modifier.alpha(if (isRunning) 1f else 0.45f))
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accent.copy(alpha = 0.15f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(accent))
                    Text(statusPill, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                }
                Text(
                    text = statusTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = SnowPalette.TextPrimary
                )
                Text(
                    text = actionHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SnowPalette.TextSecondary
                )
            }
        }
    }
}

/** Red banner shown under the power card while the overlay permission is missing. */
@Composable
fun PermissionBanner(
    visible: Boolean,
    title: String,
    body: String,
    buttonLabel: String,
    onClick: () -> Unit
) {
    AnimatedVisibility(visible = visible, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = CardShape,
            color = SnowPalette.Warning.copy(alpha = 0.92f)
        ) {
            Column(
                modifier = Modifier.padding(SnowSpacing.cardPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("⚠️", fontSize = 18.sp)
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Text(body, style = MaterialTheme.typography.bodyMedium, color = SnowPalette.WarningText)
                Button(
                    onClick = onClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = SnowPalette.Warning)
                ) {
                    Text(buttonLabel, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** A weather preset as a picture card: big emoji, label, ice border when picked. */
@Composable
fun PresetCard(
    emoji: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 92.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        shape = TileShape,
        color = if (selected) SnowPalette.Ice.copy(alpha = 0.16f) else SnowPalette.Card,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) SnowPalette.Ice else SnowPalette.CardBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(emoji, fontSize = 28.sp)
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) SnowPalette.TextPrimary else SnowPalette.TextSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * A tile that turns one effect on or off. [preview] draws its picture (an emoji or a
 * snowflake preview). A locked tile shows the Pro badge and its tap goes to [onClick],
 * which opens the paywall, exactly like the old switch did. [description] is the longer
 * explanation the old list showed; there's no room for it on a tile, so it goes to TalkBack.
 */
@Composable
fun EffectTile(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    locked: Boolean = false,
    proLabel: String = "PRO",
    description: String? = null,
    corner: (@Composable () -> Unit)? = null,
    preview: @Composable () -> Unit
) {
    val dim = if (selected) 1f else 0.72f
    Surface(
        modifier = modifier
            .heightIn(min = 64.dp)
            .toggleable(value = selected, role = Role.Switch, onValueChange = { onClick() })
            .then(
                // The short title is all that fits on the tile; TalkBack reads the full description.
                if (description != null) Modifier.semantics { contentDescription = "$title. $description" } else Modifier
            ),
        shape = TileShape,
        color = if (selected) SnowPalette.Ice.copy(alpha = 0.14f) else SnowPalette.Card,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) SnowPalette.Ice else SnowPalette.CardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            preview()
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = SnowPalette.TextPrimary.copy(alpha = dim),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (locked) ProLockBadge(proLabel)
            }
            if (corner != null) corner()
        }
    }
}

/** Emoji drawn in the same 36dp circle as the snowflake previews, so tiles line up. */
@Composable
fun EmojiBadge(emoji: String, active: Boolean) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (active) SnowPalette.Ice.copy(alpha = 0.22f) else SnowPalette.CardRaised),
        contentAlignment = Alignment.Center
    ) {
        Text(emoji, fontSize = 18.sp)
    }
}

/** Small round color swatch on a shape tile; opens the color picker. */
@Composable
fun ColorDot(
    color: Color,
    description: String,
    locked: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .semantics { contentDescription = description }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(color)
                .border(1.5.dp, SnowPalette.TextSecondary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (locked) Text("🔒", fontSize = 8.sp)
        }
    }
}

/** A switch row for the advanced settings. A locked row shows the Pro badge. */
@Composable
fun SettingSwitchRow(
    emoji: String,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    locked: Boolean = false,
    proLabel: String = "PRO"
) {
    val titleColor = if (enabled) SnowPalette.TextPrimary else SnowPalette.TextMuted
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(emoji, fontSize = 20.sp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = titleColor,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (locked) ProLockBadge(proLabel)
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (enabled) SnowPalette.TextSecondary else SnowPalette.TextMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = SnowPalette.Ice)
        )
    }
}

/** Header that folds its content away; used for everything most people never touch. */
@Composable
fun CollapsibleSection(
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val arrow by animateFloatAsState(targetValue = if (expanded) 180f else 0f, label = "collapseArrow")
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SnowSpacing.item)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = expanded, role = Role.Button, onValueChange = { onToggle() }),
            shape = CardShape,
            color = SnowPalette.Card,
            border = BorderStroke(1.dp, SnowPalette.CardBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = SnowSpacing.cardPadding, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SnowPalette.TextPrimary)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SnowPalette.TextSecondary)
                }
                Text("⌄", fontSize = 22.sp, color = SnowPalette.IceSoft, modifier = Modifier.rotate(arrow))
            }
        }
        AnimatedVisibility(visible = expanded, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
            Column(verticalArrangement = Arrangement.spacedBy(SnowSpacing.item), content = content)
        }
    }
}

/** Lays [items] out in rows of [columns] equal-width cells (works inside a scrolling Column). */
@Composable
fun <T> TileGrid(
    items: List<T>,
    columns: Int,
    modifier: Modifier = Modifier,
    spacing: androidx.compose.ui.unit.Dp = SnowSpacing.item,
    cell: @Composable RowScope.(T) -> Unit
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing)) {
        items.chunked(columns).forEach { rowItems ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
                rowItems.forEach { item -> cell(item) }
                repeat(columns - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

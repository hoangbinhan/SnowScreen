package com.hoangbinhan.snowscreen.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.hoangbinhan.snowscreen.R
import com.hoangbinhan.snowscreen.SnowflakePreviewIcon
import com.hoangbinhan.snowscreen.model.ShapeColorCodec

private val DialogSurface = Color(0xFF1E293B)
private val DialogBorder = Color(0xFF334155)
private val DialogCyan = Color(0xFF00E5FF)
private val DialogText = Color(0xFFE0F7FA)
private val DialogMuted = Color(0xFF94A3B8)

@Composable
fun ShapeColorPickerDialog(
    flakeType: Int,
    shapeTitle: String,
    initialColor: Int,
    onDismiss: () -> Unit,
    onApplySingle: (Int) -> Unit,
    onApplyAll: (Int) -> Unit
) {
    val startColor = remember(initialColor) { ShapeColorCodec.normalizeOpaque(initialColor) }
    val startHsv = remember(startColor) { ShapeColorCodec.rgbToHsv(startColor) }

    var stagedColor by remember(startColor) { mutableStateOf(startColor) }
    var hue by remember(startColor) { mutableFloatStateOf(startHsv.hue) }
    var saturation by remember(startColor) { mutableFloatStateOf(startHsv.saturation) }
    var value by remember(startColor) { mutableFloatStateOf(startHsv.value) }
    var hexInput by remember(startColor) { mutableStateOf(ShapeColorCodec.formatHex(startColor)) }
    var isHexError by remember(startColor) { mutableStateOf(false) }

    fun selectColor(argb: Int) {
        val normalized = ShapeColorCodec.normalizeOpaque(argb)
        val hsv = ShapeColorCodec.rgbToHsv(normalized)
        stagedColor = normalized
        if (hsv.saturation > 0.001f) {
            hue = hsv.hue
        }
        saturation = hsv.saturation
        value = hsv.value
        hexInput = ShapeColorCodec.formatHex(normalized)
        isHexError = false
    }

    fun updateFromHsv(newHue: Float, newSat: Float, newVal: Float) {
        hue = ((newHue % 360f) + 360f) % 360f
        saturation = newSat.coerceIn(0f, 1f)
        value = newVal.coerceIn(0f, 1f)
        val rgb = ShapeColorCodec.hsvToRgb(hue, saturation, value)
        stagedColor = rgb
        hexInput = ShapeColorCodec.formatHex(rgb)
        isHexError = false
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = DialogSurface,
            border = BorderStroke(1.dp, DialogBorder),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header: live preview icon + title + close button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SnowflakePreviewIcon(
                            flakeType = flakeType,
                            color = Color(stagedColor),
                            enabled = true
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.shape_color_picker_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = DialogText
                            )
                            Text(
                                text = shapeTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = DialogMuted
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Text("✕", color = DialogMuted, fontSize = 18.sp)
                    }
                }

                // Preset swatches (2 rows x 6)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.shape_color_presets_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = DialogText,
                        fontWeight = FontWeight.SemiBold
                    )
                    val rows = ShapeColorCodec.PRESET_COLORS.chunked(6)
                    rows.forEach { rowColors ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            rowColors.forEach { preset ->
                                val selected = stagedColor == preset && !isHexError
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(preset))
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) DialogCyan else Color(0xFF64748B),
                                            shape = CircleShape
                                        )
                                        .clickable { selectColor(preset) }
                                )
                            }
                        }
                    }
                }

                // Free-form HSV picker + HEX input
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.shape_color_custom_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = DialogText,
                        fontWeight = FontWeight.SemiBold
                    )

                    SaturationValuePanel(
                        hue = hue,
                        saturation = saturation,
                        value = value,
                        onSatValChange = { s, v -> updateFromHsv(hue, s, v) }
                    )

                    HueSpectrumBar(
                        hue = hue,
                        onHueChange = { h -> updateFromHsv(h, saturation, value) }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(stagedColor))
                                .border(1.dp, Color(0xFF64748B), RoundedCornerShape(12.dp))
                        )
                        OutlinedTextField(
                            value = hexInput,
                            onValueChange = { raw ->
                                if (raw.length <= 12) {
                                    hexInput = raw
                                    val parsed = ShapeColorCodec.parseHex(raw)
                                    if (parsed != null) {
                                        val hsv = ShapeColorCodec.rgbToHsv(parsed)
                                        stagedColor = parsed
                                        if (hsv.saturation > 0.001f) {
                                            hue = hsv.hue
                                        }
                                        saturation = hsv.saturation
                                        value = hsv.value
                                        isHexError = false
                                    } else {
                                        isHexError = true
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            isError = isHexError,
                            label = { Text(stringResource(R.string.shape_color_hex_label)) },
                            supportingText = if (isHexError) {
                                { Text(stringResource(R.string.shape_color_hex_error)) }
                            } else {
                                null
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = DialogText,
                                unfocusedTextColor = DialogText,
                                errorTextColor = DialogText,
                                focusedBorderColor = DialogCyan,
                                unfocusedBorderColor = Color(0xFF475569),
                                focusedLabelColor = DialogCyan,
                                unfocusedLabelColor = DialogMuted
                            )
                        )
                    }
                }

                // Quick reset + Apply to all
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { selectColor(ShapeColorCodec.DEFAULT_WHITE) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.shape_color_reset_white),
                            color = Color(0xFF80D8FF),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    OutlinedButton(
                        onClick = { onApplyAll(stagedColor) },
                        enabled = !isHexError,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (!isHexError) DialogCyan.copy(alpha = 0.65f) else Color(0xFF475569)
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color(0xFF80D8FF),
                            disabledContentColor = Color(0xFF64748B)
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.shape_color_apply_all),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Cancel + primary Apply
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.shape_color_cancel), color = DialogMuted)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onApplySingle(stagedColor) },
                        enabled = !isHexError,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DialogCyan,
                            contentColor = Color(0xFF0F172A),
                            disabledContainerColor = Color(0xFF334155),
                            disabledContentColor = Color(0xFF64748B)
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.shape_color_apply),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SaturationValuePanel(
    hue: Float,
    saturation: Float,
    value: Float,
    onSatValChange: (Float, Float) -> Unit
) {
    var panelSize by remember { mutableStateOf(IntSize.Zero) }
    val currentOnChange by rememberUpdatedState(onSatValChange)
    val hueColor = Color(ShapeColorCodec.hsvToRgb(hue, 1f, 1f))

    fun dispatchPosition(pos: Offset) {
        if (panelSize.width <= 0 || panelSize.height <= 0) return
        val s = (pos.x / panelSize.width.toFloat()).coerceIn(0f, 1f)
        val v = 1f - (pos.y / panelSize.height.toFloat()).coerceIn(0f, 1f)
        currentOnChange(s, v)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(156.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, Color(0xFF475569), RoundedCornerShape(14.dp))
            .onSizeChanged { panelSize = it }
            .pointerInput(Unit) {
                detectTapGestures { offset -> dispatchPosition(offset) }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    dispatchPosition(change.position)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.White, hueColor)
                )
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black)
                )
            )
            val cx = saturation.coerceIn(0f, 1f) * size.width
            val cy = (1f - value.coerceIn(0f, 1f)) * size.height
            drawCircle(
                color = Color.Black.copy(alpha = 0.55f),
                radius = 10.dp.toPx(),
                center = Offset(cx, cy),
                style = Stroke(width = 3.dp.toPx())
            )
            drawCircle(
                color = Color.White,
                radius = 9.dp.toPx(),
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}

@Composable
private fun HueSpectrumBar(
    hue: Float,
    onHueChange: (Float) -> Unit
) {
    var barSize by remember { mutableStateOf(IntSize.Zero) }
    val currentOnChange by rememberUpdatedState(onHueChange)
    val spectrumColors = remember {
        listOf(
            Color(0xFFFF0000),
            Color(0xFFFFFF00),
            Color(0xFF00FF00),
            Color(0xFF00FFFF),
            Color(0xFF0000FF),
            Color(0xFFFF00FF),
            Color(0xFFFF0000)
        )
    }

    fun dispatchHue(pos: Offset) {
        if (barSize.width <= 0) return
        val ratio = (pos.x / barSize.width.toFloat()).coerceIn(0f, 1f)
        currentOnChange((ratio * 359.9f).coerceIn(0f, 359.9f))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, Color(0xFF475569), RoundedCornerShape(14.dp))
            .onSizeChanged { barSize = it }
            .pointerInput(Unit) {
                detectTapGestures { offset -> dispatchHue(offset) }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    dispatchHue(change.position)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(brush = Brush.horizontalGradient(colors = spectrumColors))
            val thumbX = ((hue / 360f).coerceIn(0f, 1f)) * size.width
            val thumbY = size.height / 2f
            drawCircle(
                color = Color.Black.copy(alpha = 0.55f),
                radius = 10.dp.toPx(),
                center = Offset(thumbX, thumbY),
                style = Stroke(width = 3.dp.toPx())
            )
            drawCircle(
                color = Color.White,
                radius = 9.dp.toPx(),
                center = Offset(thumbX, thumbY),
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}

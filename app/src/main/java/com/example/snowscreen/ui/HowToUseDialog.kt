package com.hoangbinhan.snowscreen.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.hoangbinhan.snowscreen.R

/**
 * "How to use" sheet opened from the button under the start button: the main steps in one scrollable list.
 * [onOpenPermissionGuide] opens the existing screenshot guide for the overlay permission;
 * null hides that button (the permission is already granted).
 */
@Composable
fun HowToUseDialog(
    onDismiss: () -> Unit,
    onOpenPermissionGuide: (() -> Unit)?
) {
    val startLabel = stringResource(R.string.button_start_snow)
    val tileLabel = stringResource(R.string.tile_label)
    val wallpaperLabel = stringResource(R.string.wallpaper_set_button)
    val physicsLabel = stringResource(R.string.physics_title)
    val steps = listOf(
        Triple("❄️", stringResource(R.string.how_to_step_start_title), stringResource(R.string.how_to_step_start_body, startLabel)),
        Triple("🌨️", stringResource(R.string.how_to_step_style_title), stringResource(R.string.how_to_step_style_body)),
        Triple("⏸️", stringResource(R.string.how_to_step_control_title), stringResource(R.string.how_to_step_control_body, tileLabel)),
        Triple("🖼️", stringResource(R.string.how_to_step_wallpaper_title), stringResource(R.string.how_to_step_wallpaper_body, wallpaperLabel)),
        Triple("⭐", stringResource(R.string.how_to_step_pro_title), stringResource(R.string.how_to_step_pro_body, physicsLabel))
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF1E293B),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = stringResource(R.string.how_to_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    steps.forEach { (emoji, title, body) ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(text = emoji, fontSize = 22.sp)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFE0F7FA)
                                )
                                Text(
                                    text = body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onOpenPermissionGuide != null) {
                        TextButton(onClick = onOpenPermissionGuide, modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.permission_guide_button),
                                color = Color(0xFF80D8FF)
                            )
                        }
                    }
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF00BCD4),
                            contentColor = Color.White
                        )
                    ) {
                        Text(stringResource(R.string.how_to_done), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

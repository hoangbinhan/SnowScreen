package com.hoangbinhan.snowscreen.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.hoangbinhan.snowscreen.R
import com.hoangbinhan.snowscreen.locale.AppLanguages
import com.hoangbinhan.snowscreen.locale.LanguageCatalog

/**
 * Language list, shown on first launch and from the language button.
 * "" stands for the phone's own language. [onConfirm] gets the chosen tag.
 * The phone's language comes right after "", then snowy countries' languages (see LanguageCatalog.all).
 */
@Composable
fun LanguagePickerDialog(
    initialTag: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by rememberSaveable { mutableStateOf(initialTag) }
    val languages = remember { LanguageCatalog.pickerOrder(AppLanguages.deviceLanguage()) }
    val options = listOf("" to stringResource(R.string.language_system_default)) +
        languages.map { it.tag to it.nativeName }
    // Open with the current choice in view; the list is long.
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (options.indexOfFirst { it.first == initialTag } - 2).coerceAtLeast(0)
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false)
    ) {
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "🌐 " + stringResource(R.string.language_picker_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                LazyColumn(state = listState, modifier = Modifier.heightIn(max = 420.dp)) {
                    items(options, key = { it.first }) { (tag, name) ->
                        val isSelected = tag == selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) Color(0x2600BCD4) else Color.Transparent)
                                .clickable { selected = tag }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { selected = tag },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = Color(0xFF00BCD4),
                                    unselectedColor = Color(0xFF64748B)
                                )
                            )
                            Text(
                                text = name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isSelected) Color.White else Color(0xFFCBD5E1)
                            )
                        }
                    }
                }

                Button(
                    onClick = { onConfirm(selected) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF00BCD4),
                        contentColor = Color.White
                    )
                ) {
                    Text(stringResource(R.string.language_confirm), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

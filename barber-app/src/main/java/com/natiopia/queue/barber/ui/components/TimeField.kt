package com.natiopia.queue.barber.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.natiopia.queue.barber.R
import java.time.LocalTime
import java.util.Locale

/** Button showing "label HH:mm"; tapping opens a 24-hour time picker. [value] is "HH:mm". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var show by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { show = true }, modifier = modifier) {
        Text("$label  ${LocalTime.parse(value).timeText()}")
    }
    if (show) {
        val t = LocalTime.parse(value)
        val picker = rememberTimePickerState(t.hour, t.minute, is24Hour = false)
        AlertDialog(
            onDismissRequest = { show = false },
            confirmButton = {
                TextButton(onClick = {
                    onChange(String.format(Locale.ROOT, "%02d:%02d", picker.hour, picker.minute))
                    show = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { show = false }) { Text(stringResource(R.string.cancel)) }
            },
            text = { TimePicker(state = picker) },
        )
    }
}

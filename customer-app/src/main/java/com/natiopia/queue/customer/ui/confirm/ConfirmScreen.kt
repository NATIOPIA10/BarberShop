package com.natiopia.queue.customer.ui.confirm

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.natiopia.queue.core.ui.DateBlock
import com.natiopia.queue.core.ui.EmptyState
import com.natiopia.queue.core.ui.StepIndicator
import com.natiopia.queue.core.ui.StylePhoto
import com.natiopia.queue.customer.R
import com.natiopia.queue.customer.ui.components.SubScreen
import com.natiopia.queue.customer.ui.components.longText
import com.natiopia.queue.customer.ui.components.monthShort
import com.natiopia.queue.customer.ui.components.shortDay
import com.natiopia.queue.customer.ui.components.timeText

@Composable
fun ConfirmScreen(
    onBack: () -> Unit,
    onBooked: (appointmentId: String) -> Unit,
    vm: ConfirmViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(s.appointmentId) { s.appointmentId?.let(onBooked) }

    SubScreen(stringResource(R.string.confirm_title), onBack) { padding ->
        val style = s.style
        val start = s.start
        if (s.loading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (style == null || start == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(icon = Icons.Filled.Info, title = stringResource(R.string.error_load))
            }
        } else {
            val date = start.toLocalDate()
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                StepIndicator(current = 2, total = 2)

                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            StylePhoto(style.photoBase64, Modifier.size(72.dp).clip(RoundedCornerShape(12.dp)))
                            Column(Modifier.weight(1f)) {
                                Text(style.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    stringResource(R.string.style_duration_format, style.durationMin),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                stringResource(R.string.style_price_format, style.price),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        HorizontalDivider()
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            DateBlock(weekday = date.shortDay(), day = date.dayOfMonth.toString(), month = date.monthShort())
                            Column {
                                Text(date.longText(), style = MaterialTheme.typography.titleMedium)
                                Text(
                                    start.timeText() + " - " + start.plusMinutes(style.durationMin.toLong()).timeText(),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            }
                        }
                    }
                }

                val textFieldColors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    cursorColor = MaterialTheme.colorScheme.primary,
                )

                OutlinedTextField(
                    value = s.name, onValueChange = vm::onName, singleLine = true,
                    label = { Text(stringResource(R.string.confirm_name)) },
                    colors = textFieldColors,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = s.phone, onValueChange = vm::onPhone, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    label = { Text(stringResource(R.string.confirm_phone)) },
                    colors = textFieldColors,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier.fillMaxWidth(),
                )

                s.error?.let { error ->
                    Text(
                        stringResource(
                            when (error) {
                                ConfirmError.NAME_REQUIRED -> R.string.error_name
                                ConfirmError.PHONE_INVALID -> R.string.error_phone
                                ConfirmError.SLOT_TAKEN -> R.string.error_slot_taken
                                ConfirmError.NO_INTERNET -> R.string.error_no_internet
                                ConfirmError.FAILED -> R.string.error_failed
                                ConfirmError.LOAD_FAILED -> R.string.error_load
                            }
                        ),
                        color = MaterialTheme.colorScheme.error,
                    )
                    if (error == ConfirmError.SLOT_TAKEN) {
                        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.pick_another))
                        }
                    }
                }

                Button(
                    onClick = vm::confirm,
                    enabled = !s.saving,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    if (s.saving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Text(stringResource(R.string.confirm_button), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

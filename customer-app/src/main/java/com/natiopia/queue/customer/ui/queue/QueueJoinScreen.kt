package com.natiopia.queue.customer.ui.queue

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.natiopia.queue.core.ui.StylePhoto
import com.natiopia.queue.customer.R
import com.natiopia.queue.customer.ui.components.SubScreen
import java.time.LocalDateTime

@Composable
fun QueueJoinScreen(
    onBack: () -> Unit,
    onJoined: (entryId: String) -> Unit,
    vm: QueueJoinViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(s.joinedId) { s.joinedId?.let(onJoined) }

    SubScreen(stringResource(R.string.queue_join_title), onBack) { padding ->
        val style = s.style
        if (s.loading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (style == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.error_load), modifier = Modifier.padding(32.dp))
            }
        } else {
            val problem = s.unavailableReason(LocalDateTime.now())
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StylePhoto(style.photoBase64, Modifier.size(80.dp).clip(RoundedCornerShape(8.dp)))
                        Column {
                            Text(style.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.style_price_format, style.price) + "  ·  " +
                                    stringResource(R.string.style_duration_format, style.durationMin),
                            )
                        }
                    }
                }

                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.queue_waiting_now, s.waitingCount), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.queue_wait_estimate, s.waitMin))
                        Text(
                            stringResource(R.string.queue_wait_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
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

                if (problem != null) {
                    Text(stringResource(problem), color = MaterialTheme.colorScheme.error)
                }
                s.error?.let { error ->
                    Text(
                        stringResource(
                            when (error) {
                                JoinError.NAME_REQUIRED -> R.string.error_name
                                JoinError.PHONE_INVALID -> R.string.error_phone
                                JoinError.UNAVAILABLE -> R.string.error_queue_unavailable
                                JoinError.NO_INTERNET -> R.string.error_no_internet
                                JoinError.FAILED -> R.string.error_queue_failed
                                JoinError.LOAD_FAILED -> R.string.error_load
                            }
                        ),
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Button(
                    onClick = vm::join,
                    enabled = !s.joining && problem == null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (s.joining) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Text(stringResource(R.string.queue_join_button))
                }
            }
        }
    }
}

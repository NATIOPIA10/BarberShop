package com.natiopia.queue.barber.ui.today

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.natiopia.queue.barber.R
import com.natiopia.queue.barber.ui.components.StatusChip
import com.natiopia.queue.barber.ui.components.SubScreen
import com.natiopia.queue.barber.ui.components.longText
import com.natiopia.queue.barber.ui.components.monthShort
import com.natiopia.queue.barber.ui.components.timeText
import com.natiopia.queue.barber.ui.components.toBookingStatus
import com.natiopia.queue.barber.ui.components.weekdayShort
import com.natiopia.queue.core.logic.toLocalDateTime
import com.natiopia.queue.core.model.BookingStatus
import com.natiopia.queue.core.ui.DateBlock
import com.natiopia.queue.core.ui.EmptyState

@Composable
fun AppointmentScreen(onBack: () -> Unit, vm: AppointmentViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var confirmCancel by remember { mutableStateOf(false) }

    SubScreen(stringResource(R.string.appt_title), onBack) { padding ->
        val a = s.appointment
        when {
            s.loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            a == null -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(icon = Icons.Filled.Info, title = stringResource(R.string.appt_not_found))
            }
            else -> {
                val status = a.status.toBookingStatus()
                val start = a.startTime.toLocalDateTime()
                val end = a.endTime.toLocalDateTime()
                val date = start.toLocalDate()
                val actions: List<Pair<BookingStatus, Int>> = when (status) {
                    BookingStatus.BOOKED -> listOf(
                        BookingStatus.ARRIVED to R.string.action_arrived,
                        BookingStatus.NO_SHOW to R.string.action_no_show,
                    )
                    BookingStatus.ARRIVED -> listOf(
                        BookingStatus.IN_SERVICE to R.string.action_start,
                        BookingStatus.NO_SHOW to R.string.action_no_show,
                    )
                    BookingStatus.IN_SERVICE -> listOf(BookingStatus.DONE to R.string.action_done)
                    else -> emptyList()
                }

                Column(
                    Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(a.customerName, style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        a.customerPhone,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                StatusChip(status)
                            }
                            if (s.noShows > 0) {
                                Text(
                                    stringResource(R.string.appt_no_show_count, s.noShows),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                            HorizontalDivider()
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                DateBlock(weekday = date.weekdayShort(), day = date.dayOfMonth.toString(), month = date.monthShort())
                                Column(Modifier.weight(1f)) {
                                    Text(a.styleName, style = MaterialTheme.typography.titleMedium)
                                    Text(date.longText(), style = MaterialTheme.typography.bodyMedium)
                                    Text(start.timeText() + " - " + end.timeText(), style = MaterialTheme.typography.bodyMedium)
                                }
                                Text(
                                    stringResource(R.string.money_format, a.price),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${a.customerPhone}")))
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) { Text(stringResource(R.string.appt_call)) }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${a.customerPhone}")))
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) { Text(stringResource(R.string.appt_sms)) }
                    }

                    actions.forEachIndexed { index, (target, label) ->
                        val content = @Composable {
                            if (s.busy && index == 0) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            else Text(stringResource(label))
                        }
                        if (index == 0) {
                            Button(onClick = { vm.setStatus(target) }, enabled = !s.busy, modifier = Modifier.fillMaxWidth().height(52.dp)) { content() }
                        } else {
                            OutlinedButton(onClick = { vm.setStatus(target) }, enabled = !s.busy, modifier = Modifier.fillMaxWidth().height(52.dp)) { content() }
                        }
                    }

                    if (status == BookingStatus.BOOKED || status == BookingStatus.ARRIVED) {
                        TextButton(onClick = { confirmCancel = true }, enabled = !s.busy, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.error)
                        }
                    }

                    if (s.error) {
                        Text(stringResource(R.string.error_save_failed), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    if (confirmCancel) {
        AlertDialog(
            onDismissRequest = { confirmCancel = false },
            title = { Text(stringResource(R.string.cancel_title)) },
            text = { Text(stringResource(R.string.cancel_message)) },
            confirmButton = {
                TextButton(onClick = { confirmCancel = false; vm.setStatus(BookingStatus.CANCELLED) }) {
                    Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmCancel = false }) { Text(stringResource(R.string.keep_booking)) }
            },
        )
    }
}

package com.natiopia.queue.customer.ui.bookings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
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
import com.natiopia.queue.core.logic.toLocalDateTime
import com.natiopia.queue.core.model.BookingStatus
import com.natiopia.queue.core.ui.StylePhoto
import com.natiopia.queue.customer.R
import com.natiopia.queue.customer.ui.components.StatusChip
import com.natiopia.queue.customer.ui.components.SubScreen
import com.natiopia.queue.customer.ui.components.longText
import com.natiopia.queue.customer.ui.components.timeText
import com.natiopia.queue.customer.ui.components.toBookingStatus

@Composable
fun BookingDetailScreen(onBack: () -> Unit, vm: BookingDetailViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var confirm by remember { mutableStateOf(false) }

    SubScreen(stringResource(R.string.booking_title), onBack) { padding ->
        val a = s.appointment
        when {
            s.loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            a == null -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.booking_not_found), modifier = Modifier.padding(32.dp))
            }
            else -> {
                val status = a.status.toBookingStatus()
                val start = a.startTime.toLocalDateTime()
                val end = a.endTime.toLocalDateTime()
                val canCancel = s.canCancel(System.currentTimeMillis())
                val tooLate = status == BookingStatus.BOOKED && !canCancel
                val phone = s.shop?.phone.orEmpty()

                Column(
                    Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(a.styleName, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                                StatusChip(status)
                            }
                            Text(start.toLocalDate().longText() + "  ·  " + start.timeText() + " - " + end.timeText())
                            Text(stringResource(R.string.style_price_format, a.price))
                        }
                    }

                    if (phone.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))) }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(stringResource(R.string.booking_call_shop)) }
                    }

                    if (canCancel) {
                        TextButton(onClick = { confirm = true }, enabled = !s.cancelling, modifier = Modifier.fillMaxWidth()) {
                            if (s.cancelling) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            else Text(stringResource(R.string.booking_cancel), color = MaterialTheme.colorScheme.error)
                        }
                    }
                    if (tooLate) Text(stringResource(R.string.booking_cancel_closed), style = MaterialTheme.typography.bodyMedium)
                    if (s.error) Text(stringResource(R.string.error_cancel), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text(stringResource(R.string.booking_cancel_title)) },
            text = { Text(stringResource(R.string.booking_cancel_message)) },
            confirmButton = {
                TextButton(onClick = { confirm = false; vm.cancel() }) {
                    Text(stringResource(R.string.booking_cancel), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text(stringResource(R.string.booking_keep)) } },
        )
    }
}

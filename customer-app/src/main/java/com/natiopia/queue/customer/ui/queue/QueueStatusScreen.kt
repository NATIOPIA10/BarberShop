package com.natiopia.queue.customer.ui.queue

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.natiopia.queue.core.model.QueueEntry
import com.natiopia.queue.core.model.QueueStatus
import com.natiopia.queue.core.ui.EmptyState
import com.natiopia.queue.customer.R
import com.natiopia.queue.customer.ui.components.SubScreen

@Composable
fun QueueStatusScreen(onHome: () -> Unit, vm: QueueStatusViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    var confirmLeave by remember { mutableStateOf(false) }

    SubScreen(stringResource(R.string.queue_status_title), onHome) { padding ->
        val entry = s.entry
        when {
            s.loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            entry == null -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(icon = Icons.Filled.Info, title = stringResource(R.string.queue_not_found))
            }
            else -> {
                val status = runCatching { QueueStatus.valueOf(entry.status) }.getOrDefault(QueueStatus.WAITING)
                Column(
                    Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    StatusHero(status = status, position = s.position, waitMin = s.waitMin)
                    TicketCard(entry)

                    if (status == QueueStatus.WAITING) {
                        OutlinedButton(
                            onClick = { confirmLeave = true },
                            enabled = !s.leaving,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        ) {
                            if (s.leaving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            else Text(stringResource(R.string.queue_leave))
                        }
                    } else {
                        Button(onClick = onHome, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                            Text(stringResource(R.string.queue_back_home))
                        }
                    }
                    if (s.error) {
                        Text(stringResource(R.string.error_leave_failed), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text(stringResource(R.string.queue_leave_title)) },
            text = { Text(stringResource(R.string.queue_leave_message)) },
            confirmButton = {
                TextButton(onClick = { confirmLeave = false; vm.leave() }) {
                    Text(stringResource(R.string.queue_leave), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmLeave = false }) { Text(stringResource(R.string.queue_stay)) } },
        )
    }
}

/** The big colored card at the top: position and wait while waiting, a clear message otherwise. */
@Composable
private fun StatusHero(status: QueueStatus, position: Int, waitMin: Int) {
    val c = MaterialTheme.colorScheme
    val (container, content) = when (status) {
        QueueStatus.WAITING -> c.primary to c.onPrimary
        QueueStatus.IN_SERVICE -> c.tertiary to c.onTertiary
        QueueStatus.DONE -> c.tertiaryContainer to c.onTertiaryContainer
        QueueStatus.LEFT, QueueStatus.NO_SHOW -> c.surfaceVariant to c.onSurfaceVariant
    }
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (status) {
                QueueStatus.WAITING -> {
                    Text(
                        stringResource(R.string.queue_position, position.coerceAtLeast(1)),
                        style = MaterialTheme.typography.displayMedium,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        if (position <= 1) stringResource(R.string.queue_next)
                        else stringResource(R.string.queue_ahead, position - 1),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.queue_wait_estimate, waitMin),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.large)
                            .background(Color.White.copy(alpha = 0.16f))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
                QueueStatus.IN_SERVICE -> Text(
                    stringResource(R.string.queue_in_service),
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                )
                QueueStatus.DONE -> Text(
                    stringResource(R.string.queue_finished),
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                )
                QueueStatus.LEFT -> Text(
                    stringResource(R.string.queue_left),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
                QueueStatus.NO_SHOW -> Text(
                    stringResource(R.string.queue_no_show),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun TicketCard(entry: QueueEntry) {
    val c = MaterialTheme.colorScheme
    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(Modifier.size(52.dp).clip(CircleShape).background(c.secondaryContainer), contentAlignment = Alignment.Center) {
                Text(entry.ticketNumber.toString(), style = MaterialTheme.typography.titleLarge, color = c.onSecondaryContainer)
            }
            Column(Modifier.weight(1f)) {
                Text(entry.styleName, style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.style_price_format, entry.price),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.onSurfaceVariant,
                )
            }
        }
    }
}

package com.natiopia.queue.barber.ui.blocked

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.natiopia.queue.barber.R
import com.natiopia.queue.barber.ui.components.SubScreen
import com.natiopia.queue.barber.ui.components.shortText
import com.natiopia.queue.barber.ui.components.timeText
import com.natiopia.queue.core.logic.toLocalDateTime
import com.natiopia.queue.core.model.BlockedTime

@Composable
fun BlockedTimesScreen(
    onBack: () -> Unit,
    onAdd: () -> Unit,
    vm: BlockedTimesViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    var toDelete by remember { mutableStateOf<BlockedTime?>(null) }

    SubScreen(stringResource(R.string.blocked_title), onBack) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                s.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                s.items.isEmpty() -> Text(
                    stringResource(if (s.error) R.string.error_unknown else R.string.blocked_empty),
                    modifier = Modifier.align(Alignment.Center).padding(32.dp),
                    textAlign = TextAlign.Center,
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(s.items, key = { b -> b.id }) { b ->
                        BlockedCard(b, onDelete = { toDelete = b })
                    }
                }
            }
            FloatingActionButton(
                onClick = onAdd,
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            ) { Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.blocked_add)) }
        }
    }

    toDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text(stringResource(R.string.blocked_delete_title)) },
            text = { Text(stringResource(R.string.blocked_delete_message)) },
            confirmButton = {
                TextButton(onClick = { toDelete = null; vm.delete(item) }) {
                    Text(stringResource(R.string.remove), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun BlockedCard(b: BlockedTime, onDelete: () -> Unit) {
    val start = b.startTime.toLocalDateTime()
    val end = b.endTime.toLocalDateTime()
    val whenText = if (start.toLocalDate() == end.toLocalDate()) {
        start.toLocalDate().shortText() + "  ·  " + start.timeText() + " - " + end.timeText()
    } else {
        start.toLocalDate().shortText() + " " + start.timeText() + "  →  " +
            end.toLocalDate().shortText() + " " + end.timeText()
    }
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(whenText, style = MaterialTheme.typography.titleMedium)
                Text(
                    b.reason.ifBlank { stringResource(R.string.block_reason_none) },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.remove))
            }
        }
    }
}

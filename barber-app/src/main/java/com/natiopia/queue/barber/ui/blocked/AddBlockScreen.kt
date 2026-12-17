package com.natiopia.queue.barber.ui.blocked

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.natiopia.queue.barber.R
import com.natiopia.queue.barber.ui.components.DateField
import com.natiopia.queue.barber.ui.components.SubScreen
import com.natiopia.queue.barber.ui.components.TimeField

@Composable
fun AddBlockScreen(onBack: () -> Unit, vm: AddBlockViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(s.done) { if (s.done) onBack() }

    SubScreen(stringResource(R.string.add_block_title), onBack) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DateField(stringResource(R.string.block_from_date), s.startDate, vm::onStartDate, Modifier.weight(1f))
                DateField(stringResource(R.string.block_until_date), s.endDate, vm::onEndDate, Modifier.weight(1f))
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.block_all_day), Modifier.weight(1f))
                Switch(checked = s.allDay, onCheckedChange = vm::onAllDay)
            }

            if (!s.allDay) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeField(stringResource(R.string.block_from), s.from, vm::onFrom, Modifier.weight(1f))
                    TimeField(stringResource(R.string.block_to), s.to, vm::onTo, Modifier.weight(1f))
                }
            }

            OutlinedTextField(
                value = s.reason, onValueChange = vm::onReason, singleLine = true,
                label = { Text(stringResource(R.string.block_reason)) },
                modifier = Modifier.fillMaxWidth(),
            )

            s.error?.let { error ->
                Text(
                    stringResource(
                        when (error) {
                            AddBlockError.INVALID_RANGE -> R.string.error_block_range
                            AddBlockError.IN_PAST -> R.string.error_block_past
                            AddBlockError.SAVE_FAILED -> R.string.error_save_failed
                        }
                    ),
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Button(onClick = { vm.save() }, enabled = !s.busy, modifier = Modifier.fillMaxWidth()) {
                if (s.busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                else Text(stringResource(R.string.block_save))
            }
        }
    }

    s.conflictCount?.let { count ->
        AlertDialog(
            onDismissRequest = vm::dismissConflict,
            title = { Text(stringResource(R.string.block_conflict_title)) },
            text = { Text(stringResource(R.string.block_conflict_message, count)) },
            confirmButton = {
                TextButton(onClick = { vm.save(confirmed = true) }) { Text(stringResource(R.string.block_add_anyway)) }
            },
            dismissButton = { TextButton(onClick = vm::dismissConflict) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

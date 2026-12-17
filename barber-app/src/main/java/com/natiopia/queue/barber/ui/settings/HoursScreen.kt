package com.natiopia.queue.barber.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.natiopia.queue.barber.R
import com.natiopia.queue.barber.ui.components.SubScreen
import com.natiopia.queue.barber.ui.components.TimeField
import com.natiopia.queue.core.model.WorkingDay
import java.time.DayOfWeek
import java.time.format.TextStyle as DayTextStyle
import java.util.Locale

@Composable
fun HoursScreen(onBack: () -> Unit, vm: HoursViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()

    SubScreen(stringResource(R.string.hours_title), onBack) { padding ->
        if (s.loading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.hours_slot_step), style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(15, 30).forEach { step ->
                                val label = @Composable { Text(stringResource(R.string.hours_minutes, step)) }
                                if (s.stepMin == step) Button(onClick = { vm.setStep(step) }) { label() }
                                else OutlinedButton(onClick = { vm.setStep(step) }) { label() }
                            }
                        }
                    }
                }
                items(DayOfWeek.values().toList()) { day ->
                    DayCard(day, s.days.getValue(day), vm)
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        s.error?.let {
                            Text(
                                stringResource(
                                    if (it == HoursError.INVALID_TIMES) R.string.error_invalid_times
                                    else R.string.error_save_failed
                                ),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        if (s.saved) Text(stringResource(R.string.saved), color = MaterialTheme.colorScheme.primary)
                        Button(onClick = vm::save, enabled = !s.saving, modifier = Modifier.fillMaxWidth()) {
                            if (s.saving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            else Text(stringResource(R.string.save))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCard(day: DayOfWeek, w: WorkingDay, vm: HoursViewModel) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    day.getDisplayName(DayTextStyle.FULL, Locale.getDefault()),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (!w.open) {
                    Text(stringResource(R.string.hours_closed), modifier = Modifier.padding(end = 12.dp))
                }
                Switch(checked = w.open, onCheckedChange = { vm.setOpen(day, it) })
            }
            if (w.open) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeField(stringResource(R.string.hours_open), w.openTime, { vm.setOpenTime(day, it) }, Modifier.weight(1f))
                    TimeField(stringResource(R.string.hours_close), w.closeTime, { vm.setCloseTime(day, it) }, Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = w.breakStart != null, onCheckedChange = { vm.setBreak(day, it) })
                    Text(stringResource(R.string.hours_break))
                }
                if (w.breakStart != null && w.breakEnd != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TimeField(stringResource(R.string.hours_break_start), w.breakStart!!, { vm.setBreakStart(day, it) }, Modifier.weight(1f))
                        TimeField(stringResource(R.string.hours_break_end), w.breakEnd!!, { vm.setBreakEnd(day, it) }, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

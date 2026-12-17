package com.natiopia.queue.customer.ui.time

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.natiopia.queue.core.logic.toEpochMillis
import com.natiopia.queue.core.model.HairStyle
import com.natiopia.queue.core.ui.EmptyState
import com.natiopia.queue.core.ui.StepIndicator
import com.natiopia.queue.core.ui.StylePhoto
import com.natiopia.queue.customer.R
import com.natiopia.queue.customer.ui.components.SubScreen
import com.natiopia.queue.customer.ui.components.shortDay
import com.natiopia.queue.customer.ui.components.timeText
import java.time.LocalDate

@Composable
fun TimeScreen(
    onBack: () -> Unit,
    onPick: (startMillis: Long) -> Unit,
    vm: TimeViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()

    // Coming back from the confirm screen (for example slot taken): re-check which times are free.
    LifecycleResumeEffect(Unit) {
        if (!vm.state.value.loading && vm.state.value.selected != null) vm.refresh()
        onPauseOrDispose { }
    }

    SubScreen(stringResource(R.string.time_title), onBack) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                s.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                s.error == TimeError.NO_HOURS -> EmptyState(
                    icon = Icons.Filled.DateRange,
                    title = stringResource(R.string.time_no_hours),
                    modifier = Modifier.align(Alignment.Center),
                )
                s.error == TimeError.LOAD_FAILED && s.style == null -> Column(
                    Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    EmptyState(icon = Icons.Filled.Info, title = stringResource(R.string.error_load))
                    Button(onClick = vm::load) { Text(stringResource(R.string.retry)) }
                }
                else -> TimeGrid(s, onSelectDate = vm::selectDate, onPick = onPick, onRetry = vm::refresh)
            }
        }
    }
}

@Composable
private fun TimeGrid(
    s: TimeUiState,
    onSelectDate: (LocalDate) -> Unit,
    onPick: (Long) -> Unit,
    onRetry: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    LazyVerticalGrid(
        columns = GridCells.Adaptive(96.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) { StepIndicator(current = 1, total = 2) }

        s.style?.let { style ->
            item(span = { GridItemSpan(maxLineSpan) }) { StyleSummary(style) }
        }

        if (s.closedToday) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = colors.errorContainer, contentColor = colors.onErrorContainer),
                ) {
                    Text(
                        stringResource(R.string.time_closed_today),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(s.dates) { date ->
                    DateChip(
                        date = date,
                        selected = date == s.selected,
                        enabled = date in s.openDates,
                        onClick = { onSelectDate(date) },
                    )
                }
            }
        }

        when {
            s.timesLoading -> item(span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            s.error == TimeError.LOAD_FAILED -> item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.error_load), textAlign = TextAlign.Center)
                    Button(onClick = onRetry) { Text(stringResource(R.string.retry)) }
                }
            }
            s.times.isEmpty() -> item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyState(
                    icon = Icons.Filled.DateRange,
                    title = stringResource(
                        if (s.selected == null || s.selected !in s.openDates) R.string.time_closed
                        else R.string.time_no_slots
                    ),
                )
            }
            else -> items(s.times) { time ->
                TimeChip(text = time.timeText(), onClick = { onPick(time.toEpochMillis()) })
            }
        }
    }
}

@Composable
private fun StyleSummary(style: HairStyle) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StylePhoto(style.photoBase64, Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)))
            Column(Modifier.weight(1f)) {
                Text(style.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.style_price_format, style.price) + "  ·  " +
                        stringResource(R.string.style_duration_format, style.durationMin),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DateChip(date: LocalDate, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val background = when {
        selected -> c.primary
        enabled -> c.surface
        else -> c.surfaceVariant
    }
    val content = when {
        selected -> c.onPrimary
        enabled -> c.onSurface
        else -> c.onSurfaceVariant.copy(alpha = 0.5f)
    }
    Column(
        Modifier
            .width(64.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(date.shortDay(), style = MaterialTheme.typography.labelMedium, color = content)
        Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.titleLarge, color = content)
    }
}

@Composable
private fun TimeChip(text: String, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.surface)
            .border(1.dp, c.outlineVariant, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = c.primary)
    }
}

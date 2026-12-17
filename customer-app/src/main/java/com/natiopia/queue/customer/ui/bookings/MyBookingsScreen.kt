package com.natiopia.queue.customer.ui.bookings

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.natiopia.queue.core.logic.toLocalDateTime
import com.natiopia.queue.core.model.Appointment
import com.natiopia.queue.core.model.BookingStatus
import com.natiopia.queue.core.ui.DateBlock
import com.natiopia.queue.core.ui.EmptyState
import com.natiopia.queue.customer.R
import com.natiopia.queue.customer.ui.components.StatusChip
import com.natiopia.queue.customer.ui.components.SubScreen
import com.natiopia.queue.customer.ui.components.monthShort
import com.natiopia.queue.customer.ui.components.shortDay
import com.natiopia.queue.customer.ui.components.timeText
import com.natiopia.queue.customer.ui.components.toBookingStatus
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun MyBookingsScreen(onBack: () -> Unit, onOpen: (String) -> Unit, vm: MyBookingsViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()

    val zone = ZoneId.systemDefault()
    val today = LocalDate.now()
    val todayStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
    val tomorrowStart = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

    val pastList = s.bookings
        .filter { it.startTime < todayStart || it.status == BookingStatus.CANCELLED.name || it.status == BookingStatus.NO_SHOW.name }
        .sortedByDescending { it.startTime }

    val todayList = s.bookings
        .filter { it.startTime in todayStart until tomorrowStart && it.status != BookingStatus.CANCELLED.name && it.status != BookingStatus.NO_SHOW.name }
        .sortedBy { it.startTime }

    val futureList = s.bookings
        .filter { it.startTime >= tomorrowStart && it.status != BookingStatus.CANCELLED.name && it.status != BookingStatus.NO_SHOW.name }
        .sortedBy { it.startTime }

    var tab by rememberSaveable {
        mutableIntStateOf(if (todayList.isNotEmpty()) 1 else if (futureList.isNotEmpty()) 2 else 0)
    }

    val shown = when (tab) {
        0 -> pastList
        1 -> todayList
        else -> futureList
    }

    SubScreen(stringResource(R.string.my_bookings_title), onBack) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            TabRow(
                selectedTabIndex = tab,
                containerColor = Color.White,
                contentColor = Color(0xFFFF7D13),
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[tab]),
                        color = Color(0xFFFF7D13)
                    )
                }
            ) {
                Tab(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    text = {
                        Text(
                            "Past (${pastList.size})",
                            fontWeight = if (tab == 0) FontWeight.Bold else FontWeight.Medium,
                            color = if (tab == 0) Color(0xFFFF7D13) else Color(0xFF777777)
                        )
                    }
                )
                Tab(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    text = {
                        Text(
                            "Today (${todayList.size})",
                            fontWeight = if (tab == 1) FontWeight.Bold else FontWeight.Medium,
                            color = if (tab == 1) Color(0xFFFF7D13) else Color(0xFF777777)
                        )
                    }
                )
                Tab(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    text = {
                        Text(
                            "Future (${futureList.size})",
                            fontWeight = if (tab == 2) FontWeight.Bold else FontWeight.Medium,
                            color = if (tab == 2) Color(0xFFFF7D13) else Color(0xFF777777)
                        )
                    }
                )
            }
            Box(Modifier.fillMaxSize()) {
                when {
                    s.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = Color(0xFFFF7D13))
                    s.error -> EmptyState(
                        icon = Icons.Filled.Info,
                        title = stringResource(R.string.error_load),
                        modifier = Modifier.align(Alignment.Center),
                    )
                    shown.isEmpty() -> EmptyState(
                        icon = Icons.Filled.DateRange,
                        title = when (tab) {
                            0 -> "No past bookings"
                            1 -> "No bookings today"
                            else -> "No future bookings"
                        },
                        modifier = Modifier.align(Alignment.Center),
                    )
                    else -> LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(shown, key = { a -> a.id }) { a -> BookingCard(a) { onOpen(a.id) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookingCard(a: Appointment, onClick: () -> Unit) {
    val start = a.startTime.toLocalDateTime()
    val date = start.toLocalDate()
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            DateBlock(weekday = date.shortDay(), day = date.dayOfMonth.toString(), month = date.monthShort())
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(a.styleName, style = MaterialTheme.typography.titleMedium)
                Text(start.timeText(), style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(R.string.style_price_format, a.price),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            StatusChip(a.status.toBookingStatus())
        }
    }
}

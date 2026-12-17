package com.natiopia.queue.barber.ui.bookings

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.natiopia.queue.barber.R
import com.natiopia.queue.barber.ui.components.StatusChip
import com.natiopia.queue.barber.ui.components.monthShort
import com.natiopia.queue.barber.ui.components.weekdayShort
import com.natiopia.queue.barber.ui.components.timeText
import com.natiopia.queue.barber.ui.components.toBookingStatus
import com.natiopia.queue.core.logic.toLocalDateTime
import com.natiopia.queue.core.model.Appointment
import com.natiopia.queue.core.ui.DateBlock
import com.natiopia.queue.core.ui.EmptyState
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun BookingsScreen(
    onOpen: (String) -> Unit,
    vm: BookingsViewModel = hiltViewModel()
) {
    val s by vm.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(1) } // Default to Today (tab 1)

    val zone = ZoneId.systemDefault()
    val today = LocalDate.now()
    val todayStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
    val tomorrowStart = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

    val pastList = s.appointments.filter { it.startTime < todayStart }.sortedByDescending { it.startTime }
    val todayList = s.appointments.filter { it.startTime in todayStart until tomorrowStart }.sortedBy { it.startTime }
    val futureList = s.appointments.filter { it.startTime >= tomorrowStart }.sortedBy { it.startTime }

    val currentList = when (tab) {
        0 -> pastList
        1 -> todayList
        else -> futureList
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFFF9F9F9))
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Appointments",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0E0E0E)
                )
            }

            // 3 Tabs: Past, Today, Future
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
                        title = stringResource(R.string.error_unknown),
                        modifier = Modifier.align(Alignment.Center)
                    )
                    currentList.isEmpty() -> EmptyState(
                        icon = Icons.Filled.DateRange,
                        title = when (tab) {
                            0 -> "No past appointments"
                            1 -> "No appointments today"
                            else -> "No future appointments"
                        },
                        modifier = Modifier.align(Alignment.Center)
                    )
                    else -> LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(currentList, key = { a -> a.id }) { a ->
                            AppointmentItemCard(a, onClick = { onOpen(a.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppointmentItemCard(a: Appointment, onClick: () -> Unit) {
    val start = a.startTime.toLocalDateTime()
    val date = start.toLocalDate()

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            DateBlock(
                weekday = date.weekdayShort(),
                day = date.dayOfMonth.toString(),
                month = date.monthShort()
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = a.customerName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0E0E0E)
                )
                Text(
                    text = "${a.styleName} · ${start.timeText()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF666666)
                )
                Text(
                    text = "${a.price} birr",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFFF7D13)
                )
            }
            StatusChip(a.status.toBookingStatus())
        }
    }
}

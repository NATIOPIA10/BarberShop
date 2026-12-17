package com.natiopia.queue.barber.ui.today

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.natiopia.queue.barber.R
import com.natiopia.queue.barber.ui.components.QueueStatusChip
import com.natiopia.queue.barber.ui.components.StatusChip
import com.natiopia.queue.barber.ui.components.longText
import com.natiopia.queue.barber.ui.components.timeText
import com.natiopia.queue.barber.ui.components.toBookingStatus
import com.natiopia.queue.barber.ui.components.toQueueStatus
import com.natiopia.queue.core.logic.toLocalDateTime
import com.natiopia.queue.core.model.Appointment
import com.natiopia.queue.core.model.BookingStatus
import com.natiopia.queue.core.model.HairStyle
import com.natiopia.queue.core.model.QueueEntry
import com.natiopia.queue.core.model.QueueStatus
import com.natiopia.queue.core.model.isClosedOn
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun TodayScreen(onOpen: (String) -> Unit, vm: TodayViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showWalkIn by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    val isToday = s.date == LocalDate.now()

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFFF9F9F9))
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            TopHeader(s, onOpenNotifications = { showNotifications = true })

            DashboardTitleRow()

            DaySelectorRow(s.date, onPrev = vm::prevDay, onNext = vm::nextDay)

            StatsProgressCard(s)

            ModeSelectorTabs(tab = tab, onSelectTab = { tab = it })

            ShopControls(s, isToday, vm)

            Column(
                Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (tab == 0) "Current Queue" else "Appointments",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0E0E0E)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFFFEBDC))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (tab == 0) s.waitingCount.toString() else s.activeBookings.toString(),
                                color = Color(0xFFFF7D13),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = "View All >",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFF7D13),
                        modifier = Modifier.clickable { }
                    )
                }

                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF3F3F6)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        when {
                            s.loading -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally).padding(24.dp))
                            s.error -> Text(
                                stringResource(R.string.error_unknown),
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(24.dp),
                                textAlign = TextAlign.Center
                            )
                            tab == 0 -> QueueSectionContent(s, vm)
                            else -> AppointmentSectionContent(s, onOpen, vm)
                        }
                    }
                }

                if (tab == 0 && s.queue.any { it.status == QueueStatus.WAITING.name }) {
                    Button(
                        onClick = {
                            val next = s.queue.firstOrNull { it.status == QueueStatus.WAITING.name }
                            if (next != null) {
                                vm.setQueueStatus(next, QueueStatus.IN_SERVICE)
                            }
                        },
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF7D13)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White)
                            Text(
                                "Call Next Customer",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                Spacer(Modifier.height(80.dp))
            }
        }

        if (tab == 0 && isToday) {
            FloatingActionButton(
                onClick = { showWalkIn = true },
                containerColor = Color(0xFFFF7D13),
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 20.dp),
            ) { Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.walkin_add)) }
        }
    }

    if (showNotifications) {
        NotificationsDialog(
            s = s,
            onDismiss = { showNotifications = false },
            onStartQueue = { entry ->
                vm.setQueueStatus(entry, QueueStatus.IN_SERVICE)
            },
            onOpenAppointment = { id ->
                onOpen(id)
            }
        )
    }

    if (showWalkIn) {
        WalkInDialog(
            styles = s.styles,
            onDismiss = { showWalkIn = false },
            onAdd = { style, name, phone ->
                showWalkIn = false
                vm.addWalkIn(style, name, phone)
            },
        )
    }
}

/** Top Header with logo, separator, shop name, and notification bell. */
@Composable
private fun TopHeader(s: TodayUiState, onOpenNotifications: () -> Unit) {
    val totalNew = s.waitingCount + s.activeBookings

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.app_logo),
                contentDescription = "Logo",
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(22.dp)
                    .background(Color(0xFFCCCCCC))
            )
            Text(
                text = s.shop?.name.takeIf { !it.isNullOrBlank() } ?: "Melke Barbershop",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF111111)
            )
        }
        Box(contentAlignment = Alignment.TopEnd) {
            IconButton(onClick = onOpenNotifications) {
                Icon(
                    Icons.Filled.Notifications,
                    contentDescription = "Notifications",
                    tint = Color(0xFF111111),
                    modifier = Modifier.size(24.dp)
                )
            }
            if (totalNew > 0) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp, end = 6.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF7D13))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (totalNew > 9) "9+" else totalNew.toString(),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/** Admin Dashboard title row with right logo badge. */
@Composable
private fun DashboardTitleRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Admin Dashboard",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF777777)
            )
            Text(
                text = "Dashboard",
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 32.sp),
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0E0E0E)
            )
        }
        Surface(
            modifier = Modifier.size(64.dp),
            shape = CircleShape,
            color = Color.White,
            shadowElevation = 6.dp
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = R.drawable.app_logo),
                    contentDescription = "Logo Badge",
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            }
        }
    }
}

/** Day Selector controls. */
@Composable
private fun DaySelectorRow(date: LocalDate, onPrev: () -> Unit, onNext: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onPrev) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Prev Day", tint = Color(0xFF0E0E0E))
            }
            Text(
                text = date.longText(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0E0E0E)
            )
            IconButton(onClick = onNext) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next Day", tint = Color(0xFF0E0E0E))
            }
        }
        ClockText()
    }
}

@Composable
private fun ClockText() {
    val now by produceState(initialValue = LocalTime.now()) {
        while (true) {
            value = LocalTime.now()
            delay(1_000)
        }
    }
    Text(
        text = now.timeText(),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = Color(0xFFFF7D13)
    )
}

/** Dark Hero Card displaying stats and progress bar. */
@Composable
private fun StatsProgressCard(s: TodayUiState) {
    val total = (s.queue.size + s.appointments.size).coerceAtLeast(1)
    val progressPercent = ((s.doneCount.toFloat() / total) * 100).toInt().coerceIn(10, 100)

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF161618), contentColor = Color.White),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatCol(number = s.waitingCount.toString(), label = "Waiting")
                Box(modifier = Modifier.width(1.dp).height(36.dp).background(Color(0xFF333336)))
                StatCol(number = s.activeBookings.toString(), label = "Bookings")
                Box(modifier = Modifier.width(1.dp).height(36.dp).background(Color(0xFF333336)))
                StatCol(number = s.doneCount.toString(), label = "Completed")
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF2C2C2E))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressPercent / 100f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFFF7D13))
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Today's progress",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFAAAAAA)
                    )
                    Text(
                        text = "$progressPercent%",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCol(number: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = number,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFAAAAAA)
        )
    }
}

/** Mode Selector cards (Queue vs Appointments). */
@Composable
private fun ModeSelectorTabs(tab: Int, onSelectTab: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ModeTabCard(
            title = stringResource(R.string.queue_tab),
            subtitle = "Manage live queue",
            icon = Icons.Filled.Person,
            selected = tab == 0,
            onClick = { onSelectTab(0) },
            modifier = Modifier.weight(1f)
        )
        ModeTabCard(
            title = stringResource(R.string.appointments_tab),
            subtitle = "View & manage bookings",
            icon = Icons.Filled.DateRange,
            selected = tab == 1,
            onClick = { onSelectTab(1) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ModeTabCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) Color(0xFFFF7D13) else Color(0xFFF3F3F6)
    val contentColor = if (selected) Color.White else Color(0xFF0E0E0E)
    val iconBg = if (selected) Color(0x33FFFFFF) else Color(0xFFFFEBDC)
    val iconTint = if (selected) Color.White else Color(0xFFFF7D13)

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = bg, contentColor = contentColor),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            }
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = if (selected) 0.9f else 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ShopControls(s: TodayUiState, isToday: Boolean, vm: TodayViewModel) {
    val shop = s.shop ?: return
    val closedToday = shop.isClosedOn(LocalDate.now())
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF3F3F6)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                SwitchBlock(
                    label = stringResource(R.string.today_open_switch),
                    checked = !closedToday,
                    onChange = vm::setOpenToday,
                    modifier = Modifier.weight(1f),
                )
                if (isToday) {
                    SwitchBlock(
                        label = stringResource(R.string.queue_open_switch),
                        checked = !shop.queuePaused,
                        onChange = vm::setQueueOpen,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (closedToday) {
                Text(
                    stringResource(R.string.today_closed_note),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun SwitchBlock(label: String, checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

// ---------------------------------------------------------------- queue content

@Composable
private fun QueueSectionContent(s: TodayUiState, vm: TodayViewModel) {
    val context = LocalContext.current
    val smsText = stringResource(R.string.sms_text, s.shop?.name.orEmpty())

    if (s.queue.isEmpty()) {
        Text(
            stringResource(R.string.queue_empty),
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            textAlign = TextAlign.Center,
            color = Color(0xFF777777)
        )
        return
    }

    val isActive = { e: QueueEntry ->
        e.status == QueueStatus.IN_SERVICE.name || e.status == QueueStatus.WAITING.name
    }
    val active = s.queue.filter(isActive)
        .sortedWith(compareBy({ if (it.status == QueueStatus.IN_SERVICE.name) 0 else 1 }, { it.ticketNumber }))
    val stepMin = s.shop?.slotStepMin ?: 12

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        active.forEachIndexed { index, e ->
            QueueRowItem(
                position = index + 1,
                entry = e,
                estMin = index * stepMin,
                canStart = !s.hasInService,
                onStart = { vm.setQueueStatus(e, QueueStatus.IN_SERVICE) },
                onDone = { vm.setQueueStatus(e, QueueStatus.DONE) },
                onNoShow = { vm.setQueueStatus(e, QueueStatus.NO_SHOW) },
                onNotify = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${e.customerPhone}"))
                                .putExtra("sms_body", smsText)
                        )
                    }
                }
            )
            if (index < active.size - 1) {
                HorizontalDivider(color = Color(0xFFE5E5EA))
            }
        }
    }
}

@Composable
private fun QueueRowItem(
    position: Int,
    entry: QueueEntry,
    estMin: Int,
    canStart: Boolean,
    onStart: () -> Unit,
    onDone: () -> Unit,
    onNoShow: () -> Unit,
    onNotify: () -> Unit,
) {
    val status = entry.status.toQueueStatus()
    val inService = status == QueueStatus.IN_SERVICE

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF5EBE6)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = position.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF111111)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.customerName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF111111),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.styleName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF666666)
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (inService) Color(0xFFE5F6EB) else Color(0xFFFFF0E6))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (inService) "In Service" else "~ $estMin min",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (inService) Color(0xFF108237) else Color(0xFFE65100)
                )
            }
        }

        if (status == QueueStatus.WAITING) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onStart,
                    enabled = canStart,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF7D13)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.queue_start), maxLines = 1)
                }
                OutlinedButton(onClick = onNoShow, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.queue_no_show), maxLines = 1)
                }
            }
        } else if (inService) {
            Button(
                onClick = onDone,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF108237)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.queue_done))
            }
        }
    }
}

// ---------------------------------------------------------------- appointments content

@Composable
private fun AppointmentSectionContent(s: TodayUiState, onOpen: (String) -> Unit, vm: TodayViewModel) {
    if (s.appointments.isEmpty()) {
        Text(
            stringResource(R.string.today_empty),
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            textAlign = TextAlign.Center,
            color = Color(0xFF777777)
        )
        return
    }

    val nowMillis by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            delay(30_000)
            value = System.currentTimeMillis()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        s.appointments.forEachIndexed { index, a ->
            val start = a.startTime.toLocalDateTime()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(a.id) }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFFEBDC))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = start.timeText(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFF7D13)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = a.customerName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0E0E0E)
                    )
                    Text(
                        text = a.styleName + " · " + stringResource(R.string.money_format, a.price),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF666666)
                    )
                }
                StatusChip(a.status.toBookingStatus())
            }
            if (index < s.appointments.size - 1) {
                HorizontalDivider(color = Color(0xFFE5E5EA))
            }
        }
    }
}

@Composable
private fun WalkInDialog(
    styles: List<HairStyle>,
    onDismiss: () -> Unit,
    onAdd: (HairStyle, String, String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var selectedId by remember { mutableStateOf(styles.firstOrNull()?.id.orEmpty()) }
    val selected = styles.firstOrNull { it.id == selectedId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.walkin_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it }, singleLine = true,
                    label = { Text(stringResource(R.string.walkin_name)) },
                )
                OutlinedTextField(
                    value = phone, onValueChange = { phone = it }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    label = { Text(stringResource(R.string.walkin_phone)) },
                )
                Text(stringResource(R.string.walkin_choose_style), style = MaterialTheme.typography.titleSmall)
                if (styles.isEmpty()) {
                    Text(stringResource(R.string.walkin_no_styles))
                } else {
                    Column(Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState())) {
                        styles.forEach { style ->
                            Row(
                                Modifier.fillMaxWidth().clickable { selectedId = style.id },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = style.id == selectedId, onClick = { selectedId = style.id })
                                Text(style.name + "  ·  " + stringResource(R.string.money_format, style.price))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { selected?.let { onAdd(it, name, phone) } },
                enabled = selected != null && name.isNotBlank(),
            ) { Text(stringResource(R.string.walkin_add)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun NotificationsDialog(
    s: TodayUiState,
    onDismiss: () -> Unit,
    onStartQueue: (QueueEntry) -> Unit,
    onOpenAppointment: (String) -> Unit,
) {
    val waitingQueue = s.queue.filter { it.status == QueueStatus.WAITING.name }
    val bookedAppts = s.appointments.filter { it.status == BookingStatus.BOOKED.name }
    val isEmpty = waitingQueue.isEmpty() && bookedAppts.isEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Notifications, contentDescription = null, tint = Color(0xFFFF7D13))
                Text("New Requests & Queue", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (isEmpty) {
                    Text(
                        "No new queue entries or appointment requests right now.",
                        color = Color(0xFF777777),
                        modifier = Modifier.padding(vertical = 16.dp).fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                } else {
                    if (waitingQueue.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Live Queue Waiting (${waitingQueue.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFF7D13)
                            )
                            waitingQueue.forEach { q ->
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF3F3F6)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .padding(12.dp)
                                            .fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "#${q.ticketNumber} · ${q.customerName}",
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                "${q.styleName} · ${q.price} birr",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFF666666)
                                            )
                                        }
                                        Button(
                                            onClick = { onDismiss(); onStartQueue(q) },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF7D13)),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text("Start", fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (bookedAppts.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Appointment Requests (${bookedAppts.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFF7D13)
                            )
                            bookedAppts.forEach { a ->
                                val start = a.startTime.toLocalDateTime()
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF3F3F6)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onDismiss(); onOpenAppointment(a.id) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .padding(12.dp)
                                            .fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                a.customerName,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                "${start.timeText()} · ${a.styleName}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFF666666)
                                            )
                                        }
                                        Text(
                                            "View >",
                                            color = Color(0xFFFF7D13),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = Color(0xFFFF7D13), fontWeight = FontWeight.Bold)
            }
        }
    )
}

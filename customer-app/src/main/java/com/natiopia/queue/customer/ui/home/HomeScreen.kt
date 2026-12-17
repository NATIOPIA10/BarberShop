package com.natiopia.queue.customer.ui.home

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.natiopia.queue.core.logic.toLocalDateTime
import com.natiopia.queue.core.model.Appointment
import com.natiopia.queue.core.model.BookingStatus
import com.natiopia.queue.core.model.QueueEntry
import com.natiopia.queue.core.model.QueueStatus
import com.natiopia.queue.core.model.Shop
import com.natiopia.queue.core.model.hasLocation
import com.natiopia.queue.core.model.isClosedOn
import com.natiopia.queue.core.model.isOpenNow
import com.natiopia.queue.core.ui.BigActionCard
import com.natiopia.queue.customer.R
import com.natiopia.queue.customer.ui.components.openDirections
import com.natiopia.queue.customer.ui.components.timeText
import java.time.LocalDate
import java.time.LocalDateTime

@Composable
fun HomeScreen(
    onBook: () -> Unit,
    onJoinQueue: () -> Unit,
    onOpenQueue: (String) -> Unit,
    onMyBookings: () -> Unit,
    onViewMap: () -> Unit,
    vm: HomeViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val shop = s.shop
    var showNotifications by remember { mutableStateOf(false) }

    val entry = s.activeEntry
    val todayAppointments = s.myBookings.filter {
        val date = it.startTime.toLocalDateTime().toLocalDate()
        date == LocalDate.now() && it.status != BookingStatus.CANCELLED.name && it.status != BookingStatus.NO_SHOW.name
    }
    val hasNotifications = entry != null || todayAppointments.isNotEmpty()

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFFF9F9F9))
    ) {
        when {
            s.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            shop == null -> Text(
                stringResource(R.string.home_unavailable),
                modifier = Modifier.align(Alignment.Center).padding(32.dp),
                textAlign = TextAlign.Center,
            )
            else -> {
                val today = LocalDate.now()
                val openToday = !shop.isClosedOn(today) && shop.hours[today.dayOfWeek.name]?.open != false
                val queueProblem: Int? = when {
                    shop.isClosedOn(today) -> R.string.queue_unavailable_closed
                    shop.queuePaused -> R.string.queue_unavailable_paused
                    !shop.isOpenNow(LocalDateTime.now()) -> R.string.queue_unavailable_hours
                    else -> null
                }

                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    TopHeader(
                        shop = shop,
                        hasNotifications = hasNotifications,
                        onOpenNotifications = { showNotifications = true }
                    )

                    Hero(
                        shop = shop,
                        openToday = openToday,
                        onCall = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${shop.phone}")))
                            }
                        },
                        onMap = onViewMap,
                        onDirections = { openDirections(context, shop.name, shop.lat, shop.lng) },
                    )

                    Column(
                        Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (entry != null) {
                            TicketCard(ticket = entry.ticketNumber, onClick = { onOpenQueue(entry.id) })
                        }
                        BigActionCard(
                            icon = Icons.Filled.DateRange,
                            title = stringResource(R.string.home_book),
                            subtitle = stringResource(R.string.home_book_sub),
                            onClick = onBook,
                            emphasized = true,
                        )
                        if (entry == null) {
                            BigActionCard(
                                icon = Icons.Filled.Person,
                                title = stringResource(R.string.home_join_queue),
                                subtitle = queueProblem?.let { stringResource(it) }
                                    ?: stringResource(R.string.home_queue_sub),
                                onClick = onJoinQueue,
                                enabled = queueProblem == null,
                            )
                        }
                        BigActionCard(
                            icon = Icons.Filled.CheckCircle,
                            title = stringResource(R.string.home_my_bookings),
                            subtitle = stringResource(R.string.home_my_bookings_sub),
                            onClick = onMyBookings,
                        )
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
        }
    }

    if (showNotifications) {
        CustomerNotificationDialog(
            activeEntry = entry,
            todayAppointments = todayAppointments,
            onDismiss = { showNotifications = false },
            onOpenQueue = { id -> onOpenQueue(id) },
            onOpenAppointment = { onMyBookings() }
        )
    }
}

/** Header with logo mark, vertical separator, title and notification icon. */
@Composable
private fun TopHeader(
    shop: Shop?,
    hasNotifications: Boolean,
    onOpenNotifications: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                text = shop?.name.takeIf { !it.isNullOrBlank() } ?: "Melke Barbershop",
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
            if (hasNotifications) {
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp, end = 10.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF7D13))
                )
            }
        }
    }
}

/** Dialog notifying customer when queue turn or appointment time is near. */
@Composable
private fun CustomerNotificationDialog(
    activeEntry: QueueEntry?,
    todayAppointments: List<Appointment>,
    onDismiss: () -> Unit,
    onOpenQueue: (String) -> Unit,
    onOpenAppointment: (String) -> Unit
) {
    val isEmpty = activeEntry == null && todayAppointments.isEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Notifications, contentDescription = null, tint = Color(0xFFFF7D13))
                Text("Notifications & Reminders", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (isEmpty) {
                    Text(
                        "No urgent notifications right now. We'll alert you when your queue turn or appointment is near!",
                        color = Color(0xFF777777),
                        modifier = Modifier.padding(vertical = 16.dp).fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                } else {
                    if (activeEntry != null) {
                        val isInService = activeEntry.status == QueueStatus.IN_SERVICE.name
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isInService) Color(0xFFE5F6EB) else Color(0xFFFFEBDC)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onDismiss(); onOpenQueue(activeEntry.id) }
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Person,
                                        contentDescription = null,
                                        tint = if (isInService) Color(0xFF108237) else Color(0xFFFF7D13)
                                    )
                                    Text(
                                        if (isInService) "It's Your Turn!" else "Queue Ticket #${activeEntry.ticketNumber}",
                                        fontWeight = FontWeight.Bold,
                                        color = if (isInService) Color(0xFF108237) else Color(0xFFFF7D13)
                                    )
                                }
                                Text(
                                    if (isInService)
                                        "The barber is ready for you! Please step inside the shop now."
                                    else
                                        "You are in the live queue for ${activeEntry.styleName}. Tap to view your live position.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF333333)
                                )
                            }
                        }
                    }

                    if (todayAppointments.isNotEmpty()) {
                        todayAppointments.forEach { appt ->
                            val start = appt.startTime.toLocalDateTime()
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFF3F3F6)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onDismiss(); onOpenAppointment(appt.id) }
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Filled.DateRange, contentDescription = null, tint = Color(0xFFFF7D13))
                                        Text(
                                            "Appointment Today at ${start.timeText()}",
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0E0E0E)
                                        )
                                    }
                                    Text(
                                        "Your booking for ${appt.styleName} is scheduled for today. Please arrive a few minutes early!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFF555555)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("OK", color = Color(0xFFFF7D13), fontWeight = FontWeight.Bold)
            }
        }
    )
}

/** Shop information header: status pill, large title, address, and quick action chips. */
@Composable
private fun Hero(
    shop: Shop,
    openToday: Boolean,
    onCall: () -> Unit,
    onMap: () -> Unit,
    onDirections: () -> Unit,
) {
    val shopName = shop.name.ifBlank { "Melke Barbershop" }
    val addressText = shop.address.ifBlank { "Wenago Gedeo, Southern Nations, Nationalities and People's Region" }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Status pill
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (openToday) Color(0xFFE5F6EB) else Color(0xFFFFEAEA))
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (openToday) Color(0xFF108237) else Color(0xFFD32F2F))
            )
            Text(
                text = stringResource(if (openToday) R.string.home_open else R.string.home_closed),
                color = if (openToday) Color(0xFF108237) else Color(0xFFD32F2F),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Shop Headline Title
        Text(
            text = shopName,
            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 32.sp, lineHeight = 38.sp),
            fontWeight = FontWeight.Bold,
            color = Color(0xFF111111)
        )

        // Address
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Filled.Place,
                contentDescription = null,
                tint = Color(0xFF111111),
                modifier = Modifier
                    .size(20.dp)
                    .padding(top = 2.dp)
            )
            Text(
                text = addressText,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, lineHeight = 21.sp),
                color = Color(0xFF555555)
            )
        }

        // Quick action buttons
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (shop.phone.isNotBlank()) {
                HeroChip(Icons.Filled.Call, stringResource(R.string.home_call), onCall)
            }
            if (shop.hasLocation()) {
                HeroChip(Icons.Filled.Place, stringResource(R.string.home_view_map), onMap)
                HeroChip(Icons.AutoMirrored.Filled.ArrowForward, stringResource(R.string.home_directions), onDirections)
            }
        }
    }
}

@Composable
private fun HeroChip(icon: ImageVector, text: String, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xFFEFEFF4))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
        Text(
            text,
            color = Color(0xFF111111),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium
        )
    }
}

/** Shown while the customer is in the queue: ticket number card. */
@Composable
private fun TicketCard(ticket: Long, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = c.secondaryContainer,
            contentColor = c.onSecondaryContainer
        ),
    ) {
        Row(
            Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(c.secondary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    ticket.toString(),
                    color = c.onSecondary,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.home_in_queue, ticket.toInt()),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    stringResource(R.string.home_view_queue),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
        }
    }
}

package com.natiopia.queue.barber.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.natiopia.queue.barber.R
import com.natiopia.queue.core.model.BookingStatus

fun String.toBookingStatus(): BookingStatus =
    runCatching { BookingStatus.valueOf(this) }.getOrDefault(BookingStatus.BOOKED)

fun BookingStatus.labelRes(): Int = when (this) {
    BookingStatus.BOOKED -> R.string.status_booked
    BookingStatus.ARRIVED -> R.string.status_arrived
    BookingStatus.IN_SERVICE -> R.string.status_in_service
    BookingStatus.DONE -> R.string.status_done
    BookingStatus.CANCELLED -> R.string.status_cancelled
    BookingStatus.NO_SHOW -> R.string.status_no_show
}

@Composable
fun StatusChip(status: BookingStatus, modifier: Modifier = Modifier) {
    val color: Color = when (status) {
        BookingStatus.BOOKED -> MaterialTheme.colorScheme.primary
        BookingStatus.ARRIVED -> MaterialTheme.colorScheme.tertiary
        BookingStatus.IN_SERVICE -> MaterialTheme.colorScheme.secondary
        BookingStatus.DONE -> MaterialTheme.colorScheme.onSurfaceVariant
        BookingStatus.CANCELLED, BookingStatus.NO_SHOW -> MaterialTheme.colorScheme.error
    }
    Surface(shape = RoundedCornerShape(50), color = color.copy(alpha = 0.12f), modifier = modifier) {
        Text(
            stringResource(status.labelRes()),
            color = color,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

package com.natiopia.queue.barber.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.natiopia.queue.barber.R
import com.natiopia.queue.core.model.QueueStatus

fun String.toQueueStatus(): QueueStatus =
    runCatching { QueueStatus.valueOf(this) }.getOrDefault(QueueStatus.WAITING)

fun QueueStatus.labelRes(): Int = when (this) {
    QueueStatus.WAITING -> R.string.queue_status_waiting
    QueueStatus.IN_SERVICE -> R.string.queue_status_in_service
    QueueStatus.DONE -> R.string.queue_status_done
    QueueStatus.LEFT -> R.string.queue_status_left
    QueueStatus.NO_SHOW -> R.string.queue_status_no_show
}

@Composable
fun QueueStatusChip(status: QueueStatus, modifier: Modifier = Modifier) {
    val color = when (status) {
        QueueStatus.WAITING -> MaterialTheme.colorScheme.primary
        QueueStatus.IN_SERVICE -> MaterialTheme.colorScheme.secondary
        QueueStatus.DONE -> MaterialTheme.colorScheme.onSurfaceVariant
        QueueStatus.LEFT, QueueStatus.NO_SHOW -> MaterialTheme.colorScheme.error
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

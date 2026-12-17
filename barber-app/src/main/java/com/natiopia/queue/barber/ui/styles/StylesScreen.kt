package com.natiopia.queue.barber.ui.styles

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.natiopia.queue.barber.R
import com.natiopia.queue.barber.ui.components.labelRes
import com.natiopia.queue.core.model.FaceShape
import com.natiopia.queue.core.model.HairStyle
import com.natiopia.queue.core.ui.EmptyState
import com.natiopia.queue.core.ui.InfoPill
import com.natiopia.queue.core.ui.StylePhoto

@Composable
fun StylesScreen(
    onAdd: () -> Unit,
    onEdit: (String) -> Unit,
    vm: StylesViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize()) {
        when {
            s.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            s.styles.isEmpty() -> EmptyState(
                icon = Icons.Filled.Add,
                title = stringResource(R.string.styles_empty),
                modifier = Modifier.align(Alignment.Center),
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(s.styles, key = { style -> style.id }) { style ->
                    StyleCard(
                        style = style,
                        onClick = { onEdit(style.id) },
                        onToggle = { active -> vm.setActive(style, active) },
                    )
                }
            }
        }

        if (s.error) {
            Text(
                stringResource(R.string.error_unknown),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.align(Alignment.TopCenter).padding(8.dp),
            )
        }

        FloatingActionButton(
            onClick = onAdd,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_style))
        }
    }
}

@Composable
private fun StyleCard(style: HairStyle, onClick: () -> Unit, onToggle: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shapeLabels = style.faceShapes
        .mapNotNull { runCatching { FaceShape.valueOf(it) }.getOrNull() }
        .map { stringResource(it.labelRes()) }

    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            StylePhoto(
                base64 = style.photoBase64,
                modifier = Modifier.size(88.dp).clip(RoundedCornerShape(14.dp)),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(style.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoPill(stringResource(R.string.style_price_format, style.price), colors.primary)
                    Text(
                        stringResource(R.string.style_duration_format, style.durationMin),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
                if (shapeLabels.isNotEmpty()) {
                    Text(
                        shapeLabels.joinToString(", "),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!style.active) {
                    InfoPill(stringResource(R.string.style_inactive), colors.error)
                }
            }
            Switch(checked = style.active, onCheckedChange = onToggle)
        }
    }
}

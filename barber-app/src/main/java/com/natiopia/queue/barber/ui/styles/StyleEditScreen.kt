package com.natiopia.queue.barber.ui.styles

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.natiopia.queue.barber.R
import com.natiopia.queue.barber.ui.components.SubScreen
import com.natiopia.queue.barber.ui.components.labelRes
import com.natiopia.queue.core.model.FaceShape
import com.natiopia.queue.core.ui.StylePhoto

@Composable
fun StyleEditScreen(onBack: () -> Unit, vm: StyleEditViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(s.done) { if (s.done) onBack() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.onPhoto(uri)
    }

    val title = stringResource(if (s.isNew) R.string.style_new_title else R.string.style_edit_title)
    SubScreen(title, onBack) { padding ->
        if (s.loading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Photo
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        StylePhoto(s.photo, Modifier.size(120.dp).clip(RoundedCornerShape(12.dp)))
                        if (s.photoBusy) CircularProgressIndicator(Modifier.size(32.dp))
                    }
                    OutlinedButton(
                        onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = !s.photoBusy,
                    ) {
                        Text(stringResource(if (s.photo.isBlank()) R.string.style_photo_choose else R.string.style_photo_change))
                    }
                }

                OutlinedTextField(
                    value = s.name, onValueChange = vm::onName, singleLine = true,
                    label = { Text(stringResource(R.string.style_name)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = s.price, onValueChange = vm::onPrice, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        label = { Text(stringResource(R.string.style_price)) },
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = s.duration, onValueChange = vm::onDuration, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        label = { Text(stringResource(R.string.style_duration)) },
                        modifier = Modifier.weight(1f),
                    )
                }

                Text(stringResource(R.string.style_face_shapes), style = MaterialTheme.typography.titleMedium)
                FaceShape.values().forEach { shape ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = shape.name in s.faceShapes, onCheckedChange = { vm.toggleShape(shape.name) })
                        Text(stringResource(shape.labelRes()))
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.style_active), Modifier.weight(1f))
                    Switch(checked = s.active, onCheckedChange = vm::onActive)
                }

                s.error?.let { error ->
                    Text(
                        stringResource(
                            when (error) {
                                StyleError.NAME_REQUIRED -> R.string.error_style_name
                                StyleError.PRICE_INVALID -> R.string.error_price_invalid
                                StyleError.DURATION_INVALID -> R.string.error_duration_invalid
                                StyleError.PHOTO_FAILED -> R.string.error_photo_failed
                                StyleError.SAVE_FAILED -> R.string.error_save_failed
                            }
                        ),
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Button(onClick = vm::save, enabled = !s.saving && !s.photoBusy, modifier = Modifier.fillMaxWidth()) {
                    if (s.saving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Text(stringResource(R.string.save))
                }

                if (!s.isNew) {
                    TextButton(
                        onClick = { confirmDelete = true },
                        enabled = !s.saving,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.style_delete), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.style_delete_title)) },
            text = { Text(stringResource(R.string.style_delete_message)) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; vm.delete() }) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

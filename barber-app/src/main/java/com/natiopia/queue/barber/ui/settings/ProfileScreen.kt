package com.natiopia.queue.barber.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.natiopia.queue.barber.R
import com.natiopia.queue.barber.ui.components.SubScreen

@Composable
fun ProfileScreen(onBack: () -> Unit, onSetLocation: () -> Unit, vm: ProfileViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()

    SubScreen(stringResource(R.string.profile_title), onBack) { padding ->
        if (s.loading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = s.name, onValueChange = vm::onName, singleLine = true,
                    label = { Text(stringResource(R.string.profile_name)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = s.phone, onValueChange = vm::onPhone, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    label = { Text(stringResource(R.string.profile_phone)) },
                    modifier = Modifier.fillMaxWidth(),
                )

                s.error?.let {
                    Text(
                        stringResource(
                            if (it == ProfileError.NAME_REQUIRED) R.string.error_name_required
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

                HorizontalDivider(Modifier.padding(vertical = 8.dp))

                Text(stringResource(R.string.location_section), style = MaterialTheme.typography.titleMedium)
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (s.address.isNotBlank()) Text(s.address, style = MaterialTheme.typography.bodyLarge)
                        if (s.hasLocation) {
                            Text(
                                stringResource(R.string.location_saved),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        } else {
                            Text(
                                stringResource(R.string.location_none),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
                OutlinedButton(onClick = onSetLocation, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(if (s.hasLocation) R.string.location_change_button else R.string.location_set_button))
                }
            }
        }
    }
}

package com.jabulile.zaka.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jabulile.zaka.R
import com.jabulile.zaka.ui.components.ZakaType
import com.jabulile.zaka.ui.form.FieldLabel
import com.jabulile.zaka.ui.theme.ZakaFormSheet

/**
 * The few things that are about the app rather than the money: the lock, and
 * getting everything out and back in again.
 */
@Composable
fun SettingsSheet(
    lockEnabled: Boolean,
    busy: Boolean,
    onLockChange: (Boolean) -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ZakaFormSheet(
        title = stringResource(R.string.settings_title),
        closeLabel = stringResource(R.string.form_close),
        onClose = onClose,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 22.dp, end = 22.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FieldLabel(stringResource(R.string.settings_lock_heading))
            // The whole row is the switch, so the label is a touch target too
            // and a screen reader reads it as one control.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = lockEnabled,
                        role = Role.Switch,
                        onValueChange = onLockChange,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_lock_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Switch(checked = lockEnabled, onCheckedChange = null)
            }

            FieldLabel(
                stringResource(R.string.settings_backup_heading),
            )
            Text(
                text = stringResource(R.string.settings_backup_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onBackup,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(27.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_backup_save),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            OutlinedButton(
                onClick = onRestore,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(27.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_backup_restore),
                    style = ZakaType.section.copy(fontSize = 16.sp),
                )
            }
        }
    }
}

package app.sinceus.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import app.sinceus.R
import app.sinceus.data.LockedFile

/**
 * Vor dem Speichern eines Fotobuchs oder einer Sicherung: normal oder mit Passwort geschützt.
 * [onConfirm] bekommt das Passwort, null = ohne Schutz.
 */
@Composable
fun ProtectDialog(kind: LockedFile.Kind, onDismiss: () -> Unit, onConfirm: (CharArray?) -> Unit) {
    var protect by rememberSaveable { mutableStateOf(false) }
    // Passwörter bewusst nicht über rememberSaveable, damit sie nicht im gespeicherten Zustand landen
    var password by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    var visible by rememberSaveable { mutableStateOf(false) }
    val longEnough = password.length >= LockedFile.MIN_PASSWORD
    val same = password == repeat
    val ready = !protect || (longEnough && same)
    val photobook = kind == LockedFile.Kind.PHOTOBOOK
    val confirm = {
        if (ready) onConfirm(if (protect) password.toCharArray() else null)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Lock, null) },
        title = { Text(stringResource(if (photobook) R.string.locked_title_save_photobook else R.string.backup_export)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.selectableGroup()) {
                    Choice(
                        selected = !protect,
                        title = stringResource(if (photobook) R.string.locked_plain_pdf else R.string.locked_plain_backup),
                        summary = stringResource(if (photobook) R.string.locked_plain_pdf_summary else R.string.locked_plain_backup_summary),
                    ) { protect = false }
                    Choice(
                        selected = protect,
                        title = stringResource(R.string.locked_protect),
                        summary = stringResource(R.string.locked_protect_summary),
                    ) { protect = true }
                }
                if (protect) {
                    PasswordField(
                        value = password,
                        onValue = { password = it },
                        label = stringResource(R.string.locked_password),
                        visible = visible,
                        onVisible = { visible = it },
                        error = password.isNotEmpty() && !longEnough,
                        support = stringResource(R.string.locked_password_min, LockedFile.MIN_PASSWORD),
                        imeAction = ImeAction.Next,
                    )
                    PasswordField(
                        value = repeat,
                        onValue = { repeat = it },
                        label = stringResource(R.string.locked_password_repeat),
                        visible = visible,
                        onVisible = { visible = it },
                        error = repeat.isNotEmpty() && !same,
                        support = if (repeat.isNotEmpty() && !same) stringResource(R.string.locked_password_mismatch) else null,
                        imeAction = ImeAction.Done,
                        onDone = confirm,
                    )
                    if (photobook) Text(stringResource(R.string.locked_only_in_app), style = MaterialTheme.typography.bodySmall)
                    Text(
                        stringResource(R.string.locked_no_recovery),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = confirm, enabled = ready) { Text(stringResource(R.string.locked_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Passwort für eine geschützte Datei abfragen; bei einer Sicherung mit Hinweis, dass alles ersetzt wird */
@Composable
fun UnlockDialog(request: LoveViewModel.UnlockRequest, onDismiss: () -> Unit, onUnlock: (CharArray) -> Unit) {
    var password by remember { mutableStateOf("") }
    var visible by rememberSaveable { mutableStateOf(false) }
    val backup = request.kind == LockedFile.Kind.BACKUP
    val unlock = {
        if (password.isNotEmpty() && !request.busy) onUnlock(password.toCharArray())
    }
    AlertDialog(
        onDismissRequest = { if (!request.busy) onDismiss() },
        icon = { Icon(Icons.Rounded.LockOpen, null) },
        title = { Text(stringResource(if (backup) R.string.locked_title_backup else R.string.locked_title_photobook)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(if (backup) R.string.locked_unlock_backup_text else R.string.locked_unlock_photobook_text))
                PasswordField(
                    value = password,
                    onValue = { password = it },
                    label = stringResource(R.string.locked_password),
                    visible = visible,
                    onVisible = { visible = it },
                    error = request.wrong,
                    support = if (request.wrong) stringResource(R.string.locked_wrong_password) else null,
                    imeAction = ImeAction.Done,
                    onDone = unlock,
                    enabled = !request.busy,
                )
                if (request.busy) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(stringResource(R.string.locked_unlocking), style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = unlock, enabled = password.isNotEmpty() && !request.busy) {
                Text(stringResource(if (backup) R.string.locked_unlock_restore else R.string.locked_unlock))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !request.busy) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun Choice(selected: Boolean, title: String, summary: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Column(Modifier.padding(start = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PasswordField(
    value: String,
    onValue: (String) -> Unit,
    label: String,
    visible: Boolean,
    onVisible: (Boolean) -> Unit,
    error: Boolean,
    support: String?,
    imeAction: ImeAction,
    onDone: () -> Unit = {},
    enabled: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        label = { Text(label) },
        singleLine = true,
        enabled = enabled,
        isError = error,
        supportingText = if (support != null) { { Text(support) } } else null,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        trailingIcon = {
            IconButton(onClick = { onVisible(!visible) }) {
                Icon(
                    if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    stringResource(if (visible) R.string.locked_hide_password else R.string.locked_show_password),
                )
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

package com.jabulile.zaka.ui.settings

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.jabulile.zaka.R
import com.jabulile.zaka.data.BackupFormatException
import com.jabulile.zaka.data.BackupRepository
import com.jabulile.zaka.data.BackupSnapshot
import com.jabulile.zaka.data.ZakaBackup
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What the settings sheet needs from whoever can ask the phone for a screen lock. */
interface LockControls {
    val enabled: Boolean

    /** Asks the person to confirm, then turns the lock on; false if the phone has no screen lock. */
    fun enable(onEnabled: () -> Unit): Boolean

    fun disable()
}

/**
 * The settings sheet with its plumbing: the system file pickers, the
 * confirmation before a restore replaces anything, and what to say after.
 *
 * The person picks where the file goes and where it comes from through the
 * system's own picker, so Zaka needs no storage permission and still has no
 * network: the file goes to Drive only if they choose Drive.
 */
@Composable
fun SettingsHost(
    backups: BackupRepository,
    lock: LockControls,
    onClose: () -> Unit,
    onRestored: (message: String) -> Unit,
) {
    // The sheet is drawn over the app's own Scaffold, so a message sent to
    // the Scaffold's snackbar host would sit behind it, unseen. The sheet
    // gets its own host, drawn above it.
    val snackbars = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var lockOn by remember { mutableStateOf(lock.enabled) }
    var busy by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<BackupSnapshot?>(null) }

    val saved = stringResource(R.string.backup_saved)
    val saveFailed = stringResource(R.string.backup_save_failed)
    val notZaka = stringResource(R.string.backup_not_zaka)
    val newer = stringResource(R.string.backup_newer)
    val noScreenLock = stringResource(R.string.settings_lock_unavailable)

    val save = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val ok = runCatching {
                val text = ZakaBackup.encode(backups.snapshot(), System.currentTimeMillis())
                withContext(Dispatchers.IO) { write(context, uri, text) }
            }.isSuccess
            busy = false
            snackbars.showSnackbar(if (ok) saved else saveFailed)
        }
    }

    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val result = runCatching {
                val text = withContext(Dispatchers.IO) { read(context, uri) }
                ZakaBackup.decode(text)
            }
            busy = false
            result
                .onSuccess { pending = it }
                .onFailure {
                    val newerVersion = it is BackupFormatException && it.message?.contains("newer") == true
                    snackbars.showSnackbar(if (newerVersion) newer else notZaka)
                }
        }
    }

    BackHandler(onBack = onClose)
    Box(modifier = Modifier.fillMaxSize()) {
        SettingsSheet(
            lockEnabled = lockOn,
            busy = busy,
            onLockChange = { wanted ->
                if (wanted) {
                    val asked = lock.enable { lockOn = true }
                    if (!asked) scope.launch { snackbars.showSnackbar(noScreenLock) }
                } else {
                    lock.disable()
                    lockOn = false
                }
            },
            onBackup = { save.launch("zaka-backup-${LocalDate.now()}.json") },
            // Any type: some file managers label .json as plain text or nothing.
            onRestore = { open.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
            onClose = onClose,
        )
        SnackbarHost(
            hostState = snackbars,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars),
        )
    }

    pending?.let { snapshot ->
        val restoredMessage = stringResource(
            R.string.backup_restored,
            snapshot.expenses.size,
            snapshot.cards.size,
            snapshot.budgets.size,
        )
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(stringResource(R.string.restore_confirm_title)) },
            text = { Text(stringResource(R.string.restore_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pending = null
                        busy = true
                        scope.launch {
                            val ok = runCatching { backups.restore(snapshot) }.isSuccess
                            busy = false
                            if (ok) {
                                // Said by the app, not the sheet: closing
                                // the sheet ends this coroutine, and the
                                // person should see the restored data.
                                onRestored(restoredMessage)
                                onClose()
                            } else {
                                snackbars.showSnackbar(notZaka)
                            }
                        }
                    },
                ) { Text(stringResource(R.string.restore_confirm_yes)) }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

private fun write(context: Context, uri: Uri, text: String) {
    // "wt": truncate, so saving over an older, longer backup leaves no tail.
    val stream = context.contentResolver.openOutputStream(uri, "wt") ?: error("No stream")
    stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
}

private fun read(context: Context, uri: Uri): String {
    val stream = context.contentResolver.openInputStream(uri) ?: error("No stream")
    return stream.use { input ->
        // A backup of years of spending is a few megabytes at most; anything
        // far beyond that is not one, and is refused before it is read whole.
        val bytes = input.readNBytesCompat(MAX_BYTES + 1)
        if (bytes.size > MAX_BYTES) throw BackupFormatException("Too large")
        String(bytes, Charsets.UTF_8)
    }
}

private fun java.io.InputStream.readNBytesCompat(limit: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (out.size() < limit) {
        val n = read(buffer, 0, minOf(buffer.size, limit - out.size()))
        if (n < 0) break
        out.write(buffer, 0, n)
    }
    return out.toByteArray()
}

private const val MAX_BYTES = 20 * 1024 * 1024

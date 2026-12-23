package com.fenixfo.galeria.ui.viewer

import android.app.Activity
import android.app.RecoverableSecurityException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.fenixfo.galeria.R
import com.fenixfo.galeria.data.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun Context.share(item: MediaItem) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = item.mimeType
        putExtra(Intent.EXTRA_STREAM, item.uri)
        clipData = ClipData.newUri(contentResolver, item.name, item.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    startActivity(Intent.createChooser(send, null))
}

/**
 * Devuelve la función que borra un elemento. Desde Android 11 confirma el propio
 * sistema; en Android 10 se confirma aquí y el sistema puede pedir permiso aparte.
 */
@Composable
fun rememberDeleter(onDeleted: () -> Unit): (Uri) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var toConfirm by remember { mutableStateOf<Uri?>(null) }
    var awaitingGrant by rememberSaveable { mutableStateOf<Uri?>(null) }
    lateinit var deleteOnAndroid10: (Uri) -> Unit

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val pending = awaitingGrant
        awaitingGrant = null
        if (result.resultCode == Activity.RESULT_OK) {
            if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q && pending != null) {
                deleteOnAndroid10(pending)
            } else {
                onDeleted()
            }
        }
    }

    deleteOnAndroid10 = { uri ->
        scope.launch {
            try {
                withContext(Dispatchers.IO) { context.contentResolver.delete(uri, null, null) }
                onDeleted()
            } catch (e: SecurityException) {
                if (e is RecoverableSecurityException) {
                    awaitingGrant = uri
                    val sender = e.userAction.actionIntent.intentSender
                    launcher.launch(IntentSenderRequest.Builder(sender).build())
                } else {
                    Toast.makeText(context, R.string.delete_error, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    toConfirm?.let { uri ->
        AlertDialog(
            onDismissRequest = { toConfirm = null },
            title = { Text(stringResource(R.string.delete_title)) },
            text = { Text(stringResource(R.string.delete_message)) },
            confirmButton = {
                TextButton(onClick = {
                    toConfirm = null
                    deleteOnAndroid10(uri)
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { toConfirm = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    return { uri ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val sender = MediaStore.createDeleteRequest(context.contentResolver, listOf(uri))
            launcher.launch(IntentSenderRequest.Builder(sender.intentSender).build())
        } else {
            toConfirm = uri
        }
    }
}

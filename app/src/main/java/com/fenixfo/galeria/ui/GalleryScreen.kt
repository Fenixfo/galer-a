package com.fenixfo.galeria.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.fenixfo.galeria.R
import com.fenixfo.galeria.data.MediaAccess
import com.fenixfo.galeria.data.MediaItem
import com.fenixfo.galeria.data.mediaAccess
import com.fenixfo.galeria.data.mediaPermissions
import com.fenixfo.galeria.ui.viewer.ViewerScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(viewModel: GalleryViewModel = viewModel()) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    var access by remember { mutableStateOf(context.mediaAccess()) }
    var asked by rememberSaveable { mutableStateOf(false) }
    var openId by rememberSaveable { mutableStateOf<Long?>(null) }
    val items = (state as? GalleryState.Ready)?.items.orEmpty()
    val viewing = openId != null && access != MediaAccess.None && items.isNotEmpty()

    fun refresh() {
        access = context.mediaAccess()
        if (access != MediaAccess.None) viewModel.load()
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        asked = true
        refresh()
    }
    val request = { launcher.launch(mediaPermissions(Build.VERSION.SDK_INT).toTypedArray()) }

    // El usuario puede cambiar permisos o tomar fotos fuera de la app.
    LifecycleResumeEffect(Unit) {
        refresh()
        onPauseOrDispose { }
    }

    Scaffold(
        // Con el visor encima, TalkBack no debe leer la cuadrícula.
        modifier = if (viewing) Modifier.clearAndSetSemantics { } else Modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    if (access == MediaAccess.Partial) {
                        TextButton(onClick = request) { Text(stringResource(R.string.select_more)) }
                    }
                },
            )
        },
    ) { padding ->
        val current = state
        when {
            access == MediaAccess.None -> Message(
                text = stringResource(R.string.permission_message),
                padding = padding,
                action = stringResource(
                    if (asked) R.string.permission_settings else R.string.permission_button,
                ),
                // Tras un rechazo Android puede no volver a mostrar el diálogo.
                onAction = {
                    if (asked) {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null),
                            ),
                        )
                    } else {
                        request()
                    }
                },
            )
            current is GalleryState.Loading -> Box(
                Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
            current is GalleryState.Error -> Message(
                text = stringResource(R.string.load_error),
                padding = padding,
                action = stringResource(R.string.retry),
                onAction = viewModel::load,
            )
            current is GalleryState.Ready && current.items.isEmpty() -> Message(
                text = stringResource(R.string.empty_library),
                padding = padding,
            )
            current is GalleryState.Ready -> MediaGrid(current.items, padding, onOpen = { openId = it })
        }
    }

    val id = openId
    if (viewing && id != null) {
        ViewerScreen(
            items = items,
            initialId = id,
            onCurrentChanged = { openId = it },
            onDeleted = viewModel::load,
            onClose = { openId = null },
        )
    }
}

@Composable
private fun MediaGrid(items: List<MediaItem>, padding: PaddingValues, onOpen: (Long) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 112.dp),
        contentPadding = padding,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(items, key = { it.id }) { item ->
            Box(Modifier.aspectRatio(1f).clickable { onOpen(item.id) }) {
                AsyncImage(
                    model = item.uri,
                    contentDescription = stringResource(
                        if (item.isVideo) R.string.video else R.string.photo,
                        item.name,
                    ),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                )
                if (item.isVideo) {
                    Text(
                        text = "▶",
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Message(
    text: String,
    padding: PaddingValues,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, textAlign = TextAlign.Center)
        if (action != null) Button(onClick = onAction) { Text(action) }
    }
}

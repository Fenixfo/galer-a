package com.fenixfo.galeria.ui.viewer

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil3.compose.AsyncImage
import com.fenixfo.galeria.R
import com.fenixfo.galeria.data.MediaItem

@Composable
fun ViewerScreen(
    items: List<MediaItem>,
    initialId: Long,
    onCurrentChanged: (Long) -> Unit,
    onDeleted: () -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val pager = rememberPagerState(
        initialPage = items.indexOfFirst { it.id == initialId }.coerceAtLeast(0),
    ) { items.size }
    var chromeVisible by remember { mutableStateOf(true) }
    val delete = rememberDeleter(onDeleted)
    val currentOnChanged by rememberUpdatedState(onCurrentChanged)

    BackHandler(onBack = onClose)
    ImmersiveBars(visible = chromeVisible)

    LaunchedEffect(pager, items) {
        snapshotFlow { pager.settledPage }.collect { page ->
            items.getOrNull(page)?.let { currentOnChanged(it.id) }
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(
            state = pager,
            key = { items[it].id },
            pageSpacing = 16.dp,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val item = items[page]
            val description = stringResource(
                if (item.isVideo) R.string.video else R.string.photo,
                item.name,
            )
            when {
                !item.isVideo -> ZoomableImage(
                    item = item,
                    description = description,
                    isCurrent = page == pager.settledPage,
                    onTap = { chromeVisible = !chromeVisible },
                )
                page == pager.settledPage -> VideoPlayer(
                    uri = item.uri,
                    onControlsVisible = { chromeVisible = it },
                )
                else -> AsyncImage(
                    model = item.uri,
                    contentDescription = description,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp),
            ) {
                BarButton(R.drawable.ic_back, R.string.back, onClose)
                Spacer(Modifier.weight(1f))
                BarButton(R.drawable.ic_share, R.string.share) {
                    items.getOrNull(pager.currentPage)?.let { context.share(it) }
                }
                BarButton(R.drawable.ic_delete, R.string.delete) {
                    items.getOrNull(pager.currentPage)?.let { delete(it.uri) }
                }
            }
        }
    }
}

@Composable
private fun BarButton(@DrawableRes icon: Int, @StringRes label: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(painterResource(icon), contentDescription = stringResource(label), tint = Color.White)
    }
}

/** Oculta las barras del sistema junto con la del visor y las restaura al salir. */
@Composable
private fun ImmersiveBars(visible: Boolean) {
    val view = LocalView.current
    val window = (view.context as Activity).window
    val controller = remember(window) { WindowCompat.getInsetsController(window, view) }

    DisposableEffect(controller) {
        val lightStatus = controller.isAppearanceLightStatusBars
        val lightNavigation = controller.isAppearanceLightNavigationBars
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        onDispose {
            controller.show(WindowInsetsCompat.Type.systemBars())
            controller.isAppearanceLightStatusBars = lightStatus
            controller.isAppearanceLightNavigationBars = lightNavigation
        }
    }
    LaunchedEffect(visible) {
        if (visible) {
            controller.show(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}

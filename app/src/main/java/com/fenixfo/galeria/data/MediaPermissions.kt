package com.fenixfo.galeria.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

enum class MediaAccess { Full, Partial, None }

/** Permisos que se piden según la versión de Android. */
@SuppressLint("InlinedApi")
fun mediaPermissions(sdk: Int): List<String> = when {
    sdk >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> listOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
    )
    sdk >= Build.VERSION_CODES.TIRAMISU -> listOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VIDEO,
    )
    else -> listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

/** Android 14 permite dar acceso solo a algunas fotos: eso es [MediaAccess.Partial]. */
@SuppressLint("InlinedApi")
fun mediaAccess(sdk: Int, isGranted: (String) -> Boolean): MediaAccess {
    val full = mediaPermissions(sdk) - Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
    return when {
        full.any(isGranted) -> MediaAccess.Full
        sdk >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            isGranted(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) -> MediaAccess.Partial
        else -> MediaAccess.None
    }
}

fun Context.mediaAccess(): MediaAccess = mediaAccess(Build.VERSION.SDK_INT) {
    ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
}

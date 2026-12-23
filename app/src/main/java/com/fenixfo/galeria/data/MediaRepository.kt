package com.fenixfo.galeria.data

import android.content.ContentResolver
import android.content.ContentUris
import android.net.Uri
import android.provider.MediaStore
import android.provider.MediaStore.Files.FileColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class MediaItem(
    val id: Long,
    val uri: Uri,
    val name: String,
    val isVideo: Boolean,
    val mimeType: String,
)

class MediaRepository(private val resolver: ContentResolver) {

    /** Fotos y videos del teléfono, de lo más reciente a lo más antiguo. */
    suspend fun loadMedia(): List<MediaItem> = withContext(Dispatchers.IO) {
        val collection = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
        val projection = arrayOf(FileColumns._ID, FileColumns.DISPLAY_NAME, FileColumns.MEDIA_TYPE, FileColumns.MIME_TYPE)
        val selection = "${FileColumns.MEDIA_TYPE} IN (?, ?)"
        val args = arrayOf(
            FileColumns.MEDIA_TYPE_IMAGE.toString(),
            FileColumns.MEDIA_TYPE_VIDEO.toString(),
        )
        val order = "${FileColumns.DATE_ADDED} DESC"

        val cursor = checkNotNull(resolver.query(collection, projection, selection, args, order)) {
            "MediaStore no respondió"
        }
        cursor.use {
            val idColumn = it.getColumnIndexOrThrow(FileColumns._ID)
            val nameColumn = it.getColumnIndexOrThrow(FileColumns.DISPLAY_NAME)
            val typeColumn = it.getColumnIndexOrThrow(FileColumns.MEDIA_TYPE)
            val mimeColumn = it.getColumnIndexOrThrow(FileColumns.MIME_TYPE)
            buildList {
                while (it.moveToNext()) {
                    val id = it.getLong(idColumn)
                    val isVideo = it.getInt(typeColumn) == FileColumns.MEDIA_TYPE_VIDEO
                    val base = if (isVideo) {
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                    } else {
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                    }
                    add(
                        MediaItem(
                            id = id,
                            uri = ContentUris.withAppendedId(base, id),
                            name = it.getString(nameColumn).orEmpty(),
                            isVideo = isVideo,
                            mimeType = it.getString(mimeColumn) ?: if (isVideo) "video/*" else "image/*",
                        ),
                    )
                }
            }
        }
    }
}

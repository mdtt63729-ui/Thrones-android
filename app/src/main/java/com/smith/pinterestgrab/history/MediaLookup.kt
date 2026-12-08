package com.smith.pinterestgrab.history

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore

/**
 * Resolves the MediaStore row the engine created for a download, so a history
 * row can open or share the real file. Android 7-9 files live in the public
 * Downloads folder and are not in MediaStore.Downloads, so this returns null
 * there and the UI just shows the path.
 */
object MediaLookup {

    fun uriFor(context: Context, fileName: String): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        return runCatching {
            context.contentResolver.query(
                collection,
                arrayOf(MediaStore.Downloads._ID),
                "${MediaStore.Downloads.DISPLAY_NAME} = ?",
                arrayOf(fileName),
                "${MediaStore.Downloads.DATE_ADDED} DESC"
            )?.use { c ->
                if (c.moveToFirst()) ContentUris.withAppendedId(collection, c.getLong(0)) else null
            }
        }.getOrNull()
    }
}

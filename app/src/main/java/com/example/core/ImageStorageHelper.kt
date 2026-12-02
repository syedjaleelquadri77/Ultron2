package com.example.core

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.model.GeneratedImageItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object ImageStorageHelper {

    private const val GALLERY_DIR = "ultron_gallery"
    private const val META_FILE = "gallery_index.json"

    suspend fun saveToLocalGallery(
        context: Context,
        bitmap: Bitmap,
        prompt: String,
        aspectRatio: String
    ): GeneratedImageItem = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, GALLERY_DIR).apply { mkdirs() }
        val id = UUID.randomUUID().toString()
        val imageFile = File(dir, "ultron_$id.png")
        FileOutputStream(imageFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        val item = GeneratedImageItem(
            id = id,
            prompt = prompt,
            aspectRatio = aspectRatio,
            filePath = imageFile.absolutePath,
            createdAtMillis = System.currentTimeMillis()
        )
        val existing = loadLocalGallery(context).toMutableList()
        existing.add(0, item)
        persistGalleryIndex(dir, existing.take(40))
        item
    }

    suspend fun loadLocalGallery(context: Context): List<GeneratedImageItem> =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, GALLERY_DIR)
            val metaFile = File(dir, META_FILE)
            if (!metaFile.exists()) return@withContext emptyList()
            runCatching {
                val arr = JSONArray(metaFile.readText())
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val path = obj.optString("filePath")
                        if (path.isNotBlank() && File(path).exists()) {
                            add(
                                GeneratedImageItem(
                                    id = obj.optString("id"),
                                    prompt = obj.optString("prompt"),
                                    aspectRatio = obj.optString("aspectRatio", "1:1"),
                                    filePath = path,
                                    createdAtMillis = obj.optLong("createdAtMillis", 0L)
                                )
                            )
                        }
                    }
                }
            }.getOrDefault(emptyList())
        }

    suspend fun deleteFromLocalGallery(context: Context, id: String): List<GeneratedImageItem> =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, GALLERY_DIR)
            val current = loadLocalGallery(context)
            val target = current.firstOrNull { it.id == id }
            if (target != null) {
                runCatching { File(target.filePath).delete() }
            }
            val updated = current.filterNot { it.id == id }
            persistGalleryIndex(dir, updated)
            updated
        }

    private fun persistGalleryIndex(dir: File, items: List<GeneratedImageItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("prompt", item.prompt)
                    put("aspectRatio", item.aspectRatio)
                    put("filePath", item.filePath)
                    put("createdAtMillis", item.createdAtMillis)
                }
            )
        }
        File(dir, META_FILE).writeText(arr.toString())
    }

    suspend fun loadBitmapFromPath(path: String): Bitmap? = withContext(Dispatchers.IO) {
        runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
    }

    suspend fun saveBitmapToDevicePhotos(
        context: Context,
        bitmap: Bitmap,
        displayName: String = "ULTRON_${System.currentTimeMillis()}.png"
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/ULTRON"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Unable to create MediaStore entry.")
                resolver.openOutputStream(uri)?.use { stream ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                        error("Failed to compress image.")
                    }
                } ?: error("Unable to open MediaStore output stream.")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Saved to Pictures/ULTRON/$displayName"
            } else {
                val fallbackDir = File(context.filesDir, GALLERY_DIR).apply { mkdirs() }
                val file = File(fallbackDir, displayName)
                FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                "Saved to ULTRON Gallery ($displayName)"
            }
        }
    }

    suspend fun shareBitmap(context: Context, bitmap: Bitmap, prompt: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cacheDir = File(context.cacheDir, "ultron_images").apply { mkdirs() }
                val shareFile = File(cacheDir, "share_${System.currentTimeMillis()}.png")
                FileOutputStream(shareFile).use {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 95, it)
                }
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    shareFile
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, "Created with ULTRON: $prompt")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(shareIntent, "Share ULTRON Image").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                withContext(Dispatchers.Main) {
                    context.startActivity(chooser)
                }
            }
        }
}

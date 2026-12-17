package com.vaylo.app

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.AtomicFile
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt

internal class ProfilePhoto(private val app: Application) : AndroidViewModel(app) {
    private val file = AtomicFile(File(app.filesDir, "profile-photo.jpg"))

    var image by mutableStateOf<Bitmap?>(null)
        private set
    var busy by mutableStateOf(true)
        private set
    var error by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            image = withContext(Dispatchers.IO) {
                try {
                    file.openRead().use { BitmapFactory.decodeStream(it) }
                } catch (_: IOException) {
                    null
                }
            }
            busy = false
        }
    }

    fun update(uri: Uri?) {
        if (busy) return
        busy = true
        error = false
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    if (uri == null) {
                        file.delete()
                        check(!file.baseFile.exists())
                        null
                    } else {
                        store(uri)
                    }
                }
            }
            result.onSuccess { image = it }.onFailure { error = true }
            busy = false
        }
    }

    private fun store(uri: Uri): Bitmap {
        val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(app.contentResolver, uri)) {
                decoder, info, _ ->
            val width = info.size.width
            val height = info.size.height
            val ratio = (512.0 / maxOf(width, height)).coerceAtMost(1.0)
            decoder.setTargetSize((width * ratio).roundToInt().coerceAtLeast(1),
                (height * ratio).roundToInt().coerceAtLeast(1))
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        val stream = file.startWrite()
        try {
            check(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream))
            file.finishWrite(stream)
        } catch (failure: Exception) {
            file.failWrite(stream)
            throw failure
        }
        return bitmap
    }
}

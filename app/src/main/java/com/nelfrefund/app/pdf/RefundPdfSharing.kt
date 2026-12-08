package com.nelfrefund.app.pdf

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

class RefundPdfSharing(private val context: Context) {
    fun sendIntent(file: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    /** Copies the rendered PDF to a location the user picked with the system file picker. */
    fun saveCopy(file: File, destination: Uri): Boolean = runCatching {
        val output = context.contentResolver.openOutputStream(destination) ?: return false
        output.use { stream -> file.inputStream().use { input -> input.copyTo(stream) } }
        true
    }.getOrDefault(false)
}

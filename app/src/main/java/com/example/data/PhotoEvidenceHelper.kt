package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.util.UUID

data class PickedPhotoEvidence(
  val displayName: String,
  val localPath: String,
  val sizeBytes: Long,
)

object PhotoEvidenceHelper {
  const val MAX_FILES = 5
  const val MAX_FILE_SIZE_BYTES = 10L * 1024L * 1024L

  fun savePickedPhotos(
    context: Context,
    uris: List<Uri>,
    existingCount: Int,
  ): Pair<List<PickedPhotoEvidence>, String?> {
    val allowedSlots = (MAX_FILES - existingCount).coerceAtLeast(0)
    if (allowedSlots == 0) {
      return emptyList<PickedPhotoEvidence>() to "Maksimum $MAX_FILES foto bukti per laporan."
    }

    val dir = File(context.filesDir, "bukti_foto").apply { mkdirs() }
    val saved = mutableListOf<PickedPhotoEvidence>()
    var warning: String? = null

    for (uri in uris.take(allowedSlots)) {
      val (name, size) = queryFileMeta(context, uri)
      if (size > MAX_FILE_SIZE_BYTES) {
        warning = "File \"$name\" melebihi batas 10 MB dan dilewati."
        continue
      }
      val safeExt = name.substringAfterLast('.', "jpg").take(6).ifBlank { "jpg" }
      val destFile = File(dir, "bukti_${UUID.randomUUID().toString().take(8)}.$safeExt")
      try {
        context.contentResolver.openInputStream(uri)?.use { input ->
          destFile.outputStream().use { output -> input.copyTo(output) }
        }
        if (destFile.exists() && destFile.length() <= MAX_FILE_SIZE_BYTES) {
          saved.add(
            PickedPhotoEvidence(
              displayName = name.take(100),
              localPath = destFile.absolutePath,
              sizeBytes = destFile.length(),
            )
          )
        } else {
          destFile.delete()
          warning = "Gagal membaca atau ukuran file \"$name\" melebihi 10 MB."
        }
      } catch (_: Exception) {
        destFile.delete()
        warning = "Tidak dapat memproses file \"$name\"."
      }
    }

    if (uris.size > allowedSlots && warning == null) {
      warning = "Hanya $allowedSlots foto tambahan yang dapat dipilih (maks. $MAX_FILES foto)."
    }

    return saved to warning
  }

  private fun queryFileMeta(context: Context, uri: Uri): Pair<String, Long> {
    var name = "foto_bukti.jpg"
    var size = 0L
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
      if (cursor.moveToFirst()) {
        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
        if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
        if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
      }
    }
    return name to size
  }
}

package com.shoucaimiao.app.data.vault

import com.shoucaimiao.app.data.vault.crypto.VaultCryptoEngine
import com.shoucaimiao.app.domain.model.AttachmentKind
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import java.util.UUID

class AttachmentTooLargeException(val sizeBytes: Long, val maxBytes: Long) :
    IOException("Attachment size $sizeBytes exceeds limit $maxBytes")

class VaultBlobStore(
    private val filesDir: File,
    private val cacheDir: File,
    val maxAttachmentBytes: Long = MAX_ATTACHMENT_BYTES
) {
    companion object {
        const val MAX_ATTACHMENT_BYTES: Long = 25L * 1024L * 1024L // 25 MB
        const val BLOBS_SUBDIR = "vault_blobs"
        const val TEMP_CAMERA_SUBDIR = "vault_cam_tmp"
        const val TEMP_PDF_SUBDIR = "vault_pdf_tmp"
        const val TEMP_EXTERNAL_SUBDIR = "vault_ext_tmp"

        private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif")
        private val TEXT_EXTENSIONS = setOf(
            "txt", "md", "json", "csv", "pem", "key", "ovpn", "ini",
            "yaml", "yml", "xml", "conf", "cfg", "log", "properties", "env"
        )
    }

    private val blobsDir: File
        get() = File(filesDir, BLOBS_SUBDIR).apply { mkdirs() }

    fun classifyKind(mimeType: String, fileName: String): AttachmentKind {
        val cleanMime = mimeType.trim().lowercase()
        val ext = fileName.substringAfterLast('.', "").trim().lowercase()

        return when {
            cleanMime.startsWith("image/") || ext in IMAGE_EXTENSIONS -> AttachmentKind.IMAGE
            cleanMime == "application/pdf" || ext == "pdf" -> AttachmentKind.PDF
            cleanMime.startsWith("text/") ||
                cleanMime == "application/json" ||
                cleanMime == "application/xml" ||
                ext in TEXT_EXTENSIONS -> AttachmentKind.TEXT
            else -> AttachmentKind.OTHER
        }
    }

    fun blobFile(attachmentId: String): File {
        val safeId = sanitizeId(attachmentId)
        return File(blobsDir, "$safeId.enc")
    }

    fun importPlainBytes(
        bytes: ByteArray,
        dek: ByteArray,
        attachmentId: String = UUID.randomUUID().toString()
    ): File {
        if (bytes.size.toLong() > maxAttachmentBytes) {
            throw AttachmentTooLargeException(bytes.size.toLong(), maxAttachmentBytes)
        }
        val safeId = sanitizeId(attachmentId)
        val encrypted = VaultCryptoEngine.encrypt(
            plaintext = bytes,
            key = dek,
            aad = blobAad(safeId)
        )
        val target = File(blobsDir, "$safeId.enc")
        val tmp = File(blobsDir, "$safeId.enc.tmp")
        tmp.writeBytes(encrypted)
        if (target.exists() && !target.delete()) {
            VaultFileShredder.shredAndDelete(tmp)
            throw IOException("Unable to replace existing encrypted blob $safeId")
        }
        if (!tmp.renameTo(target)) {
            target.writeBytes(encrypted)
            VaultFileShredder.shredAndDelete(tmp)
        }
        return target
    }

    fun readDecryptedBytes(attachmentId: String, dek: ByteArray): ByteArray {
        val safeId = sanitizeId(attachmentId)
        val file = File(blobsDir, "$safeId.enc")
        if (!file.exists()) {
            throw GeneralSecurityException("Encrypted attachment not found: $safeId")
        }
        val encrypted = file.readBytes()
        return VaultCryptoEngine.decrypt(
            envelope = encrypted,
            key = dek,
            aad = blobAad(safeId)
        )
    }

    fun decryptToPrivateTempFile(
        attachmentId: String,
        fileName: String,
        subdir: String,
        dek: ByteArray
    ): File {
        require(subdir in setOf(TEMP_PDF_SUBDIR, TEMP_EXTERNAL_SUBDIR)) {
            "Disallowed temp directory: $subdir"
        }
        val dir = File(cacheDir, subdir).apply { mkdirs() }
        val cleanName = sanitizeFileName(fileName).ifBlank { "attachment.bin" }
        val outFile = File(dir, "${UUID.randomUUID()}_$cleanName")
        val plain = readDecryptedBytes(attachmentId, dek)
        try {
            outFile.writeBytes(plain)
            outFile.setReadable(false, false)
            outFile.setReadable(true, true)
            return outFile
        } finally {
            plain.fill(0)
        }
    }

    fun newPrivateCameraTempFile(): File {
        val dir = File(cacheDir, TEMP_CAMERA_SUBDIR).apply { mkdirs() }
        return File(dir, "cam_${UUID.randomUUID()}.jpg")
    }

    fun deleteBlob(attachmentId: String) {
        val safeId = sanitizeId(attachmentId)
        VaultFileShredder.shredAndDelete(File(blobsDir, "$safeId.enc"))
    }

    fun deleteOrphanBlobs(referencedIds: Set<String>) {
        val safeRefs = referencedIds.map(::sanitizeId).toSet()
        val files = blobsDir.listFiles() ?: return
        for (file in files) {
            if (!file.isFile) continue
            val id = file.name.removeSuffix(".enc")
            if (!file.name.endsWith(".enc") || id !in safeRefs) {
                VaultFileShredder.shredAndDelete(file)
            }
        }
    }

    fun wipeAllBlobs() {
        VaultFileShredder.shredDirectoryChildren(blobsDir)
    }

    fun shredAllTempDirs() {
        VaultFileShredder.shredDirectoryChildren(File(cacheDir, TEMP_CAMERA_SUBDIR))
        VaultFileShredder.shredDirectoryChildren(File(cacheDir, TEMP_PDF_SUBDIR))
        VaultFileShredder.shredDirectoryChildren(File(cacheDir, TEMP_EXTERNAL_SUBDIR))
    }

    private fun blobAad(safeId: String): ByteArray =
        "SCMV1-BLOB-$safeId".encodeToByteArray()

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^A-Za-z0-9_-]"), "")
        require(cleaned.isNotEmpty()) { "Invalid attachment ID" }
        return cleaned
    }

    private fun sanitizeFileName(raw: String): String {
        return raw.trim()
            .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_")
            .takeLast(80)
    }
}

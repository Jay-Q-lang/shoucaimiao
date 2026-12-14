package com.shoucaimiao.app.ui.vault

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import com.shoucaimiao.app.data.vault.VaultSessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.security.MessageDigest

class SensitiveClipboardHelper(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val lock = Any()
    private var activeClearJob: Job? = null
    private var lastCopiedHash: String? = null
    private var clearDeadlineMonotonicMs: Long = 0L
    private var pendingResumeClear: Boolean = false

    fun copySensitive(
        label: String,
        secret: String,
        clearDelayMs: Long = DEFAULT_CLEAR_DELAY_MS
    ) {
        if (secret.isEmpty()) return
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val clip = ClipData.newPlainText(label, secret)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
        cm.setPrimaryClip(clip)

        val hash = sha256Hex(secret)
        val deadline = VaultSessionManager.monotonicNowMs() + clearDelayMs
        synchronized(lock) {
            activeClearJob?.cancel()
            lastCopiedHash = hash
            clearDeadlineMonotonicMs = deadline
            pendingResumeClear = false
            activeClearJob = scope.launch {
                delay(clearDelayMs)
                attemptTimedClear(expectedHash = hash)
            }
        }
    }

    /**
     * Called from MainActivity.onStart() so if Android 10–15 blocked background clipboard
     * inspection/clearing after 60s, it verifies & clears immediately upon foreground return.
     */
    fun onAppForegrounded() {
        val hashToVerify: String = synchronized(lock) {
            val h = lastCopiedHash ?: return
            val expired = VaultSessionManager.monotonicNowMs() >= clearDeadlineMonotonicMs
            if (!pendingResumeClear && !expired) return
            h
        }
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val currentText = runCatching {
            cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()
        }.getOrNull()

        if (currentText != null && sha256Hex(currentText) == hashToVerify) {
            clearClipboardCompat(cm)
        }
        synchronized(lock) {
            if (lastCopiedHash == hashToVerify) {
                lastCopiedHash = null
                pendingResumeClear = false
                clearDeadlineMonotonicMs = 0L
            }
        }
    }

    private fun attemptTimedClear(expectedHash: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val currentClip = runCatching { cm.primaryClip }.getOrNull()
        if (currentClip != null) {
            val currentText = if (currentClip.itemCount > 0) {
                currentClip.getItemAt(0)?.text?.toString()
            } else {
                null
            }
            if (currentText != null && sha256Hex(currentText) == expectedHash) {
                clearClipboardCompat(cm)
            }
            synchronized(lock) {
                if (lastCopiedHash == expectedHash) {
                    lastCopiedHash = null
                    pendingResumeClear = false
                }
            }
        } else {
            // Android 10+ background restriction returned null for primaryClip:
            // attempt best-effort clear AND schedule guaranteed compare-and-clear on next foreground resume.
            clearClipboardCompat(cm)
            synchronized(lock) {
                if (lastCopiedHash == expectedHash) {
                    pendingResumeClear = true
                }
            }
        }
    }

    private fun clearClipboardCompat(cm: ClipboardManager) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                cm.clearPrimaryClip()
            } else {
                cm.setPrimaryClip(ClipData.newPlainText("", ""))
            }
        }
    }

    companion object {
        const val DEFAULT_CLEAR_DELAY_MS = 60_000L

        fun sha256Hex(input: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest(input.encodeToByteArray())
            return buildString(bytes.size * 2) {
                for (b in bytes) {
                    append("%02x".format(b))
                }
            }
        }
    }
}

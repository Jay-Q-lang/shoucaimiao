package com.shoucaimiao.app.data.vault

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.CopyOnWriteArrayList

class VaultSessionManager(
    private val onShredTempFiles: () -> Unit = {}
) {
    private val lock = Any()
    private val lockMutex = Mutex()
    private var activeDek: ByteArray? = null

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    @Volatile
    private var preLockFlushHandler: (suspend (ByteArray) -> Unit)? = null

    @Volatile
    private var suppressUntilElapsedMs: Long = 0L

    private val onLockedListeners = CopyOnWriteArrayList<() -> Unit>()

    fun unlockWithDek(dek: ByteArray) {
        require(dek.size == 32) { "DEK must be 32 bytes" }
        val copy = dek.copyOf()
        synchronized(lock) {
            activeDek?.fill(0)
            activeDek = copy
            _isUnlocked.value = true
        }
    }

    @PublishedApi
    internal fun copyActiveDekOrThrow(): ByteArray = synchronized(lock) {
        activeDek?.copyOf() ?: throw IllegalStateException("Vault session is locked")
    }

    inline fun <T> withDek(block: (ByteArray) -> T): T {
        val snapshot = copyActiveDekOrThrow()
        return try {
            block(snapshot)
        } finally {
            snapshot.fill(0)
        }
    }

    fun registerPreLockFlush(handler: (suspend (ByteArray) -> Unit)?) {
        preLockFlushHandler = handler
    }

    fun addOnLockedListener(listener: () -> Unit) {
        onLockedListeners.add(listener)
    }

    fun suppressAutoLockForSystemUi(
        durationMs: Long = 180_000L,
        nowElapsedMs: Long = monotonicNowMs()
    ) {
        val cappedDuration = durationMs.coerceIn(1_000L, 180_000L)
        suppressUntilElapsedMs = nowElapsedMs + cappedDuration
    }

    fun shouldAutoLockOnResume(
        backgroundedAtElapsedMs: Long,
        nowElapsedMs: Long = monotonicNowMs(),
        graceSeconds: Int
    ): Boolean {
        if (!_isUnlocked.value) return false
        val suppressDeadline = suppressUntilElapsedMs
        if (suppressDeadline > 0L) {
            suppressUntilElapsedMs = 0L
            if (nowElapsedMs <= suppressDeadline) {
                return false
            }
        }
        if (graceSeconds <= 0) return true
        if (backgroundedAtElapsedMs <= 0L) return false
        val elapsed = (nowElapsedMs - backgroundedAtElapsedMs).coerceAtLeast(0L)
        return elapsed >= graceSeconds * 1_000L
    }

    fun shouldLockImmediatelyOnStop(
        graceSeconds: Int,
        nowElapsedMs: Long = monotonicNowMs()
    ): Boolean {
        if (!_isUnlocked.value || graceSeconds > 0) return false
        val suppressDeadline = suppressUntilElapsedMs
        return !(suppressDeadline > 0L && nowElapsedMs <= suppressDeadline)
    }

    suspend fun lockNow() {
        lockMutex.withLock {
            val flushHandler = preLockFlushHandler
            preLockFlushHandler = null
            val flushKeyCopy: ByteArray? = synchronized(lock) {
                activeDek?.copyOf()
            }
            if (flushHandler != null && flushKeyCopy != null) {
                try {
                    runCatching { flushHandler.invoke(flushKeyCopy) }
                } finally {
                    flushKeyCopy.fill(0)
                }
            } else {
                flushKeyCopy?.fill(0)
            }

            val wasUnlocked: Boolean
            synchronized(lock) {
                wasUnlocked = activeDek != null || _isUnlocked.value
                activeDek?.fill(0)
                activeDek = null
                _isUnlocked.value = false
                suppressUntilElapsedMs = 0L
            }
            withContext(Dispatchers.IO) {
                runCatching { onShredTempFiles() }
            }
            if (wasUnlocked) {
                for (listener in onLockedListeners) {
                    runCatching { listener() }
                }
            }
        }
    }

    companion object {
        fun monotonicNowMs(): Long = System.nanoTime() / 1_000_000L
    }
}

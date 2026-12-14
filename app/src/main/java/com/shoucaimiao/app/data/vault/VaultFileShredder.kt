package com.shoucaimiao.app.data.vault

import java.io.File
import java.io.RandomAccessFile

object VaultFileShredder {

    private const val ZERO_BUF_SIZE = 8 * 1024

    /**
     * Overwrites file contents with 0x00 bytes and flushes to storage before deleting.
     */
    fun shredAndDelete(file: File?) {
        if (file == null || !file.exists()) return
        if (file.isDirectory) {
            shredDirectoryChildren(file)
            runCatching { file.delete() }
            return
        }
        runCatching {
            val len = file.length()
            if (len > 0L) {
                RandomAccessFile(file, "rws").use { raf ->
                    raf.seek(0L)
                    val zeros = ByteArray(ZERO_BUF_SIZE)
                    var remaining = len
                    while (remaining > 0L) {
                        val toWrite = minOf(remaining, zeros.size.toLong()).toInt()
                        raf.write(zeros, 0, toWrite)
                        remaining -= toWrite
                    }
                }
            }
        }
        runCatching { file.delete() }
    }

    fun shredDirectoryChildren(dir: File?) {
        if (dir == null || !dir.exists() || !dir.isDirectory) return
        val children = dir.listFiles() ?: return
        for (child in children) {
            if (child.isDirectory) {
                shredDirectoryChildren(child)
                runCatching { child.delete() }
            } else {
                shredAndDelete(child)
            }
        }
    }
}

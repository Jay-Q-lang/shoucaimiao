package com.shoucaimiao.app.data.vault.crypto

import java.security.SecureRandom

object RecoveryCodeCodec {

    private const val PREFIX = "PCAT"
    private const val GROUP_COUNT = 6
    private const val GROUP_LEN = 4
    private const val BODY_LEN = GROUP_COUNT * GROUP_LEN // 24 unambiguous chars (~119 bits entropy)
    private const val ALPHABET = "23456789ABCDEFGHJKMNPQRSTUVWXYZ"
    private val ALLOWED_SET: Set<Char> = ALPHABET.toSet()
    private val secureRandom = SecureRandom()

    fun generate(): String {
        val groups = Array(GROUP_COUNT) {
            val chars = CharArray(GROUP_LEN) {
                ALPHABET[secureRandom.nextInt(ALPHABET.length)]
            }
            String(chars)
        }
        return buildString(PREFIX.length + GROUP_COUNT * (GROUP_LEN + 1)) {
            append(PREFIX)
            for (g in groups) {
                append('-')
                append(g)
            }
        }
    }

    fun normalize(raw: String): String? {
        val compact = buildString(raw.length) {
            for (ch in raw.trim().uppercase()) {
                if (ch != '-' && !ch.isWhitespace()) {
                    append(ch)
                }
            }
        }
        if (!compact.startsWith(PREFIX)) return null
        val body = compact.substring(PREFIX.length)
        if (body.length != BODY_LEN) return null
        if (body.any { it !in ALLOWED_SET }) return null

        return buildString(PREFIX.length + GROUP_COUNT * (GROUP_LEN + 1)) {
            append(PREFIX)
            for (i in 0 until GROUP_COUNT) {
                append('-')
                append(body.substring(i * GROUP_LEN, (i + 1) * GROUP_LEN))
            }
        }
    }
}

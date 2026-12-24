package com.shoucaimiao.app.data.backup

import com.shoucaimiao.app.data.vault.VaultBlobStore
import com.shoucaimiao.app.data.vault.crypto.VaultCryptoEngine
import com.shoucaimiao.app.domain.model.CurrencyCatalog
import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.MemoAttachmentMeta
import com.shoucaimiao.app.domain.model.MemoPublicZone
import com.shoucaimiao.app.domain.model.MemoSecretZone
import com.shoucaimiao.app.domain.model.PaymentRecord
import com.shoucaimiao.app.domain.model.PaymentRecordSource
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.SubscriptionSource
import com.shoucaimiao.app.domain.model.SubscriptionStatus
import com.shoucaimiao.app.domain.model.VaultMemo
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.math.BigDecimal
import java.math.RoundingMode
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.GeneralSecurityException
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

@Serializable
data class ScmManifestDto(
    val schemaVersion: Int = 2,
    val appName: String = "PennyCat",
    val appVersion: String,
    val exportedAt: String,
    val subscriptionCount: Int,
    val memoCount: Int,
    val blobCount: Int,
    val paymentCount: Int = 0
)

@Serializable
data class ScmSubscriptionExportDto(
    val exportKey: Int,
    val name: String,
    val category: String = "其他",
    val priceCents: Long,
    val currency: String = "CNY",
    val cycleType: CycleType = CycleType.MONTHLY,
    val customCycleDays: Int? = null,
    val startDate: String? = null,
    val nextDueDate: String,
    val anchorDay: Int,
    val autoRenew: Boolean = true,
    val isTrial: Boolean = false,
    val trialEndDate: String? = null,
    val payMethod: String = "",
    val cancelPath: String = "",
    val note: String = "",
    val status: SubscriptionStatus = SubscriptionStatus.ACTIVE,
    val pendingConfirm: Boolean = false,
    val pendingConfirmDueDate: String? = null,
    val source: SubscriptionSource = SubscriptionSource.MANUAL,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

@Serializable
data class ScmPaymentExportDto(
    val subscriptionExportKey: Int? = null,
    val subscriptionName: String,
    val category: String = "其他",
    val currency: String = "CNY",
    val paidAmountCents: Long,
    val exchangeRateToCny: String = "1.000000",
    val paidCnyCents: Long,
    val billingDueDate: String? = null,
    val paidDate: String,
    val source: PaymentRecordSource = PaymentRecordSource.MANUAL_RENEW,
    val note: String = "",
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

@Serializable
data class ScmMemoExportDto(
    val linkedSubscriptionExportKey: Int? = null,
    val isPinned: Boolean = false,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val publicZone: MemoPublicZone,
    val secretZone: MemoSecretZone = MemoSecretZone(),
    val attachments: List<MemoAttachmentMeta> = emptyList()
)

data class ImportedSubscriptionRecord(
    val exportKey: Int,
    val subscription: Subscription
)

data class ImportedPaymentRecord(
    val subscriptionExportKey: Int?,
    val record: PaymentRecord
)

data class ImportedMemoRecord(
    val linkedSubscriptionExportKey: Int?,
    val memo: VaultMemo
)

data class ScmImportBundle(
    val manifest: ScmManifestDto,
    val subscriptions: List<ImportedSubscriptionRecord>,
    val memos: List<ImportedMemoRecord>,
    val blobs: Map<String, ByteArray>,
    val payments: List<ImportedPaymentRecord> = emptyList(),
    val hasPaymentsEntry: Boolean = false
)

data class ScmArchiveSummary(
    val manifest: ScmManifestDto,
    val subscriptionCount: Int,
    val memoCount: Int,
    val blobCount: Int,
    val paymentCount: Int = 0
)

object ScmBackupManager {

    private val CNY_RATE = BigDecimal("1.000000")
    private val MAGIC = byteArrayOf('S'.code.toByte(), 'C'.code.toByte(), 'M'.code.toByte(), '1'.code.toByte())
    private const val FORMAT_VERSION_1: Byte = 0x01
    private const val HEADER_BYTES = 45
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val GCM_TAG_BYTES = 16
    private const val GCM_TAG_BITS = 128
    const val DEFAULT_CHUNK_SIZE = 1_048_576 // 1 MB
    private const val MIN_CHUNK_SIZE = 1_024
    private const val MAX_CHUNK_SIZE = 16 * 1_048_576

    private const val ENTRY_MANIFEST = "manifest.json"
    private const val ENTRY_SUBSCRIPTIONS = "subscriptions.json"
    private const val ENTRY_PAYMENTS = "payments.json"
    private const val ENTRY_MEMOS = "memos.json"
    private const val ENTRY_BLOBS_PREFIX = "blobs/"

    private val jsonFormat = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun exportScm(
        output: OutputStream,
        passphrase: CharArray,
        subscriptions: List<Subscription>,
        memos: List<VaultMemo>,
        blobReader: (String) -> ByteArray,
        appVersion: String,
        exportedAt: Instant = Instant.now(),
        iterations: Int = VaultCryptoEngine.DEFAULT_PBKDF2_ITERATIONS,
        chunkSize: Int = DEFAULT_CHUNK_SIZE,
        paymentRecords: List<PaymentRecord> = emptyList()
    ) {
        require(passphrase.isNotEmpty()) { "Backup passphrase cannot be empty" }
        require(chunkSize in MIN_CHUNK_SIZE..MAX_CHUNK_SIZE) { "Invalid chunkSize: $chunkSize" }

        val salt = VaultCryptoEngine.randomBytes(SALT_BYTES)
        val baseIv = VaultCryptoEngine.randomBytes(IV_BYTES)
        val derivedKey = VaultCryptoEngine.deriveKeyPbkdf2(passphrase, salt, iterations)

        val subIdToExportKey = LinkedHashMap<Long, Int>()
        val subDtos = subscriptions.mapIndexed { idx, sub ->
            val key = idx + 1
            if (sub.id != 0L) {
                subIdToExportKey[sub.id] = key
            }
            sub.toExportDto(exportKey = key)
        }

        val uniqueBlobIds = LinkedHashSet<String>()
        val memoDtos = memos.map { memo ->
            for (att in memo.attachments) {
                uniqueBlobIds.add(att.id)
            }
            ScmMemoExportDto(
                linkedSubscriptionExportKey = memo.linkedSubscriptionId?.let { subIdToExportKey[it] },
                isPinned = memo.isPinned,
                createdAtEpochMs = memo.createdAtEpochMs,
                updatedAtEpochMs = memo.updatedAtEpochMs,
                publicZone = memo.publicZone,
                secretZone = memo.secretZone,
                attachments = memo.attachments
            )
        }

        val paymentDtos = paymentRecords.map { record ->
            record.toExportDto(
                subscriptionExportKey = record.subscriptionId?.let { subIdToExportKey[it] }
            )
        }

        val manifest = ScmManifestDto(
            schemaVersion = 2,
            appVersion = appVersion,
            exportedAt = exportedAt.toString(),
            subscriptionCount = subDtos.size,
            memoCount = memoDtos.size,
            blobCount = uniqueBlobIds.size,
            paymentCount = paymentDtos.size
        )

        val header = ByteBuffer.allocate(HEADER_BYTES).order(ByteOrder.BIG_ENDIAN).apply {
            put(MAGIC)
            put(FORMAT_VERSION_1)
            put(salt)
            putInt(iterations)
            putInt(chunkSize)
            put(baseIv)
            putInt(0) // reserved
        }.array()

        try {
            output.write(header)
            val aeadOut = ChunkedAeadOutputStream(
                delegate = output,
                key = derivedKey,
                header = header,
                baseIv = baseIv,
                chunkSize = chunkSize
            )
            ZipOutputStream(aeadOut).use { zos ->
                writeUtf8Entry(zos, ENTRY_MANIFEST, jsonFormat.encodeToString(manifest))
                writeUtf8Entry(zos, ENTRY_SUBSCRIPTIONS, jsonFormat.encodeToString(subDtos))
                writeUtf8Entry(zos, ENTRY_PAYMENTS, jsonFormat.encodeToString(paymentDtos))
                writeUtf8Entry(zos, ENTRY_MEMOS, jsonFormat.encodeToString(memoDtos))

                for (blobId in uniqueBlobIds) {
                    val plainBlob = blobReader(blobId)
                    zos.putNextEntry(ZipEntry("$ENTRY_BLOBS_PREFIX$blobId.bin"))
                    zos.write(plainBlob)
                    zos.closeEntry()
                }
            }
            aeadOut.finish()
            output.flush()
        } finally {
            derivedKey.fill(0)
        }
    }

    /**
     * Streams & authenticates every chunk of a `.scm` archive.
     * If [onBlobStreamed] is supplied, each attachment is written directly to that consumer
     * (keeping memory constant even for huge multi-attachment backups); otherwise blobs are
     * collected into [ScmImportBundle.blobs].
     */
    fun importScm(
        input: InputStream,
        passphrase: CharArray,
        onBlobStreamed: ((String, ByteArray) -> Unit)? = null
    ): Result<ScmImportBundle> {
        return runCatching {
            val header = readExact(input, HEADER_BYTES)
            if (!header.copyOfRange(0, 4).contentEquals(MAGIC)) {
                throw IllegalArgumentException("Invalid .scm file header")
            }
            val buf = ByteBuffer.wrap(header).order(ByteOrder.BIG_ENDIAN)
            buf.position(4)
            val version = buf.get()
            if (version != FORMAT_VERSION_1) {
                throw IllegalArgumentException("Unsupported .scm format version: $version")
            }
            val salt = ByteArray(SALT_BYTES).also { buf.get(it) }
            val iterations = buf.int
            val chunkSize = buf.int
            val baseIv = ByteArray(IV_BYTES).also { buf.get(it) }
            val reserved = buf.int
            if (iterations < 10_000 || iterations > 2_000_000) {
                throw GeneralSecurityException("Invalid PBKDF2 iterations in .scm header")
            }
            if (chunkSize !in MIN_CHUNK_SIZE..MAX_CHUNK_SIZE || reserved != 0) {
                throw GeneralSecurityException("Invalid chunk parameters in .scm header")
            }

            val derivedKey = VaultCryptoEngine.deriveKeyPbkdf2(passphrase, salt, iterations)
            try {
                val aeadIn = ChunkedAeadInputStream(
                    delegate = input,
                    key = derivedKey,
                    header = header,
                    baseIv = baseIv,
                    maxChunkPlainBytes = chunkSize
                )

                var manifest: ScmManifestDto? = null
                var subs: List<ImportedSubscriptionRecord>? = null
                var payments: List<ImportedPaymentRecord>? = null
                var hasPaymentsEntry = false
                var memos: List<ImportedMemoRecord>? = null
                val blobs = LinkedHashMap<String, ByteArray>()

                val zis = ZipInputStream(aeadIn)
                while (true) {
                    val entry = zis.nextEntry ?: break
                    when {
                        entry.name == ENTRY_MANIFEST -> {
                            val text = readBoundedBytes(zis, 1_048_576L).decodeToString()
                            manifest = jsonFormat.decodeFromString<ScmManifestDto>(text)
                        }

                        entry.name == ENTRY_SUBSCRIPTIONS -> {
                            val text = readBoundedBytes(zis, 16L * 1_048_576L).decodeToString()
                            val dtos = jsonFormat.decodeFromString<List<ScmSubscriptionExportDto>>(text)
                            subs = dtos.map { dto ->
                                ImportedSubscriptionRecord(
                                    exportKey = dto.exportKey,
                                    subscription = dto.toDomain()
                                )
                            }
                        }

                        entry.name == ENTRY_PAYMENTS -> {
                            hasPaymentsEntry = true
                            val text = readBoundedBytes(zis, 16L * 1_048_576L).decodeToString()
                            val dtos = jsonFormat.decodeFromString<List<ScmPaymentExportDto>>(text)
                            payments = dtos.map { dto ->
                                ImportedPaymentRecord(
                                    subscriptionExportKey = dto.subscriptionExportKey,
                                    record = dto.toDomain()
                                )
                            }
                        }

                        entry.name == ENTRY_MEMOS -> {
                            val text = readBoundedBytes(zis, 32L * 1_048_576L).decodeToString()
                            val dtos = jsonFormat.decodeFromString<List<ScmMemoExportDto>>(text)
                            memos = dtos.map { dto ->
                                ImportedMemoRecord(
                                    linkedSubscriptionExportKey = dto.linkedSubscriptionExportKey,
                                    memo = VaultMemo(
                                        id = 0L,
                                        linkedSubscriptionId = null,
                                        isPinned = dto.isPinned,
                                        createdAtEpochMs = dto.createdAtEpochMs,
                                        updatedAtEpochMs = dto.updatedAtEpochMs,
                                        publicZone = dto.publicZone,
                                        secretZone = dto.secretZone,
                                        attachments = dto.attachments
                                    )
                                )
                            }
                        }

                        entry.name.startsWith(ENTRY_BLOBS_PREFIX) && entry.name.endsWith(".bin") -> {
                            val blobId = entry.name
                                .removePrefix(ENTRY_BLOBS_PREFIX)
                                .removeSuffix(".bin")
                            val blobBytes = readBoundedBytes(zis, VaultBlobStore.MAX_ATTACHMENT_BYTES)
                            if (onBlobStreamed != null) {
                                try {
                                    onBlobStreamed(blobId, blobBytes)
                                } finally {
                                    blobBytes.fill(0)
                                }
                            } else {
                                blobs[blobId] = blobBytes
                            }
                        }
                    }
                    zis.closeEntry()
                }

                // Drain remaining ZIP central-directory bytes so ChunkedAeadInputStream MUST verify through isFinal == 1
                val drainBuf = ByteArray(4096)
                while (aeadIn.read(drainBuf) != -1) {
                    // draining trailer
                }
                aeadIn.verifyReachedFinalChunk()

                val resolvedManifest = manifest ?: throw GeneralSecurityException("Missing manifest.json in .scm")
                val resolvedSubs = subs ?: emptyList()
                val resolvedPayments = payments ?: emptyList()
                val resolvedMemos = memos ?: emptyList()
                ScmImportBundle(
                    manifest = resolvedManifest,
                    subscriptions = resolvedSubs,
                    memos = resolvedMemos,
                    blobs = blobs,
                    payments = resolvedPayments,
                    hasPaymentsEntry = hasPaymentsEntry
                )
            } finally {
                derivedKey.fill(0)
            }
        }
    }

    /**
     * Authenticates the entire `.scm` stream through its final chunk in constant ~2 MB memory
     * without retaining any attachment bytes in heap.
     */
    fun verifyAndSummarizeScm(
        input: InputStream,
        passphrase: CharArray
    ): Result<ScmArchiveSummary> {
        var streamedBlobCount = 0
        return importScm(
            input = input,
            passphrase = passphrase,
            onBlobStreamed = { _, _ ->
                streamedBlobCount++
            }
        ).map { bundle ->
            ScmArchiveSummary(
                manifest = bundle.manifest,
                subscriptionCount = bundle.subscriptions.size,
                memoCount = bundle.memos.size,
                blobCount = streamedBlobCount,
                paymentCount = bundle.payments.size
            )
        }
    }

    /**
     * Streams & authenticates a `.scm` backup while encrypting each attachment directly into
     * [blobStore] under a freshly minted UUID (never retaining attachment maps in memory).
     * If authentication or I/O fails at any point, rolls back all newly staged `.enc` files
     * while leaving pre-existing user `.enc` files untouched.
     */
    fun stageImportIntoBlobStore(
        input: InputStream,
        passphrase: CharArray,
        blobStore: VaultBlobStore,
        dek: ByteArray
    ): Result<ScmImportBundle> {
        val stagedIds = LinkedHashSet<String>()
        val idMapping = LinkedHashMap<String, String>()
        return runCatching {
            val rawBundle = importScm(
                input = input,
                passphrase = passphrase,
                onBlobStreamed = { oldId, plainBytes ->
                    val freshId = idMapping.getOrPut(oldId) { UUID.randomUUID().toString() }
                    stagedIds.add(freshId)
                    blobStore.importPlainBytes(plainBytes, dek, freshId)
                }
            ).getOrThrow()

            val remappedMemos = rawBundle.memos.map { rec ->
                val updatedAttachments = rec.memo.attachments.map { att ->
                    val freshId = idMapping[att.id] ?: UUID.randomUUID().toString()
                    att.copy(id = freshId)
                }
                rec.copy(memo = rec.memo.copy(attachments = updatedAttachments))
            }
            rawBundle.copy(
                memos = remappedMemos,
                blobs = emptyMap()
            )
        }.onFailure {
            for (stagedId in stagedIds) {
                runCatching { blobStore.deleteBlob(stagedId) }
            }
        }
    }

    /**
     * Mints fresh UUIDs for all attachments in [bundle] so merging the same `.scm` package
     * multiple times never causes two memos to reference the same `<uuid>.enc` file on disk.
     */
    fun remapAttachmentIdsForMerge(bundle: ScmImportBundle): ScmImportBundle {
        val idMapping = LinkedHashMap<String, String>()
        val remappedMemos = bundle.memos.map { rec ->
            val newAttachments = rec.memo.attachments.map { att ->
                val freshId = idMapping.getOrPut(att.id) { UUID.randomUUID().toString() }
                att.copy(id = freshId)
            }
            rec.copy(memo = rec.memo.copy(attachments = newAttachments))
        }
        val remappedBlobs = LinkedHashMap<String, ByteArray>()
        for ((oldId, bytes) in bundle.blobs) {
            val newId = idMapping[oldId] ?: UUID.randomUUID().toString()
            remappedBlobs[newId] = bytes.copyOf()
        }
        return bundle.copy(
            memos = remappedMemos,
            blobs = remappedBlobs
        )
    }

    private fun writeUtf8Entry(zos: ZipOutputStream, name: String, content: String) {
        zos.putNextEntry(ZipEntry(name))
        val bytes = content.encodeToByteArray()
        try {
            zos.write(bytes)
        } finally {
            bytes.fill(0)
        }
        zos.closeEntry()
    }

    private fun readBoundedBytes(input: InputStream, maxBytes: Long): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0L
        while (true) {
            val n = input.read(buf)
            if (n == -1) break
            total += n
            if (total > maxBytes) {
                throw IOException("Entry exceeds max allowed size ($maxBytes bytes)")
            }
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    private fun readExact(input: InputStream, count: Int): ByteArray {
        val out = ByteArray(count)
        var off = 0
        while (off < count) {
            val n = input.read(out, off, count - off)
            if (n == -1) {
                throw EOFException("Unexpected EOF while reading .scm stream")
            }
            off += n
        }
        return out
    }

    private fun computeChunkNonce(baseIv: ByteArray, chunkIndex: Int): ByteArray {
        val nonce = baseIv.copyOf()
        val tail = ByteBuffer.wrap(nonce, 8, 4).order(ByteOrder.BIG_ENDIAN).int
        ByteBuffer.wrap(nonce, 8, 4).order(ByteOrder.BIG_ENDIAN).putInt(tail xor chunkIndex)
        return nonce
    }

    private fun computeChunkAad(header: ByteArray, chunkIndex: Int, isFinal: Byte): ByteArray {
        return ByteBuffer.allocate(HEADER_BYTES + 5).order(ByteOrder.BIG_ENDIAN).apply {
            put(header)
            putInt(chunkIndex)
            put(isFinal)
        }.array()
    }

    private class ChunkedAeadOutputStream(
        private val delegate: OutputStream,
        private val key: ByteArray,
        private val header: ByteArray,
        private val baseIv: ByteArray,
        private val chunkSize: Int
    ) : OutputStream() {
        private val buffer = ByteArray(chunkSize)
        private var buffered = 0
        private var chunkIndex = 0
        private var finished = false

        override fun write(b: Int) {
            write(byteArrayOf(b.toByte()), 0, 1)
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            check(!finished) { "Stream already finished" }
            var curOff = off
            var rem = len
            while (rem > 0) {
                if (buffered == chunkSize) {
                    // At least 1 more byte follows, so the buffered chunk is definitely NOT final
                    emitChunk(isFinal = 0)
                }
                val toCopy = minOf(rem, chunkSize - buffered)
                System.arraycopy(b, curOff, buffer, buffered, toCopy)
                buffered += toCopy
                curOff += toCopy
                rem -= toCopy
            }
        }

        fun finish() {
            if (finished) return
            finished = true
            emitChunk(isFinal = 1)
            buffer.fill(0)
        }

        private fun emitChunk(isFinal: Byte) {
            val nonce = computeChunkNonce(baseIv, chunkIndex)
            val aad = computeChunkAad(header, chunkIndex, isFinal)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.ENCRYPT_MODE,
                SecretKeySpec(key, "AES"),
                GCMParameterSpec(GCM_TAG_BITS, nonce)
            )
            cipher.updateAAD(aad)
            val cipherBytes = cipher.doFinal(buffer, 0, buffered)
            val frameHeader = ByteBuffer.allocate(9).order(ByteOrder.BIG_ENDIAN).apply {
                putInt(chunkIndex)
                put(isFinal)
                putInt(cipherBytes.size)
            }.array()
            delegate.write(frameHeader)
            delegate.write(cipherBytes)
            buffered = 0
            chunkIndex++
        }
    }

    private class ChunkedAeadInputStream(
        private val delegate: InputStream,
        private val key: ByteArray,
        private val header: ByteArray,
        private val baseIv: ByteArray,
        private val maxChunkPlainBytes: Int
    ) : InputStream() {
        private var currentPlain: ByteArray = ByteArray(0)
        private var pos = 0
        private var expectedChunkIndex = 0
        private var sawFinalChunk = false

        override fun read(): Int {
            val one = ByteArray(1)
            val n = read(one, 0, 1)
            return if (n == -1) -1 else (one[0].toInt() and 0xFF)
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (len == 0) return 0
            while (pos >= currentPlain.size) {
                if (sawFinalChunk) return -1
                refillNextChunk()
            }
            val toCopy = minOf(len, currentPlain.size - pos)
            System.arraycopy(currentPlain, pos, b, off, toCopy)
            pos += toCopy
            if (pos >= currentPlain.size) {
                currentPlain.fill(0)
            }
            return toCopy
        }

        fun verifyReachedFinalChunk() {
            while (!sawFinalChunk) {
                refillNextChunk()
                currentPlain.fill(0)
                pos = currentPlain.size
            }
        }

        private fun refillNextChunk() {
            val frameMeta = try {
                readExact(delegate, 9)
            } catch (e: EOFException) {
                throw GeneralSecurityException("Truncated .scm backup stream before final chunk", e)
            }
            val metaBuf = ByteBuffer.wrap(frameMeta).order(ByteOrder.BIG_ENDIAN)
            val frameIndex = metaBuf.int
            val isFinal = metaBuf.get()
            val cipherLen = metaBuf.int

            if (frameIndex != expectedChunkIndex) {
                throw GeneralSecurityException("Chunk sequence mismatch: expected $expectedChunkIndex, got $frameIndex")
            }
            if (isFinal != 0.toByte() && isFinal != 1.toByte()) {
                throw GeneralSecurityException("Invalid chunk final flag: $isFinal")
            }
            if (cipherLen < GCM_TAG_BYTES || cipherLen > maxChunkPlainBytes + GCM_TAG_BYTES) {
                throw GeneralSecurityException("Invalid chunk ciphertext length: $cipherLen")
            }

            val cipherBytes = try {
                readExact(delegate, cipherLen)
            } catch (e: EOFException) {
                throw GeneralSecurityException("Truncated .scm chunk payload", e)
            }

            val nonce = computeChunkNonce(baseIv, expectedChunkIndex)
            val aad = computeChunkAad(header, expectedChunkIndex, isFinal)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                SecretKeySpec(key, "AES"),
                GCMParameterSpec(GCM_TAG_BITS, nonce)
            )
            cipher.updateAAD(aad)
            currentPlain = cipher.doFinal(cipherBytes)
            pos = 0
            expectedChunkIndex++

            if (isFinal == 1.toByte()) {
                if (delegate.read() != -1) {
                    throw GeneralSecurityException("Unexpected trailing bytes after final .scm chunk")
                }
                sawFinalChunk = true
            }
        }
    }

    private fun Subscription.toExportDto(exportKey: Int) = ScmSubscriptionExportDto(
        exportKey = exportKey,
        name = name,
        category = category,
        priceCents = priceCents,
        currency = currency,
        cycleType = cycleType,
        customCycleDays = customCycleDays,
        startDate = startDate?.toString(),
        nextDueDate = nextDueDate.toString(),
        anchorDay = anchorDay,
        autoRenew = autoRenew,
        isTrial = isTrial,
        trialEndDate = trialEndDate?.toString(),
        payMethod = payMethod,
        cancelPath = cancelPath,
        note = note,
        status = status,
        pendingConfirm = pendingConfirm,
        pendingConfirmDueDate = pendingConfirmDueDate?.toString(),
        source = source,
        createdAtEpochMs = createdAt.toEpochMilli(),
        updatedAtEpochMs = updatedAt.toEpochMilli()
    )

    private fun PaymentRecord.toExportDto(subscriptionExportKey: Int?): ScmPaymentExportDto {
        val normCurrency = CurrencyCatalog.normalizeCode(currency)
        val normRate = if (normCurrency == "CNY") {
            CNY_RATE
        } else {
            val safeRate = if (exchangeRateToCny > BigDecimal.ZERO) exchangeRateToCny else BigDecimal.ONE
            safeRate.setScale(6, RoundingMode.HALF_UP)
        }
        return ScmPaymentExportDto(
            subscriptionExportKey = subscriptionExportKey,
            subscriptionName = subscriptionName,
            category = category,
            currency = normCurrency,
            paidAmountCents = paidAmountCents,
            exchangeRateToCny = normRate.toPlainString(),
            paidCnyCents = paidCnyCents,
            billingDueDate = billingDueDate?.toString(),
            paidDate = paidDate.toString(),
            source = source,
            note = note,
            createdAtEpochMs = createdAt.toEpochMilli(),
            updatedAtEpochMs = updatedAt.toEpochMilli()
        )
    }

    private fun ScmSubscriptionExportDto.toDomain(): Subscription {
        val parsedStart = startDate?.takeIf { it.isNotBlank() }?.let(LocalDate::parse)
        val parsedDue = LocalDate.parse(nextDueDate)
        val parsedTrial = trialEndDate?.takeIf { it.isNotBlank() }?.let(LocalDate::parse)
        val parsedPendingConfirmDue = pendingConfirmDueDate?.takeIf { it.isNotBlank() }?.let(LocalDate::parse)
        val safeName = name.trim().ifEmpty { throw IllegalArgumentException("Empty subscription name") }
        return Subscription(
            id = 0L,
            name = safeName,
            category = Subscription.normalizeCategory(category),
            priceCents = priceCents.coerceAtLeast(0L),
            currency = currency.ifBlank { "CNY" }.uppercase(),
            cycleType = cycleType,
            customCycleDays = if (cycleType == CycleType.CUSTOM_DAYS) (customCycleDays ?: 30).coerceAtLeast(1) else null,
            startDate = parsedStart,
            nextDueDate = parsedDue,
            anchorDay = anchorDay.coerceIn(1, 31),
            autoRenew = autoRenew,
            isTrial = isTrial,
            trialEndDate = if (isTrial) (parsedTrial ?: parsedDue) else null,
            payMethod = payMethod,
            cancelPath = cancelPath,
            note = note,
            status = status,
            pendingConfirm = pendingConfirm,
            pendingConfirmDueDate = parsedPendingConfirmDue,
            snoozedUntil = null,
            source = source,
            createdAt = Instant.ofEpochMilli(createdAtEpochMs),
            updatedAt = Instant.ofEpochMilli(updatedAtEpochMs)
        )
    }

    private fun ScmPaymentExportDto.toDomain(): PaymentRecord {
        val safeName = subscriptionName.trim().ifEmpty { throw IllegalArgumentException("Empty payment subscription name") }
        val normCurrency = CurrencyCatalog.normalizeCode(currency)
        val parsedRate = if (normCurrency == "CNY") {
            CNY_RATE
        } else {
            exchangeRateToCny.trim().toBigDecimalOrNull()
                ?.takeIf { it > BigDecimal.ZERO }
                ?.setScale(6, RoundingMode.HALF_UP)
                ?: CNY_RATE
        }
        return PaymentRecord(
            id = 0L,
            subscriptionId = null,
            subscriptionName = safeName,
            category = Subscription.normalizeCategory(category),
            currency = normCurrency,
            paidAmountCents = paidAmountCents.coerceAtLeast(0L),
            exchangeRateToCny = parsedRate,
            paidCnyCents = paidCnyCents.coerceAtLeast(0L),
            billingDueDate = billingDueDate?.takeIf { it.isNotBlank() }?.let(LocalDate::parse),
            paidDate = LocalDate.parse(paidDate),
            source = source,
            note = note,
            createdAt = Instant.ofEpochMilli(createdAtEpochMs),
            updatedAt = Instant.ofEpochMilli(updatedAtEpochMs)
        )
    }
}

package com.shoucaimiao.app.ui.vault

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shoucaimiao.app.data.vault.VaultFileShredder
import com.shoucaimiao.app.domain.model.AttachmentKind
import com.shoucaimiao.app.domain.model.MemoAttachmentMeta
import com.shoucaimiao.app.ui.i18n.LocalAppStrings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun VaultAttachmentViewerScreen(
    attachment: MemoAttachmentMeta?,
    isVaultUnlocked: Boolean,
    vaultViewModel: VaultViewModel,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    LaunchedEffect(isVaultUnlocked) {
        if (!isVaultUnlocked) {
            onBack()
        }
    }

    if (attachment == null) {
        return
    }

    var textToCopy by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = attachment.note.ifBlank { attachment.displayName },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = strings.vaultAttachmentMetaLine(
                            VaultFormatters.formatFileSize(attachment.sizeBytes),
                            VaultFormatters.formatDateTime(attachment.addedAtEpochMs)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (textToCopy != null) {
                    FilledTonalButton(
                        onClick = {
                            textToCopy?.let { txt ->
                                vaultViewModel.copySensitive(attachment.displayName, txt)
                            }
                        }
                    ) {
                        Text(strings.vaultCopySecretBtn)
                    }
                }
                IconButton(onClick = { vaultViewModel.lockVaultNow(showToast = true) }) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = strings.vaultLockNowDesc,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (attachment.kind) {
                AttachmentKind.IMAGE -> {
                    InMemoryZoomImageViewer(
                        attachmentId = attachment.id,
                        vaultViewModel = vaultViewModel
                    )
                }

                AttachmentKind.PDF -> {
                    InAppPdfViewer(
                        attachment = attachment,
                        vaultViewModel = vaultViewModel
                    )
                }

                AttachmentKind.TEXT -> {
                    InMemoryTextViewer(
                        attachmentId = attachment.id,
                        vaultViewModel = vaultViewModel,
                        onTextLoaded = { loaded -> textToCopy = loaded }
                    )
                }

                AttachmentKind.OTHER -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp)
                    ) {
                        VaultStyleCard {
                            Text(
                                text = strings.vaultViewerExternalDialogTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = strings.vaultViewerExternalDialogBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    vaultViewModel.openAttachmentInExternalApp(context, attachment)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(strings.vaultViewerExternalOpenBtn)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InMemoryZoomImageViewer(
    attachmentId: String,
    vaultViewModel: VaultViewModel
) {
    var scale by remember(attachmentId) { mutableFloatStateOf(1f) }
    var offset by remember(attachmentId) { mutableStateOf(Offset.Zero) }

    val decodedBitmap by produceState<Bitmap?>(initialValue = null, attachmentId) {
        val res = vaultViewModel.loadDecryptedBytes(attachmentId)
        val plain = res.getOrNull()
        if (plain != null) {
            value = try {
                withContext(Dispatchers.Default) {
                    VaultViewModel.decodeSampledBitmap(plain, maxSidePx = 3072)
                }
            } finally {
                plain.fill(0)
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E0F12))
            .pointerInput(attachmentId) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1.05f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                        }
                    }
                )
            }
            .pointerInput(attachmentId) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(1f, 5f)
                    scale = newScale
                    offset = if (newScale <= 1.01f) {
                        Offset.Zero
                    } else {
                        offset + pan
                    }
                }
            }
    ) {
        if (decodedBitmap == null) {
            CircularProgressIndicator()
        } else {
            Image(
                bitmap = decodedBitmap!!.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
            )
        }
    }
}

private val pdfCleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

private class PdfSessionHandle(
    val tempFile: File,
    private val pfd: ParcelFileDescriptor,
    private val renderer: PdfRenderer,
    private val renderMutex: Mutex = Mutex()
) {
    private var isClosed: Boolean = false
    val pageCount: Int = renderer.pageCount

    suspend fun renderPageBitmap(pageIndex: Int): Bitmap? = withContext(Dispatchers.IO) {
        renderMutex.withLock {
            if (isClosed) return@withLock null
            runCatching {
                renderer.openPage(pageIndex).use { page ->
                    val targetWidth = 1440
                    val targetHeight = ((page.height.toFloat() / page.width.coerceAtLeast(1)) * targetWidth)
                        .toInt()
                        .coerceIn(200, 3200)
                    val bmp = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(android.graphics.Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                }
            }.getOrNull()
        }
    }

    fun closeAndShredAsync() {
        pdfCleanupScope.launch {
            renderMutex.withLock {
                if (isClosed) return@withLock
                isClosed = true
                runCatching { renderer.close() }
                runCatching { pfd.close() }
                VaultFileShredder.shredAndDelete(tempFile)
            }
        }
    }
}

@Composable
private fun InAppPdfViewer(
    attachment: MemoAttachmentMeta,
    vaultViewModel: VaultViewModel
) {
    val strings = LocalAppStrings.current
    var pdfHandle by remember(attachment.id) { mutableStateOf<PdfSessionHandle?>(null) }
    var loadError by remember(attachment.id) { mutableStateOf<String?>(null) }
    var disposed by remember(attachment.id) { mutableStateOf(false) }

    DisposableEffect(attachment.id) {
        disposed = false
        onDispose {
            disposed = true
            val active = pdfHandle
            pdfHandle = null
            active?.closeAndShredAsync()
        }
    }

    LaunchedEffect(attachment.id) {
        val fileRes = vaultViewModel.prepareTempPdfFile(attachment)
        fileRes.onSuccess { file ->
            val opened = withContext(Dispatchers.IO) {
                var pfd: ParcelFileDescriptor? = null
                try {
                    pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                    val renderer = PdfRenderer(pfd)
                    Result.success(PdfSessionHandle(tempFile = file, pfd = pfd, renderer = renderer))
                } catch (t: Throwable) {
                    runCatching { pfd?.close() }
                    VaultFileShredder.shredAndDelete(file)
                    Result.failure(t)
                }
            }
            opened.onSuccess { handle ->
                if (disposed) {
                    handle.closeAndShredAsync()
                } else {
                    pdfHandle = handle
                }
            }.onFailure { e ->
                loadError = e.message ?: "PDF Error"
            }
        }.onFailure { e ->
            loadError = e.message ?: "PDF Error"
        }
    }

    val handle = pdfHandle
    when {
        loadError != null -> {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Text(loadError!!, color = MaterialTheme.colorScheme.error)
            }
        }

        handle == null -> {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                CircularProgressIndicator()
            }
        }

        else -> {
            var zoom by remember(attachment.id) { mutableFloatStateOf(1f) }
            var panX by remember(attachment.id) { mutableFloatStateOf(0f) }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(attachment.id) {
                        detectTransformGestures { _, pan, z, _ ->
                            val nextZoom = (zoom * z).coerceIn(1f, 3.5f)
                            zoom = nextZoom
                            panX = if (nextZoom <= 1.01f) 0f else (panX + pan.x)
                        }
                    },
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(handle.pageCount, key = { it }) { pageIndex ->
                    PdfSinglePageCard(
                        handle = handle,
                        pageIndex = pageIndex,
                        totalPages = handle.pageCount,
                        zoom = zoom,
                        panX = panX,
                        pageLabel = strings.vaultViewerPdfPageIndicator(pageIndex + 1, handle.pageCount)
                    )
                }
            }
        }
    }
}

@Composable
private fun PdfSinglePageCard(
    handle: PdfSessionHandle,
    pageIndex: Int,
    totalPages: Int,
    zoom: Float,
    panX: Float,
    pageLabel: String
) {
    val pageBitmap by produceState<Bitmap?>(initialValue = null, handle, pageIndex) {
        value = handle.renderPageBitmap(pageIndex)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (pageBitmap == null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                ) {
                    CircularProgressIndicator()
                }
            } else {
                Image(
                    bitmap = pageBitmap!!.asImageBitmap(),
                    contentDescription = "$pageLabel / $totalPages",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            translationX = panX
                        }
                )
            }
            Text(
                text = pageLabel,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF4B5563),
                modifier = Modifier.padding(vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun InMemoryTextViewer(
    attachmentId: String,
    vaultViewModel: VaultViewModel,
    onTextLoaded: (String) -> Unit
) {
    val textContent by produceState<String?>(initialValue = null, attachmentId) {
        val res = vaultViewModel.loadDecryptedBytes(attachmentId)
        val plain = res.getOrNull()
        if (plain != null) {
            val decoded = try {
                plain.decodeToString()
            } finally {
                plain.fill(0)
            }
            value = decoded
            onTextLoaded(decoded)
        } else {
            value = ""
        }
    }

    if (textContent == null) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            CircularProgressIndicator()
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            VaultStyleCard {
                SelectionContainer {
                    Text(
                        text = textContent!!,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

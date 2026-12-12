package ai.nijatva.app.ui

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ai.nijatva.app.data.AppState
import ai.nijatva.app.data.Attachment
import ai.nijatva.app.data.Strings
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.widthIn

@Composable
fun NijatvaApp(viewModel: NijatvaViewModel) {
    val app = viewModel.app
    NijatvaTheme(app.theme) {
        NijatvaShell(viewModel)
    }
}

@Composable
private fun NijatvaShell(viewModel: NijatvaViewModel) {
    val app = viewModel.app
    val strings = viewModel.strings
    val context = LocalContext.current

    var composerText by remember { mutableStateOf("") }
    var pendingFiles by remember { mutableStateOf<List<Attachment>>(emptyList()) }
    var sheet by remember { mutableStateOf<Sheet?>(null) }
    var canvas by remember { mutableStateOf<CanvasDoc?>(null) }
    var showDrawer by remember { mutableStateOf(false) }
    var confirmDeleteAll by remember { mutableStateOf(false) }
    var imageToSave by remember { mutableStateOf<String?>(null) }
    var exportToSave by remember { mutableStateOf<ChatExport?>(null) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            for (uri in uris) {
                val attachment = attachmentFromUri(context, uri)
                if (attachment != null) pendingFiles = pendingFiles + attachment
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            for (uri in uris) {
                val attachment = attachmentFromUri(context, uri)
                if (attachment != null) pendingFiles = pendingFiles + attachment
            }
        }
    }

    val imageSaver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        val prompt = imageToSave
        if (uri != null && prompt != null) {
            if (ImageFactory.saveToUri(prompt, context.contentResolver, uri)) showToast(context, strings.imageSaved)
        }
        imageToSave = null
    }

    val exportSaver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        val export = exportToSave
        if (uri != null && export != null) {
            context.contentResolver.openOutputStream(uri)?.use { out -> out.write(export.content.toByteArray()) }
            showToast(context, strings.chatExported)
        }
        exportToSave = null
    }

    fun saveImage(prompt: String) {
        imageToSave = prompt
        imageSaver.launch("nijatva-image.png")
    }

    fun exportChat() {
        val export = viewModel.buildChatExport()
        if (export == null) {
            showToast(context, strings.nothingToExport)
        } else {
            exportToSave = export
            exportSaver.launch(export.fileName)
        }
    }

    fun sendComposer() {
        if (viewModel.generating.value) return
        val text = composerText.trim()
        if (text.isEmpty() && pendingFiles.isEmpty()) return
        viewModel.sendWithAttachments(text, pendingFiles)
        composerText = ""
        pendingFiles = emptyList()
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val wide = this.maxWidth >= 900.dp

        Row(Modifier.fillMaxSize()) {
            if (wide) {
                Sidebar(viewModel, strings, Modifier.width(288.dp).fillMaxHeight())
            }
            ChatPane(
                viewModel = viewModel,
                strings = strings,
                composerText = composerText,
                onComposerTextChange = { composerText = it },
                pendingFiles = pendingFiles,
                onRemoveFile = { index -> pendingFiles = pendingFiles.filterIndexed { i, _ -> i != index } },
                onPickFiles = { filePicker.launch(arrayOf("*/*")) },
                onPickImages = { imagePicker.launch(arrayOf("image/*")) },
                onSend = { sendComposer() },
                onStop = { viewModel.stop() },
                onOpenSheet = { sheet = it },
                onOpenCanvas = { doc -> canvas = doc },
                onSaveImage = { prompt -> saveImage(prompt) },
                showMenu = !wide,
                onMenu = { showDrawer = true },
            )
        }

        if (!wide && showDrawer) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)).clickable { showDrawer = false })
            Sidebar(viewModel, strings, Modifier.width(288.dp).fillMaxHeight(), onClose = { showDrawer = false })
        }

        sheet?.let { current ->
            SheetOverlay(onDismiss = { sheet = null }) {
                SheetPanel(
                    sheet = current,
                    viewModel = viewModel,
                    composerText = composerText,
                    onConsumeComposerText = { composerText = "" },
                    onClose = { sheet = null },
                    onOpenSheet = { next -> sheet = next },
                    onOpenCanvas = { doc -> canvas = doc },
                    onPickImages = { imagePicker.launch(arrayOf("image/*")) },
                    onRequestDeleteAll = { confirmDeleteAll = true },
                    onExport = { exportChat() },
                )
            }
        }

        canvas?.let { doc ->
            CanvasPanel(doc, strings, onClose = { canvas = null }, onToast = { message -> showToast(context, message) })
        }

        if (confirmDeleteAll) {
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).clickable { confirmDeleteAll = false },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.widthIn(max = 360.dp).padding(16.dp),
                ) {
                    Column {
                        Text(text = strings.deleteAllChats, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(text = strings.deleteAllChatsConfirm, style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { confirmDeleteAll = false }) { Text(text = strings.cancel) }
                            TextButton(onClick = {
                                confirmDeleteAll = false
                                viewModel.deleteAllChats()
                                showToast(context, strings.allChatsDeleted)
                            }) { Text(text = strings.confirmDelete) }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Turns a picked document [uri] into an attachment.  The MIME type is read from
 * the content resolver, and the display name from the document metadata.
 */
private fun attachmentFromUri(context: Context, uri: Uri): Attachment? {
    return try {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: "application/octet-stream"
        val name = resolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index) else null
            } else {
                null
            }
        } ?: uri.lastPathSegment ?: "file"
        Attachment(name = name, isImg = mime.startsWith("image/"), url = uri.toString())
    } catch (e: Exception) {
        try {
            Attachment(name = uri.lastPathSegment ?: "file", isImg = false, url = uri.toString())
        } catch (e2: Exception) {
            null
        }
    }
}

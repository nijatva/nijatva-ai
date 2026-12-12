package ai.nijatva.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ai.nijatva.app.data.Strings

/**
 * A code canvas panel.  It is an editable text area that can be copied or saved.
 */
@Composable
fun CanvasPanel(doc: CanvasDoc, strings: Strings, onClose: () -> Unit, onToast: (String) -> Unit) {
    var text by remember(doc) { mutableStateOf(doc.text) }
    val context = LocalContext.current

    fun fileName(): String {
        var name = doc.title.replace(Regex("[^\\w\\u0900-\\u097F -]"), "").trim()
        if (name.isEmpty()) name = "canvas"
        if (name.length > 40) name = name.substring(0, 40).trimEnd()
        return name + ".txt"
    }

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out -> out.write(text.toByteArray()) }
                onToast(strings.canvasSaved)
            } catch (e: Exception) {
                // Saving can fail if the chosen location disappears or is not writable.
                onToast(e.message ?: "Could not save the canvas.")
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = if (this.maxWidth < 632.dp) this.maxWidth * 0.95f else 600.dp

        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)).clickable { onClose() })
        Surface(
            modifier = Modifier.align(Alignment.CenterEnd).width(width).fillMaxHeight(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(text = doc.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    TextButton(onClick = onClose) { Text(text = strings.close) }
                }
                TextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    maxLines = 20,
                )
                Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        copyToClipboard(context, text)
                        onToast(strings.copied)
                    }) { Text(text = strings.copy) }
                    TextButton(onClick = { saveLauncher.launch(fileName()) }) { Text(text = strings.download) }
                }
            }
        }
    }
}

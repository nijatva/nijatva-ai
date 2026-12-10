package ai.nijatva.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.companion? no
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ai.nijatva.app.data.Block
import ai.nijatva.app.data.Source
import ai.nijatva.app.data.Strings
import ai.nijatva.app.data.Step
import ai.nijatva.app.data.fmt

/**
 * Renders one block of an answer.  Clicking a chip sends its text as a new
 * message; code blocks can be sent to the canvas, image cards saved as PNGs.
 */
@Composable
fun BlockView(
    block: Block,
    strings: Strings,
    onChip: (String) -> Unit,
    onOpenCanvas: (CanvasDoc) -> Unit,
    onSaveImage: (String) -> Unit,
) {
    Box(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        when (block) {
            is Block.H -> Text(
                text = inlineText(block.text),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            is Block.P -> Text(text = inlineText(block.text), style = MaterialTheme.typography.bodyMedium)
            is Block.Ul -> BulletList(block.items)
            is Block.Ol -> NumberedList(block.items)
            is Block.Steps -> Steps(block.items)
            is Block.Code -> CodeBlock(block, strings, onOpenCanvas)
            is Block.Image -> ImageBlock(block, strings, onSaveImage)
            is Block.Video -> VideoBlock(block)
            is Block.Audio -> AudioBlock(block, strings)
            is Block.Table -> TableBlock(block)
            is Block.Callout -> CalloutBlock(block)
            is Block.Sources -> SourcesBlock(block.items)
            is Block.Reason -> ReasonBlock(block, strings)
            is Block.Chips -> ChipsBlock(block.items, onChip)
        }
    }
}

@Composable
private fun BulletList(items: List<String>) {
    Column {
        items.forEach { item ->
            Row {
                Text(text = "•", modifier = Modifier.width(14.dp))
                Text(text = inlineText(item), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun NumberedList(items: List<String>) {
    Column {
        items.forEachIndexed { index, item ->
            Row {
                Text(text = "${index + 1}.", modifier = Modifier.width(18.dp))
                Text(text = inlineText(item), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun Steps(items: List<Step>) {
    Column {
        items.forEachIndexed { index, step ->
            Row {
                Box(
                    modifier = Modifier.size(20.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = "${index + 1}", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelSmall)
                }
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(text = inlineText(step.t), fontWeight = FontWeight.Bold)
                    Text(text = inlineText(step.b), style = MaterialTheme.typography.bodySmall)
                }
            }
            if (index < items.lastIndex) Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun CodeBlock(block: Block.Code, strings: Strings, onOpenCanvas: (CanvasDoc) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(Modifier.padding(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = block.lang.ifEmpty { "text" }, style = MaterialTheme.typography.labelSmall)
                Row {
                    TextButton(onClick = { copyToClipboard(context, block.src) }) { Text(strings.copy) }
                    TextButton(onClick = { onOpenCanvas(CanvasDoc(strings.canvasCode.fmt(block.lang.ifEmpty { "text" }), block.src)) }) {
                        Text(strings.canvas)
                    }
                }
            }
            Text(text = block.src, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
private fun ImageBlock(block: Block.Image, strings: Strings, onSaveImage: (String) -> Unit) {
    val bitmap: ImageBitmap = ImageFactory.image(block.src)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column {
            Image(bitmap = bitmap, contentDescription = block.caption, modifier = Modifier.fillMaxWidth().aspectRatio(1.6f))
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(text = block.caption, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { onSaveImage(block.src) }) { Text(strings.download) }
            }
        }
    }
}

@Composable
private fun VideoBlock(block: Block.Video) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column {
            if (block.frames.isNotEmpty()) {
                Row(Modifier.fillMaxWidth()) {
                    FrameImage(block.frames.getOrNull(0))
                    FrameImage(block.frames.getOrNull(1))
                }
                Row(Modifier.fillMaxWidth()) {
                    FrameImage(block.frames.getOrNull(2))
                    FrameImage(block.frames.getOrNull(3))
                }
            }
            if (block.meta.isNotEmpty()) {
                Text(text = block.meta, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(8.dp))
            }
        }
    }
}

@Composable
private fun RowScope.FrameImage(prompt: String?) {
    if (prompt == null) {
        Spacer(Modifier.weight(1f))
        return
    }
    Image(
        bitmap = ImageFactory.image(prompt),
        contentDescription = prompt,
        modifier = Modifier.weight(1f).aspectRatio(1.6f),
    )
}

@Composable
private fun AudioBlock(block: Block.Audio, strings: Strings) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val barColor = MaterialTheme.colorScheme.primary
    val barHeights = (0 until 42).map { i -> 18 + Math.floorMod(block.seed ushr (i % 12), 40) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column {
            Canvas(Modifier.fillMaxWidth().height(56.dp)) {
                val barWidth = size.width / (barHeights.size * 2f)
                barHeights.forEachIndexed { index, height ->
                    val x = barWidth * (index * 2 + 0.5f)
                    val halfHeight = size.height * (height / 100f) / 2
                    drawLine(
                        color = barColor,
                        start = Offset(x, size.height / 2 - halfHeight),
                        end = Offset(x, size.height / 2 + halfHeight),
                        strokeWidth = barWidth,
                    )
                }
            }
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(text = block.meta, style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { if (!TonePlayer.play(block.seed)) showToast(context, strings.audioUnavailable) }) { Text(strings.play) }
            }
        }
    }
}

@Composable
private fun TableBlock(block: Block.Table) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column {
            Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface), verticalAlignment = Alignment.CenterVertically) {
                block.head.forEach { heading ->
                    Text(
                        text = heading,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.weight(1f).padding(6.dp),
                    )
                }
            }
            block.rows.forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    repeat(block.head.size) { column ->
                        Text(
                            text = row.getOrNull(column)?.let { inlineText(it) } ?: androidx.compose.ui.text.AnnotatedString(""),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f).padding(6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalloutBlock(block: Block.Callout) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(Modifier.padding(10.dp)) {
            Text(text = block.title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(text = inlineText(block.text), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun SourcesBlock(items: List<Source>) {
    Column {
        items.forEach { source ->
            Row {
                Text(text = "${source.n}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(22.dp))
                Column {
                    Text(text = inlineText(source.title), style = MaterialTheme.typography.bodySmall)
                    Text(text = source.meta, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun ReasonBlock(block: Block.Reason, strings: Strings) {
    var expanded by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column {
            Row(
                Modifier.fillMaxWidth().clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = if (expanded) "▾ " else "▸ ", color = MaterialTheme.colorScheme.primary)
                Text(
                    text = if (block.ms.isNotEmpty()) "${strings.reasoning} · ${block.ms}" else strings.reasoning,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(1f),
                )
            }
            if (expanded) {
                Column(Modifier.fillMaxWidth()) {
                    block.items.forEachIndexed { index, item ->
                        Row {
                            Text(text = "${index + 1}.", modifier = Modifier.width(18.dp))
                            Text(text = inlineText(item), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChipsBlock(items: List<String>, onChip: (String) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        items.forEach { chip ->
            TextButton(onClick = { onChip(chip) }, modifier = Modifier.fillMaxWidth()) {
                Text(chip)
            }
        }
    }
}

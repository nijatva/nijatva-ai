package ai.nijatva.app.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import ai.nijatva.app.data.AppState
import ai.nijatva.app.data.Attachment
import ai.nijatva.app.data.Chat
import ai.nijatva.app.data.Gem
import ai.nijatva.app.data.Message
import ai.nijatva.app.data.ModelCatalogue
import ai.nijatva.app.data.Mode
import ai.nijatva.app.data.ProgressStep
import ai.nijatva.app.data.Strings
import ai.nijatva.app.data.ThemeMode
import ai.nijatva.app.data.USER_NAME
import ai.nijatva.app.data.approximateTokens
import ai.nijatva.app.data.displayTitle
import ai.nijatva.app.data.fmt
import ai.nijatva.app.data.formatTokens
import ai.nijatva.app.data.messageText
import kotlinx.coroutines.delay
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.draw.alpha

@Composable
fun ChatPane(
    viewModel: NijatvaViewModel,
    strings: Strings,
    composerText: String,
    onComposerTextChange: (String) -> Unit,
    pendingFiles: List<Attachment>,
    onRemoveFile: (Int) -> Unit,
    onPickFiles: () -> Unit,
    onPickImages: () -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onOpenSheet: (Sheet) -> Unit,
    onOpenCanvas: (CanvasDoc) -> Unit,
    onSaveImage: (String) -> Unit,
    showMenu: Boolean,
    onMenu: () -> Unit,
) {
    val app = viewModel.app
    val generating = viewModel.generating.value
    val context = LocalContext.current
    val chat = app.chats.firstOrNull { it.id == app.activeId }
    val canSend = composerText.isNotBlank() || pendingFiles.isNotEmpty()

    // The voice recogniser reports text through the view model; the composer owns the input.
    val voiceText = viewModel.voiceText.value
    LaunchedEffect(voiceText) {
        if (voiceText != null) {
            onComposerTextChange(voiceText)
            viewModel.clearVoiceText()
        }
    }

    val toastEvent = viewModel.toastMessage.value
    LaunchedEffect(toastEvent) {
        if (toastEvent != null) showToast(context, toastEvent.message)
    }

    Column(Modifier.fillMaxSize()) {
        TopBar(app, chat, strings, showMenu, onMenu, onOpenSheet)

        if (chat == null || chat.messages.isEmpty()) {
            Welcome(strings, onModePick = { viewModel.setMode(it) }, onSuggestion = { viewModel.send(it) })
        } else {
            Messages(
                chat = chat,
                strings = strings,
                gems = app.gems,
                onRegenerate = { id -> viewModel.regenerate(id) },
                onChip = { chip -> viewModel.send(chip) },
                onOpenCanvas = onOpenCanvas,
                onSaveImage = onSaveImage,
            )
        }

        Composer(
            app = app,
            strings = strings,
            generating = generating,
            composerText = composerText,
            onComposerTextChange = onComposerTextChange,
            pendingFiles = pendingFiles,
            onRemoveFile = onRemoveFile,
            onPickFiles = onPickFiles,
            onPickImages = onPickImages,
            onSend = onSend,
            onStop = onStop,
            onOpenSheet = onOpenSheet,
            canSend = canSend,
            onModeChange = { mode -> viewModel.setMode(mode) },
            onVoiceStart = { viewModel.startVoiceListen() },
            onVoiceStop = { viewModel.stopVoiceListen() },
            listening = viewModel.voiceListening.value,
        )
    }
}

@Composable
fun TopBar(
    app: AppState,
    chat: Chat?,
    strings: Strings,
    showMenu: Boolean,
    onMenu: () -> Unit,
    onOpenSheet: (Sheet) -> Unit,
) {
    val title = chat?.let { displayTitle(it, strings.untitled) } ?: strings.untitled

    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showMenu) {
            TextButton(onClick = onMenu) { Text("☰") }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Spacer(Modifier.weight(1f))
        if (app.indus) {
            Text(text = strings.indusAi, style = MaterialTheme.typography.labelSmall, color = modeColor(app.mode))
            Spacer(Modifier.width(8.dp))
        }
        Text(text = strings.modeLabel(app.mode).name, style = MaterialTheme.typography.labelSmall, color = modeColor(app.mode))
    }
}

@Composable
fun Welcome(strings: Strings, onModePick: (Mode) -> Unit, onSuggestion: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(20.dp)) {
        Text(text = strings.greeting.fmt(USER_NAME), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text(text = strings.sub, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            strings.tags.forEach { Text(text = it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Spacer(Modifier.height(14.dp))
        Mode.entries.filter { it != Mode.AUTO }.forEach { mode -> ModeCard(mode, strings, onModePick) }
        Spacer(Modifier.height(14.dp))
        Text(text = strings.tryThese, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            strings.suggestions.forEach { suggestion ->
                TextButton(onClick = { onSuggestion(suggestion) }, modifier = Modifier.fillMaxWidth()) { Text(suggestion) }
            }
        }
    }
}

@Composable
fun ModeCard(mode: Mode, strings: Strings, onModePick: (Mode) -> Unit) {
    val label = strings.modeLabel(mode)
    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onModePick(mode) },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(Modifier.padding(12.dp)) {
            Box(Modifier.size(10.dp).background(modeColor(mode), CircleShape))
            Spacer(Modifier.width(10.dp))
            Column {
                Text(text = label.name, fontWeight = FontWeight.Bold, color = modeColor(mode))
                Text(text = label.desc, style = MaterialTheme.typography.bodyMedium)
                Text(text = label.tag, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun Messages(
    chat: Chat,
    strings: Strings,
    gems: List<Gem>,
    onRegenerate: (String) -> Unit,
    onChip: (String) -> Unit,
    onOpenCanvas: (CanvasDoc) -> Unit,
    onSaveImage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val messages = chat.messages
    val blockCount = messages.sumOf { message -> if (message is Message.Ai) message.blocks.size else 0 }

    val scrollKey = listOf(chat.id, messages.size, blockCount)
    LaunchedEffect(scrollKey) {
        withFrameNanos { }
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    Column(Modifier.fillMaxWidth().verticalScroll(scrollState)) {
        messages.forEach { message ->
            when (message) {
                is Message.User -> UserMessage(message, strings)
                is Message.Ai -> AiMessage(message, strings, gems, onRegenerate, onChip, onOpenCanvas, onSaveImage)
            }
        }
    }
}

@Composable
fun UserMessage(message: Message.User, strings: Strings) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.End,
    ) {
        Column(
            Modifier.background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(14.dp)).padding(12.dp),
        ) {
            if (message.files.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    message.files.forEach { file ->
                        Text(text = file.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Text(text = inlineText(message.text), color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Composable
fun AiMessage(
    message: Message.Ai,
    strings: Strings,
    gems: List<Gem>,
    onRegenerate: (String) -> Unit,
    onChip: (String) -> Unit,
    onOpenCanvas: (CanvasDoc) -> Unit,
    onSaveImage: (String) -> Unit,
) {
    val context = LocalContext.current
    val model = ModelCatalogue.byId(message.model)
    val gem = message.gem?.let { id -> gems.firstOrNull { it.id == id } }
    val mode = strings.modeLabel(message.mode)
    val text = messageText(message)

    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
        Box(
            Modifier.size(32.dp).background(modeColor(message.mode), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = "N", color = Color.White, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(text = strings.appTitle, color = modeColor(message.mode), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                if (model.name.isNotEmpty()) {
                    Text(text = model.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (message.indus) {
                    Text(text = strings.indusAi, style = MaterialTheme.typography.labelSmall, color = modeColor(message.mode))
                }
                if (gem != null) {
                    Text(text = "${gem.emoji} ${gem.name}", style = MaterialTheme.typography.labelSmall, color = modeColor(message.mode))
                }
                if (message.autoMode != null) {
                    Text(text = strings.autoDetected.fmt(mode.name), style = MaterialTheme.typography.labelSmall, color = modeColor(message.mode))
                }
            }

            if (message.progress.isNotEmpty()) {
                Column(Modifier.fillMaxWidth()) { message.progress.forEach { step -> ProgressRow(step) } }
            } else if (!message.done && message.blocks.isEmpty()) {
                TypingDots(modeColor(message.mode))
            }

            message.blocks.forEach { block -> BlockView(block, strings, onChip, onOpenCanvas, onSaveImage) }

            if (message.done) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { copyToClipboard(context, text); showToast(context, strings.copied) }) { Text(strings.copy) }
                    TextButton(onClick = { onRegenerate(message.id) }) { Text(strings.regenerate) }
                    TextButton(onClick = { shareText(context, text, strings.share) }) { Text(strings.share) }
                }
            }
        }
    }
}

@Composable
private fun ProgressRow(step: ProgressStep) {
    Row {
        Text(text = if (step.done) "✓" else "…", color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(16.dp))
        Text(text = step.text, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
fun TypingDots(color: Color) {
    val transition = androidx.compose.animation.core.rememberInfiniteTransition()
    val alpha = transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(durationMillis = 600),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
        ),
    )
    Text(text = "…", color = color, modifier = Modifier.alpha(alpha.value))
}

@Composable
fun Composer(
    app: AppState,
    strings: Strings,
    generating: Boolean,
    composerText: String,
    onComposerTextChange: (String) -> Unit,
    pendingFiles: List<Attachment>,
    onRemoveFile: (Int) -> Unit,
    onPickFiles: () -> Unit,
    onPickImages: () -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onOpenSheet: (Sheet) -> Unit,
    canSend: Boolean,
    onModeChange: (Mode) -> Unit,
    onVoiceStart: () -> Unit,
    onVoiceStop: () -> Unit,
    listening: Boolean,
) {
    val context = LocalContext.current

    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).padding(10.dp)) {
        ModelBar(app, strings, onOpenSheet)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Mode.entries.forEach { mode ->
                SelectableButton(
                    text = strings.modeLabel(mode).name,
                    selected = app.mode == mode,
                    onClick = { onModeChange(mode) },
                )
            }
        }
        if (pendingFiles.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                pendingFiles.forEachIndexed { index, file ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = file.name, style = MaterialTheme.typography.labelSmall)
                        TextButton(onClick = { onRemoveFile(index) }) { Text("×") }
                    }
                }
            }
        }
        TextField(
            value = composerText,
            onValueChange = onComposerTextChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(text = strings.placeholder) },
            maxLines = 4,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { if (canSend) onSend() }),
        )
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text = strings.hint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            if (generating) {
                Button(onClick = onStop) { Text(text = strings.stop) }
            } else {
                Button(onClick = onSend, enabled = canSend) { Text(text = strings.send) }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = { onOpenSheet(Sheet.TOOLS) }) { Text(text = strings.features) }
            TextButton(onClick = onPickFiles) { Text(text = strings.attachFile) }
            TextButton(onClick = onPickImages) { Text(text = strings.attachImage) }
            if (listening) {
                TextButton(onClick = onVoiceStop) { Text(text = strings.voiceInput) }
            } else {
                TextButton(onClick = onVoiceStart) { Text(text = strings.voiceInput) }
            }
        }
    }
}

@Composable
fun ModelBar(app: AppState, strings: Strings, onOpenSheet: (Sheet) -> Unit) {
    val model = ModelCatalogue.byId(app.model)
    val chat = app.chats.firstOrNull { it.id == app.activeId }
    val used = approximateTokens(chat)

    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onOpenSheet(Sheet.MODELS) },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
            Spacer(Modifier.width(8.dp))
            Text(text = model.name, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(8.dp))
            Text(text = model.vendor, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            Text(
                text = if (used > 0) strings.tokensUsed.fmt(formatTokens(used)) else strings.ctxLabel.fmt(model.ctx),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun SelectableButton(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    if (selected) {
        Button(onClick = onClick, modifier = modifier) { Text(text = text) }
    } else {
        OutlinedButton(onClick = onClick, modifier = modifier) { Text(text = text) }
    }
}

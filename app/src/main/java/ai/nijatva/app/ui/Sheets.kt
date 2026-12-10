package ai.nijatva.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.commuted? no
import androidx.compose.ui.unit.dp
import ai.nijatva.app.data.AppState
import ai.nijatva.app.data.Gem
import ai.nijatva.app.data.Language
import ai.nijatva.app.data.ModelCatalogue
import ai.nijatva.app.data.ModelInfo
import ai.nijatva.app.data.Mode
import ai.nijatva.app.data.Strings
import ai.nijatva.app.data.Style
import ai.nijatva.app.data.ThemeMode
import ai.nijatva.app.data.Thinking
import ai.nijatva.app.data.fmt

/** Which sheet is open. */
enum class Sheet { MODELS, TOOLS, GEMS, SETTINGS }

@Composable
fun SheetOverlay(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val configuration = LocalConfiguration.current
    val maxSheetHeight = configuration.screenHeightDp.dp * 0.86f

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.62f)).clickable { onDismiss() })
        Surface(
            modifier = Modifier.fillMaxWidth().heightIn(max = maxSheetHeight).align(Alignment.BottomCenter),
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomEnd = 0.dp, bottomStart = 0.dp),
            color = MaterialTheme.colorScheme.background,
        ) {
            content()
        }
    }
}

@Composable
fun SheetPanel(
    sheet: Sheet,
    viewModel: NijatvaViewModel,
    composerText: String,
    onConsumeComposerText: () -> Unit,
    onClose: () -> Unit,
    onOpenSheet: (Sheet) -> Unit,
    onOpenCanvas: (CanvasDoc) -> Unit,
    onPickImages: () -> Unit,
    onRequestDeleteAll: () -> Unit,
    onExport: () -> Unit,
) {
    val app = viewModel.app
    val strings = viewModel.strings

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text = sheetTitle(sheet, strings), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onClose) { Text(text = strings.close) }
        }
        Box(Modifier.fillMaxWidth().weight(1f)) {
            when (sheet) {
                Sheet.MODELS -> ModelsSheet(viewModel, strings, app)
                Sheet.TOOLS -> ToolsSheet(viewModel, strings, app, composerText, onConsumeComposerText, onClose, onOpenSheet, onOpenCanvas, onPickImages)
                Sheet.GEMS -> GemsSheet(viewModel, strings, app)
                Sheet.SETTINGS -> SettingsSheet(viewModel, strings, app, onRequestDeleteAll, onExport)
            }
        }
    }
}

private fun sheetTitle(sheet: Sheet, strings: Strings): String = when (sheet) {
    Sheet.MODELS -> strings.chooseModel
    Sheet.TOOLS -> strings.features
    Sheet.GEMS -> strings.gems
    Sheet.SETTINGS -> strings.settings
}

@Composable
fun ModelsSheet(viewModel: NijatvaViewModel, strings: Strings, app: AppState) {
    var query by remember { mutableStateOf("") }
    val models = ModelCatalogue.models.filter { model ->
        query.isBlank() ||
            (model.name + " " + model.vendor + " " + model.tags.joinToString(" ") + " " + model.note).contains(query.trim(), ignoreCase = true)
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
        TextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            placeholder = { Text(text = strings.searchModels) },
            singleLine = true,
        )
        if (models.isEmpty()) {
            Text(text = strings.noModelMatches.fmt(query), modifier = Modifier.padding(12.dp))
        } else {
            for (group in ModelCatalogue.groups) {
                val groupModels = models.filter { it.group == group }
                if (groupModels.isNotEmpty()) {
                    Text(
                        text = group + " · " + groupModels.size,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                    groupModels.forEach { model ->
                        ModelRow(model = model, strings = strings, selected = model.id == app.model, onClick = {
                            viewModel.setModel(model.id)
                            viewModel.toast(strings.modelChosen.fmt(model.name))
                        })
                    }
                }
            }
        }
    }
}

@Composable
fun ModelRow(model: ModelInfo, strings: Strings, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp).clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(30.dp).background(MaterialTheme.colorScheme.surface, RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = model.name.substringBefore(' ').take(2), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(text = model.name, fontWeight = FontWeight.Bold)
                Text(
                    text = model.vendor + " · " + model.ctx + " · " + model.price + " · " + model.licence,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(text = model.note, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    model.tags.forEach { Text(text = it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary) }
                }
            }
            Text(text = if (selected) "✓" else "", color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun ToolsSheet(
    viewModel: NijatvaViewModel,
    strings: Strings,
    app: AppState,
    composerText: String,
    onConsumeComposerText: () -> Unit,
    onClose: () -> Unit,
    onOpenSheet: (Sheet) -> Unit,
    onOpenCanvas: (CanvasDoc) -> Unit,
    onPickImages: () -> Unit,
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolTile(title = strings.photos, subtitle = strings.photosDesc, onClick = {
                onClose()
                onPickImages()
            })
            ToolTile(title = strings.camera, subtitle = "", onClick = {
                onClose()
                onPickImages()
                viewModel.toast(strings.cameraCaptureNote)
            })
            ToolTile(title = strings.avatar, subtitle = strings.avatarDesc, onClick = {
                onClose()
                viewModel.sendAvatar()
            })
        }

        ToolRow(strings.createImages, strings.createImagesDesc, onClick = {
            val prompt = composerText.trim()
            onClose()
            viewModel.sendImage(prompt)
            onConsumeComposerText()
        })
        ToolRow(strings.video, strings.videoDesc, badge = strings.upgrade, onClick = {
            val prompt = composerText.trim()
            onClose()
            viewModel.sendVideo(prompt)
            onConsumeComposerText()
        })
        ToolRow(strings.createMusic, strings.createMusicDesc, onClick = {
            val prompt = composerText.trim()
            onClose()
            viewModel.sendMusic(prompt)
            onConsumeComposerText()
        })
        ToolRow(strings.canvas, strings.canvasDesc, onClick = {
            onClose()
            onOpenCanvas(viewModel.canvasDoc())
        })
        ToolRow(strings.deepResearch, strings.deepResearchDesc, onClick = {
            onClose()
            viewModel.setMode(Mode.RESEARCH)
            viewModel.toast(strings.deepResearchOn)
        })
        ToolRow(strings.guidedLearning, strings.guidedLearningDesc, onClick = {
            val prompt = composerText.trim()
            onClose()
            viewModel.sendGuided(prompt)
            onConsumeComposerText()
        })

        // Personal Intelligence is a switch, not a navigation row.
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(text = strings.personalIntelligence, fontWeight = FontWeight.Bold)
                    Text(text = strings.personalIntelligenceDesc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(text = strings.labs, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Switch(checked = app.personal, onCheckedChange = { viewModel.setPersonal(it) })
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = {
                onClose()
                viewModel.toggleCompare()
                if (!app.compare) {
                    viewModel.toast(strings.compareOn.fmt(ModelCatalogue.byId(app.model).name, ModelCatalogue.byId(app.compareB).name))
                } else {
                    viewModel.toast(strings.compareOff)
                }
            }) { Text(text = strings.compare) }
            TextButton(onClick = { onOpenSheet(Sheet.GEMS) }) { Text(text = strings.gems) }
            TextButton(onClick = { onOpenSheet(Sheet.SETTINGS) }) { Text(text = strings.settings) }
        }
    }
}

@Composable
fun RowScope.ToolTile(title: String, subtitle: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.weight(1f).clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.padding(10.dp)) {
            Text(text = title, fontWeight = FontWeight.Bold)
            if (subtitle.isNotEmpty()) {
                Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun ToolRow(title: String, subtitle: String, badge: String = "", onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp).clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(30.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = title.take(1), style = MaterialTheme.typography.labelSmall)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(text = title, fontWeight = FontWeight.Bold)
                if (subtitle.isNotEmpty()) {
                    Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (badge.isNotEmpty()) {
                Text(text = badge, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun GemsSheet(viewModel: NijatvaViewModel, strings: Strings, app: AppState) {
    var name by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
        GemRow(gem = Gem("", strings.noGem, "✳", strings.noGemDesc), strings = strings, selected = app.gem == null, onClick = { viewModel.pickGem("") })
        app.gems.forEach { gem ->
            GemRow(gem = gem, strings = strings, selected = app.gem == gem.id, onClick = {
                viewModel.pickGem(gem.id)
                viewModel.toast(strings.gemSelected.fmt(gem.name))
            })
        }
        Text(
            text = strings.createGem,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
        TextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp),
            placeholder = { Text(text = strings.gemName) },
            singleLine = true,
        )
        TextField(
            value = emoji,
            onValueChange = { emoji = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp),
            placeholder = { Text(text = strings.gemEmoji) },
            singleLine = true,
        )
        TextField(
            value = instructions,
            onValueChange = { instructions = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp),
            placeholder = { Text(text = strings.gemInstructions) },
            maxLines = 3,
        )
        Button(
            onClick = {
                if (name.isBlank()) {
                    viewModel.toast(strings.gemNameMissing)
                } else if (instructions.isBlank()) {
                    viewModel.toast(strings.gemInstructionsMissing)
                } else {
                    viewModel.createGem(name, emoji, instructions)
                    viewModel.toast(strings.gemCreated.fmt(name))
                    name = ""
                    emoji = ""
                    instructions = ""
                }
            },
            modifier = Modifier.fillMaxWidth().padding(12.dp),
        ) { Text(text = strings.createGem) }
    }
}

@Composable
fun GemRow(gem: Gem, strings: Strings, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp).clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(30.dp).background(MaterialTheme.colorScheme.surface, RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = gem.emoji, style = MaterialTheme.typography.labelSmall)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(text = gem.name, fontWeight = FontWeight.Bold)
                if (gem.instructions.isNotEmpty()) {
                    Text(text = gem.instructions, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (selected) Text(text = "✓", color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun SettingsSheet(viewModel: NijatvaViewModel, strings: Strings, app: AppState, onRequestDeleteAll: () -> Unit, onExport: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
        // Response style.
        Text(
            text = strings.responseStyle,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
        Text(text = strings.responseStyleDesc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 12.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SelectableButton(text = strings.concise, selected = app.style == Style.CONCISE, onClick = { viewModel.setStyle(Style.CONCISE) })
            SelectableButton(text = strings.balanced, selected = app.style == Style.BALANCED, onClick = { viewModel.setStyle(Style.BALANCED) })
            SelectableButton(text = strings.detailed, selected = app.style == Style.DETAILED, onClick = { viewModel.setStyle(Style.DETAILED) })
        }

        // Thinking level.
        Text(
            text = strings.thinkingLevel,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
        Text(text = strings.thinkingLevelDesc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 12.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SelectableButton(text = strings.low, selected = app.thinking == Thinking.LOW, onClick = { viewModel.setThinking(Thinking.LOW) })
            SelectableButton(text = strings.medium, selected = app.thinking == Thinking.MEDIUM, onClick = { viewModel.setThinking(Thinking.MEDIUM) })
            SelectableButton(text = strings.high, selected = app.thinking == Thinking.HIGH, onClick = { viewModel.setThinking(Thinking.HIGH) })
        }

        // Toggles.
        Surface(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface) {
            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(text = strings.searchGrounding, fontWeight = FontWeight.Bold)
                    Text(text = strings.searchGroundingDesc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = app.grounding, onCheckedChange = { viewModel.setGrounding(it) })
            }
        }
        Surface(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface) {
            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(text = strings.codeExecution, fontWeight = FontWeight.Bold)
                    Text(text = strings.codeExecutionDesc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = app.codeExec, onCheckedChange = { viewModel.setCodeExec(it) })
            }
        }
        Surface(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface) {
            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(text = strings.personalIntelligence, fontWeight = FontWeight.Bold)
                    Text(text = strings.personalIntelligenceDesc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(text = strings.labs, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Switch(checked = app.personal, onCheckedChange = { viewModel.setPersonal(it) })
            }
        }

        // Theme.
        Text(text = strings.theme, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SelectableButton(text = strings.light, selected = app.theme == ThemeMode.LIGHT, onClick = { viewModel.setTheme(ThemeMode.LIGHT) })
            SelectableButton(text = strings.dark, selected = app.theme == ThemeMode.DARK, onClick = { viewModel.setTheme(ThemeMode.DARK) })
        }

        // Language.
        Text(text = strings.language, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SelectableButton(text = strings.english, selected = app.lang == Language.ENGLISH, onClick = { viewModel.setLang(Language.ENGLISH) })
            SelectableButton(text = strings.hindi, selected = app.lang == Language.HINDI, onClick = { viewModel.setLang(Language.HINDI) })
        }

        // Export and delete.
        Spacer(Modifier.height(10.dp))
        Button(onClick = onExport, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp)) { Text(text = strings.downloadChat) }
        Button(onClick = onRequestDeleteAll, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp)) { Text(text = strings.deleteAllChats) }
    }
}

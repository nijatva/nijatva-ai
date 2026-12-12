package ai.nijatva.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nijatva.ai.BuildConfig
import ai.nijatva.app.data.AppState
import ai.nijatva.app.data.Chat
import ai.nijatva.app.data.Language
import ai.nijatva.app.data.Strings
import ai.nijatva.app.data.ThemeMode
import ai.nijatva.app.data.displayTitle
import androidx.compose.foundation.layout.Box

@Composable
fun Sidebar(
    viewModel: NijatvaViewModel,
    strings: Strings,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null,
) {
    val app = viewModel.app
    var query by remember { mutableStateOf("") }

    Column(modifier.background(MaterialTheme.colorScheme.background).padding(10.dp)) {
        // Brand.
        Row(Modifier.fillMaxWidth().padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(34.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "N", color = Color.White, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(text = strings.appTitle, fontWeight = FontWeight.Bold)
                Text(text = strings.appSubtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            onClose?.let { close -> TextButton(onClick = close) { Text(text = strings.close) } }
        }

        // Indus AI connection.
        Surface(
            modifier = Modifier.fillMaxWidth().clickable { viewModel.toggleIndus() },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(28.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = "IA", style = MaterialTheme.typography.labelSmall)
                }
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(text = strings.indusAi, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (app.indus) strings.indusOn else strings.indusOff,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = app.indus, onCheckedChange = { viewModel.toggleIndus() })
            }
        }

        Spacer(Modifier.height(8.dp))
        Button(onClick = { viewModel.newChat() }, modifier = Modifier.fillMaxWidth()) { Text(text = strings.newChat) }
        Spacer(Modifier.height(8.dp))
        TextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(text = strings.searchChats) },
            singleLine = true,
        )
        Spacer(Modifier.height(8.dp))
        Text(text = strings.recent, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        val chats = app.chats.filter { chat ->
            chat.messages.isNotEmpty() && (query.isBlank() || displayTitle(chat, strings.untitled).contains(query.trim(), ignoreCase = true))
        }
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())) {
            if (chats.isEmpty()) {
                Text(text = strings.empty, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                chats.forEach { chat ->
                    ChatRow(
                        chat = chat,
                        strings = strings,
                        active = chat.id == app.activeId,
                        onClick = {
                            viewModel.selectChat(chat.id)
                            onClose?.invoke()
                        },
                        onDelete = { viewModel.deleteChat(chat.id) },
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(text = strings.language, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            SelectableButton(text = strings.english, selected = app.lang == Language.ENGLISH, onClick = { viewModel.setLang(Language.ENGLISH) })
            SelectableButton(text = strings.hindi, selected = app.lang == Language.HINDI, onClick = { viewModel.setLang(Language.HINDI) })
        }
        Text(text = strings.theme, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            SelectableButton(text = strings.light, selected = app.theme == ThemeMode.LIGHT, onClick = { viewModel.setTheme(ThemeMode.LIGHT) })
            SelectableButton(text = strings.dark, selected = app.theme == ThemeMode.DARK, onClick = { viewModel.setTheme(ThemeMode.DARK) })
        }
        Text(
            text = "Nijatva AI · v" + BuildConfig.VERSION_NAME,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
fun ChatRow(chat: Chat, strings: Strings, active: Boolean, onClick: () -> Unit, onDelete: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = if (active) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).background(modeColor(chat.mode), CircleShape))
            Spacer(Modifier.width(8.dp))
            Text(text = displayTitle(chat, strings.untitled), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            TextButton(onClick = onDelete) { Text(text = "×") }
        }
    }
}

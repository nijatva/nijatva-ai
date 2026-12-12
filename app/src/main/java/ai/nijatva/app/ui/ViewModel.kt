package ai.nijatva.app.ui

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ai.nijatva.app.data.AppState
import ai.nijatva.app.data.Attachment
import ai.nijatva.app.data.Block
import ai.nijatva.app.data.Chat
import ai.nijatva.app.data.Content
import ai.nijatva.app.data.ContentEn
import ai.nijatva.app.data.Gem
import ai.nijatva.app.data.IndusApiConfig
import ai.nijatva.app.data.Language
import ai.nijatva.app.data.Message
import ai.nijatva.app.data.ModelCatalogue
import ai.nijatva.app.data.Mode
import ai.nijatva.app.data.ProgressStep
import ai.nijatva.app.data.ReplyEngine
import ai.nijatva.app.data.ReplyRequest
import ai.nijatva.app.data.StateStore
import ai.nijatva.app.data.Strings
import ai.nijatva.app.data.Style
import ai.nijatva.app.data.ThemeMode
import ai.nijatva.app.data.Thinking
import ai.nijatva.app.data.contentFor
import ai.nijatva.app.data.defaultChats
import ai.nijatva.app.data.displayTitle
import ai.nijatva.app.data.fmt
import ai.nijatva.app.data.messageText
import ai.nijatva.app.data.newId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.nijatva.ai.IndusBridge

/** A code canvas document. */
data class CanvasDoc(val title: String, val text: String)

/** A one-off message for the app-wide toast. */
class ToastEvent(val message: String)

/** A chat exported to Markdown. */
data class ChatExport(val fileName: String, val content: String)

class NijatvaViewModel(application: Application) : AndroidViewModel(application) {

    private val store = StateStore(application)
    private val _app = mutableStateOf(store.load() ?: AppState())
    val app: AppState get() = _app.value

    /** True while a reply is streaming; the composer's button shows Stop. */
    val generating = mutableStateOf(false)

    private var replyJob: Job? = null
    private var replyToken: Int = 0

    /** The current language's UI text. */
    val strings: Strings get() = ai.nijatva.app.data.stringsFor(_app.value.lang)

    /** The current language's answer content (the local demo backend). */
    private fun content(): Content = ai.nijatva.app.data.contentFor(_app.value.lang)

    /** Voice input state shared with the composer. */
    val voiceListening = mutableStateOf(false)
    val voiceText = mutableStateOf<String?>(null)
    val toastMessage = mutableStateOf<ToastEvent?>(null)

    private val voiceInput = VoiceInput(
        context = getApplication(),
        onText = { text -> voiceText.value = text },
        onListening = { listening -> voiceListening.value = listening },
        onErrorMessage = { message -> toastMessage.value = ToastEvent(message) },
    )

    init {
        if (!store.hasSavedState()) {
            _app.value = _app.value.copy(chats = defaultChats())
            store.save(_app.value)
        }
    }

    // -----------------------------------------------------------------------
    // Chats
    // -----------------------------------------------------------------------

    fun newChat() {
        val app = _app.value
        val chat = Chat(newId(), null, app.mode)
        // Remove the empty chats, then put the new one first (the browser did the same).
        val chats = listOf(chat) + app.chats.filter { it.messages.isNotEmpty() }
        _app.value = app.copy(chats = chats, activeId = chat.id)
        store.save(_app.value)
    }

    fun selectChat(id: String) {
        val app = _app.value
        val chat = app.chats.firstOrNull { it.id == id } ?: return
        _app.value = app.copy(activeId = chat.id, mode = chat.mode)
        store.save(_app.value)
    }

    fun deleteChat(id: String) {
        val app = _app.value
        val chats = app.chats.filter { it.id != id }
        val activeId = if (app.activeId == id) chats.firstOrNull()?.id else app.activeId
        _app.value = app.copy(chats = chats, activeId = activeId)
        store.save(_app.value)
    }

    fun deleteAllChats() {
        _app.value = _app.value.copy(chats = emptyList(), activeId = null)
        store.save(_app.value)
    }

    // -----------------------------------------------------------------------
    // Sending messages
    // -----------------------------------------------------------------------

    fun send(prompt: String) {
        submit(prompt, emptyList(), null)
    }

    fun sendWithAttachments(prompt: String, files: List<Attachment>) {
        submit(prompt, files, null)
    }

    private fun submit(prompt: String, files: List<Attachment>, directBlocks: List<Block>?) {
        if (generating.value) return
        val text = prompt.trim()
        if (text.isEmpty() && files.isEmpty()) return

        val chat = ensureChat()
        val message = Message.User(newId(), text.ifEmpty { strings.attachNote }, files)
        val title = chat.title ?: titleFor(text, files)
        val updated = chat.copy(title = title, mode = _app.value.mode, messages = chat.messages + message)
        _app.value = _app.value.copy(chats = _app.value.chats.map { if (it.id == chat.id) updated else it }, activeId = chat.id)
        store.save(_app.value)

        startReply(chat.id, text.ifEmpty { strings.attachNote }, files, directBlocks)
    }

    private fun titleFor(text: String, files: List<Attachment>): String {
        val base = text.ifEmpty { files.firstOrNull()?.name ?: strings.untitled }
        return if (base.length > 60) base.take(60) else base
    }

    /** Replaces an answer with a fresh answer to the previous question. */
    fun regenerate(id: String) {
        if (generating.value) return
        val app = _app.value
        val chat = app.chats.firstOrNull { it.id == app.activeId } ?: return
        val index = chat.messages.indexOfFirst { it.id == id }
        if (index < 1) return
        val previous = chat.messages.take(index).filterIsInstance<Message.User>().lastOrNull() ?: return
        val messages = chat.messages.filterIndexed { i, _ -> i != index }
        _app.value = app.copy(chats = app.chats.map { if (it.id == chat.id) chat.copy(messages = messages) else it })
        store.save(_app.value)
        startReply(chat.id, previous.text, previous.files, null)
    }

    /** Starts a voice recognition session. */
    fun startVoiceListen() {
        voiceInput.start(_app.value.lang, strings)
    }

    /** Stops the current voice recognition session. */
    fun stopVoiceListen() {
        voiceInput.stop()
    }

    /** The composer takes the recognised text and calls this. */
    fun clearVoiceText() {
        voiceText.value = null
    }

    /** Sends a toast to the UI. */
    fun toast(message: String) {
        toastMessage.value = ToastEvent(message)
    }

    override fun onCleared() {
        voiceInput.stop()
        super.onCleared()
    }

    private fun ensureChat(): Chat {
        val app = _app.value
        val current = app.chats.firstOrNull { it.id == app.activeId }
        if (current != null) return current
        val chat = Chat(newId(), null, app.mode)
        _app.value = app.copy(chats = listOf(chat) + app.chats.filter { it.messages.isNotEmpty() }, activeId = chat.id)
        return chat
    }

    private fun startReply(chatId: String, prompt: String, files: List<Attachment>, directBlocks: List<Block>?) {
        if (replyJob?.isActive == true) return
        val app = _app.value
        val models = if (directBlocks == null && app.compare) listOf(app.model, app.compareB) else listOf(app.model)
        val token = ++replyToken
        replyJob = viewModelScope.launch {
            runReplies(chatId, prompt, files, directBlocks, models, token)
        }
    }

    private suspend fun runReplies(
        chatId: String,
        prompt: String,
        files: List<Attachment>,
        directBlocks: List<Block>?,
        models: List<String>,
        token: Int,
    ) {
        generating.value = true
        var message: Message.Ai? = null
        try {
            for (modelId in models) {
                if (replyToken != token) return
                val request = buildRequest(prompt, files, directBlocks, modelId)
                val engine = ReplyEngine(
                    request,
                    apiConfig = IndusApiConfig(
                        baseUrl = IndusBridge.baseUrl(getApplication()),
                        apiKey = IndusBridge.apiKey(getApplication()),
                        model = IndusBridge.model(getApplication()),
                    ),
                )
                val ai = Message.Ai(
                    id = newId(),
                    mode = engine.mode,
                    model = modelId,
                    gem = request.gem?.id,
                    indus = request.useIndusApi,
                    blocks = emptyList(),
                    progress = emptyList(),
                    autoMode = if (engine.autoMode) "auto" else null,
                    done = false,
                )
                message = ai
                appendMessage(chatId, ai)
                engine.stream(
                    onProgress = { steps -> updateAiMessage(chatId, ai.id) { it.copy(progress = steps) } },
                    onBlock = { block -> updateAiMessage(chatId, ai.id) { it.copy(blocks = it.blocks + block) } },
                )
                updateAiMessage(chatId, ai.id) { it.copy(progress = emptyList(), done = true) }
                message = null
            }
            store.save(_app.value)
        } catch (e: CancellationException) {
            message?.let { ai -> updateAiMessage(chatId, ai.id) { it.copy(progress = emptyList(), done = true) } }
            store.save(_app.value)
        } catch (e: Exception) {
            message?.let { ai -> updateAiMessage(chatId, ai.id) { it.copy(progress = emptyList(), done = true) } }
            store.save(_app.value)
        } finally {
            if (replyToken == token) generating.value = false
        }
    }

    private fun buildRequest(prompt: String, files: List<Attachment>, directBlocks: List<Block>?, modelId: String): ReplyRequest {
        val app = _app.value
        return ReplyRequest(
            prompt = prompt,
            mode = app.mode,
            language = app.lang,
            model = ModelCatalogue.byId(modelId),
            files = files,
            gem = app.gem?.let { id -> app.gems.firstOrNull { it.id == id } },
            style = app.style,
            thinking = app.thinking,
            grounding = app.grounding,
            codeExec = app.codeExec,
            personal = app.personal,
            useIndusApi = app.indus,
            directBlocks = directBlocks,
        )
    }

    fun stop() {
        replyToken++
        replyJob?.cancel()
        replyJob = null
    }

    private fun appendMessage(chatId: String, message: Message) {
        val app = _app.value
        val chat = app.chats.firstOrNull { it.id == chatId } ?: return
        val updated = chat.copy(messages = chat.messages + message)
        _app.value = app.copy(chats = app.chats.map { if (it.id == chatId) updated else it })
    }

    private fun updateAiMessage(chatId: String, messageId: String, transform: (Message.Ai) -> Message.Ai) {
        val app = _app.value
        val chat = app.chats.firstOrNull { it.id == chatId } ?: return
        val messages = chat.messages.map { if (it is Message.Ai && it.id == messageId) transform(it) else it }
        _app.value = app.copy(chats = app.chats.map { if (it.id == chatId) chat.copy(messages = messages) else it })
    }

    // -----------------------------------------------------------------------
    // Chat tools (they stream a fixed set of blocks, like the prototype).
    // -----------------------------------------------------------------------

    fun sendImage(prompt: String) {
        val text = prompt.trim().ifEmpty { strings.defaultImagePrompt }
        submit(text, emptyList(), content().imageAnswer(text))
    }

    fun sendVideo(prompt: String) {
        val text = prompt.trim().ifEmpty { strings.defaultImagePrompt }
        submit(text, emptyList(), content().videoAnswer(text))
    }

    fun sendMusic(prompt: String) {
        val text = prompt.trim().ifEmpty { strings.defaultImagePrompt }
        submit(text, emptyList(), content().musicAnswer(text))
    }

    fun sendGuided(prompt: String) {
        val text = prompt.trim().ifEmpty { strings.defaultImagePrompt }
        setMode(Mode.STUDY)
        submit(text, emptyList(), content().guidedAnswer(text))
    }

    fun sendAvatar() {
        val text = strings.avatarPrompt
        submit(text, emptyList(), content().avatarAnswer())
    }

    // -----------------------------------------------------------------------
    // Settings
    // -----------------------------------------------------------------------

    fun setTheme(theme: ThemeMode) {
        _app.value = _app.value.copy(theme = theme)
        store.save(_app.value)
    }

    fun setLang(lang: Language) {
        _app.value = _app.value.copy(lang = lang)
        store.save(_app.value)
    }

    fun setMode(mode: Mode) {
        val app = _app.value
        val chat = app.chats.firstOrNull { it.id == app.activeId }
        val chats = if (chat == null) app.chats else app.chats.map { if (it.id == chat.id) it.copy(mode = mode) else it }
        _app.value = app.copy(mode = mode, chats = chats)
        store.save(_app.value)
    }

    fun setModel(id: String) {
        _app.value = _app.value.copy(model = ModelCatalogue.byId(id).id)
        store.save(_app.value)
    }

    fun setStyle(style: Style) {
        _app.value = _app.value.copy(style = style)
        store.save(_app.value)
    }

    fun setThinking(thinking: Thinking) {
        _app.value = _app.value.copy(thinking = thinking)
        store.save(_app.value)
    }

    fun setGrounding(on: Boolean) {
        _app.value = _app.value.copy(grounding = on)
        store.save(_app.value)
    }

    fun setCodeExec(on: Boolean) {
        _app.value = _app.value.copy(codeExec = on)
        store.save(_app.value)
    }

    fun setPersonal(on: Boolean) {
        _app.value = _app.value.copy(personal = on)
        store.save(_app.value)
    }

    fun toggleCompare() {
        val app = _app.value
        val compare = !app.compare
        val compareB = if (compare && app.compareB == app.model) {
            if (app.model == "deepseek-v4-pro") "gemini-4-hydrogen" else "deepseek-v4-pro"
        } else {
            app.compareB
        }
        _app.value = app.copy(compare = compare, compareB = compareB)
        store.save(_app.value)
    }

    fun toggleIndus() {
        _app.value = _app.value.copy(indus = !_app.value.indus)
        store.save(_app.value)
    }

    // -----------------------------------------------------------------------
    // Gems
    // -----------------------------------------------------------------------

    fun createGem(name: String, emoji: String, instructions: String): Boolean {
        val gemName = name.trim()
        val gemInstructions = instructions.trim()
        if (gemName.isEmpty()) return false
        if (gemInstructions.isEmpty()) return false

        val gem = Gem(newId(), gemName, emoji.ifEmpty { "✳" }, gemInstructions)
        _app.value = _app.value.copy(gems = _app.value.gems + gem, gem = gem.id)
        store.save(_app.value)
        return true
    }

    fun pickGem(id: String) {
        _app.value = _app.value.copy(gem = if (id.isEmpty()) null else id)
        store.save(_app.value)
    }

    // -----------------------------------------------------------------------
    // Canvas
    // -----------------------------------------------------------------------

    fun canvasDoc(): CanvasDoc {
        val chat = _app.value.chats.firstOrNull { it.id == _app.value.activeId }
        val lastAi = chat?.messages?.lastOrNull { it is Message.Ai }
        if (lastAi is Message.Ai) {
            val code = lastAi.blocks.filterIsInstance<Block.Code>().firstOrNull()
            if (code != null) {
                return CanvasDoc(strings.canvasCode.fmt(code.lang.ifEmpty { "text" }), code.src)
            }
        }
        return CanvasDoc(strings.canvasPanel, strings.canvasPlaceholder)
    }

    // -----------------------------------------------------------------------
    // Chat export
    // -----------------------------------------------------------------------

    fun buildChatExport(): ChatExport? {
        val chat = _app.value.chats.firstOrNull { it.id == _app.value.activeId } ?: return null
        if (chat.messages.isEmpty()) return null

        val date = SimpleDateFormat("dd/MM/yyyy, HH:mm", Locale.ENGLISH).format(Date())
        val text = StringBuilder()
        text.append("# ").append(displayTitle(chat, strings.untitled)).append("\n\n")
        text.append("_Model: ").append(ModelCatalogue.byId(_app.value.model).name)
            .append(" · ").append(strings.modeLabel(chat.mode).name)
            .append(" · ").append(date).append("_\n\n")
        for (message in chat.messages) {
            if (message is Message.User) {
                text.append("## You\n\n").append(message.text).append("\n\n")
            } else if (message is Message.Ai) {
                text.append("## Nijatva\n\n").append(messageText(message)).append("\n")
            }
        }
        var name = displayTitle(chat, strings.untitled).replace(Regex("[^\\w\\u0900-\\u097F -]"), "").trim()
        if (name.isEmpty()) name = "chat"
        if (name.length > 48) name = name.substring(0, 48).trimEnd()
        return ChatExport("$name.md", text.toString())
    }
}

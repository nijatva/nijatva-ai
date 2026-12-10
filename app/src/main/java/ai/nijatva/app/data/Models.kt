package ai.nijatva.app.data

import java.util.Locale
import java.util.UUID

/** Colour theme chosen inside the app. */
enum class ThemeMode { DARK, LIGHT }

/** Interface language of the prototype. */
enum class Language { ENGLISH, HINDI }

/** Answer mode. [Mode.AUTO] is resolved into one of the three concrete modes. */
enum class Mode { AUTO, STUDY, RESEARCH, THINKING }

/** How long an answer should be. */
enum class Style { CONCISE, BALANCED, DETAILED }

/** Reasoning budget requested for reasoning-capable models. */
enum class Thinking { LOW, MEDIUM, HIGH }

/** Friendly labels of a mode in the current language. */
data class ModeLabel(val name: String, val desc: String, val tag: String)

/** The "Auto → …" chip text per concrete mode. */
data class ModeReason(val research: String, val thinking: String, val study: String) {
    fun forMode(mode: Mode): String = when (mode) {
        Mode.AUTO -> study
        Mode.STUDY -> study
        Mode.RESEARCH -> research
        Mode.THINKING -> thinking
    }
}

// ---------------------------------------------------------------------------
// Chats and messages
// ---------------------------------------------------------------------------

data class Chat(
    val id: String = newId(),
    val title: String? = null,
    val mode: Mode = Mode.AUTO,
    val messages: List<Message> = emptyList(),
    val ts: Long = System.currentTimeMillis(),
)

sealed class Message {
    abstract val id: String
    abstract val ts: Long

    data class User(
        override val id: String = newId(),
        val text: String = "",
        val files: List<Attachment> = emptyList(),
        override val ts: Long = System.currentTimeMillis(),
    ) : Message()

    data class Ai(
        override val id: String = newId(),
        val mode: Mode = Mode.AUTO,
        val model: String = "gemini-4-hydrogen",
        val gem: String? = null,
        val indus: Boolean = false,
        val blocks: List<Block> = emptyList(),
        val progress: List<ProgressStep> = emptyList(),
        val autoMode: String? = null,
        val done: Boolean = false,
        override val ts: Long = System.currentTimeMillis(),
    ) : Message()
}

data class ProgressStep(val text: String, val done: Boolean)

data class Attachment(val name: String, val isImg: Boolean, val url: String = "")

data class Step(val t: String, val b: String)

data class Source(val n: Int, val title: String, val meta: String)

/**
 * One piece of an answer.  The blocks below mirror the rich content of the
 * browser prototype.
 */
sealed class Block {
    data class H(val text: String) : Block()
    data class P(val text: String) : Block()
    data class Ul(val items: List<String>) : Block()
    data class Ol(val items: List<String>) : Block()
    data class Steps(val items: List<Step>) : Block()
    data class Code(val lang: String, val src: String) : Block()
    data class Image(val src: String, val caption: String = "") : Block()
    data class Video(val frames: List<String>, val meta: String = "") : Block()
    data class Audio(val seed: Int, val meta: String = "") : Block()
    data class Table(val head: List<String>, val rows: List<List<String>>) : Block()
    data class Callout(val title: String, val text: String) : Block()
    data class Sources(val items: List<Source>) : Block()
    data class Reason(val ms: String = "", val items: List<String>) : Block()
    data class Chips(val items: List<String>) : Block()
}

data class Gem(val id: String = newId(), val name: String = "", val emoji: String = "", val instructions: String = "")

// ---------------------------------------------------------------------------
// Model catalogue entry
// ---------------------------------------------------------------------------

data class ModelCaps(
    val vision: Boolean = false,
    val reasoning: Boolean = false,
    val image: Boolean = false,
    val video: Boolean = false,
    val audio: Boolean = false,
    val open: Boolean = false,
    val fast: Boolean = false,
    val local: Boolean = false,
)

data class ModelInfo(
    val id: String,
    val name: String,
    val vendor: String,
    val group: String,
    val ctx: String,
    val price: String,
    val licence: String,
    val note: String,
    val tags: List<String>,
    val caps: ModelCaps = ModelCaps(),
)

// ---------------------------------------------------------------------------
// Small helpers
// ---------------------------------------------------------------------------

/** Name shown on the welcome screen. Change this to the signed-in user. */
const val USER_NAME: String = "Pallavi"

/** Short id, good enough for the prototype (the browser used Math.random). */
fun newId(): String = UUID.randomUUID().toString().replace("-", "").substring(0, 8)

/** Title shown in the sidebar for a chat: its own title or its first question. */
fun displayTitle(chat: Chat, untitled: String): String {
    val title = chat.title
    if (title != null && title.isNotEmpty()) return title
    val firstUser = chat.messages.filterIsInstance<Message.User>().firstOrNull()
    val text = firstUser?.text.orEmpty()
    if (text.isNotEmpty()) return text.take(60)
    val file = firstUser?.files?.firstOrNull()
    if (file != null) return file.name.take(60)
    return untitled
}

/** Number of user messages in a chat. */
fun userMessageCount(chat: Chat): Int = chat.messages.count { it is Message.User }

/** Cheap token estimate: about four characters per token. */
fun approximateTokens(chat: Chat?): Int {
    if (chat == null) return 0
    var characters = 0
    for (message in chat.messages) characters += messageText(message).length
    return Math.round(characters / 4.0).toInt()
}

fun formatTokens(n: Int): String = when {
    n >= 1_000_000 -> String.format(Locale.ROOT, "%.1f", n.toDouble() / 1_000_000.0) + "M"
    n >= 1_000 -> Math.round(n / 1000.0).toString() + "K"
    else -> n.toString()
}

/** Markdown-ish text of a block, used by "Copy", "Share" and "Export chat". */
fun blockText(block: Block): String {
    fun strip(s: String): String = s.replace("**", "").replace("`", "")
    return when (block) {
        is Block.H -> strip(block.text) + "\n"
        is Block.P -> strip(block.text) + "\n"
        is Block.Ul -> block.items.joinToString("\n") { "• " + strip(it) } + "\n"
        is Block.Ol -> block.items.mapIndexed { i, s -> "${i + 1}. ${strip(s)}" }.joinToString("\n") + "\n"
        is Block.Steps -> block.items.mapIndexed { i, s -> "${i + 1}. ${strip(s.t)} — ${strip(s.b)}" }.joinToString("\n") + "\n"
        is Block.Code -> "```\n" + block.src + "\n```\n"
        is Block.Image -> "[image: " + block.caption + "]\n"
        is Block.Video -> "[video: " + block.meta + "]\n"
        is Block.Audio -> "[audio: " + block.meta + "]\n"
        is Block.Table -> {
            val lines = mutableListOf(block.head.joinToString(" | "))
            for (row in block.rows) lines.add(row.joinToString(" | ") { strip(it) })
            lines.joinToString("\n") + "\n"
        }
        is Block.Callout -> strip(block.title) + ": " + strip(block.text) + "\n"
        is Block.Sources -> block.items.joinToString("\n") { "[${it.n}] ${strip(it.title)} (${it.meta})" } + "\n"
        is Block.Reason -> block.items.mapIndexed { i, s -> "(${i + 1}) ${strip(s)}" }.joinToString("\n") + "\n"
        is Block.Chips -> ""
    }
}

/** Text of a whole message. */
fun messageText(message: Message): String = when (message) {
    is Message.User -> if (message.files.isNotEmpty()) {
        message.text + "\n[" + message.files.joinToString(", ") { it.name } + "]"
    } else {
        message.text
    }
    is Message.Ai -> message.blocks.joinToString("") { blockText(it) }
}

/** Kotlin helper for the translatable templates that carry values. */
fun String.fmt(vararg args: Any?): String = String.format(Locale.ROOT, this, *args)

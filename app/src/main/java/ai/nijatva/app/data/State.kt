package ai.nijatva.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Everything the prototype keeps for a visitor (the browser used localStorage). */
data class AppState(
    val theme: ThemeMode = ThemeMode.DARK,
    val lang: Language = Language.ENGLISH,
    val mode: Mode = Mode.AUTO,
    val chats: List<Chat> = emptyList(),
    val activeId: String? = null,
    val model: String = "gemini-4-hydrogen",
    val compare: Boolean = false,
    val compareB: String = "deepseek-v4-pro",
    val gem: String? = null,
    val gems: List<Gem> = defaultGems(),
    val style: Style = Style.BALANCED,
    val thinking: Thinking = Thinking.HIGH,
    val grounding: Boolean = true,
    val codeExec: Boolean = false,
    val indus: Boolean = false,
    val personal: Boolean = false,
)

/** Chats seeded into a fresh state. */
fun defaultChats(): List<Chat> {
    val now = System.currentTimeMillis()
    return listOf(
        Chat(
            id = newId(),
            title = "Photosynthesis revision",
            mode = Mode.STUDY,
            ts = now - (Math.random() * 9000000).toLong(),
            messages = listOf(
                Message.User(newId(), "Explain photosynthesis like I have an exam tomorrow", emptyList(), now),
                Message.Ai(
                    id = newId(),
                    mode = Mode.STUDY,
                    model = "gemini-4-hydrogen",
                    blocks = listOf(
                        Block.P("Photosynthesis is how green plants turn light, water and carbon dioxide into glucose and oxygen."),
                        Block.Callout("Study Mode", "Say it in one sentence first, then build the mechanism — that order is what gets marks."),
                    ),
                    done = true,
                    ts = now,
                ),
            ),
        ),
        Chat(
            id = newId(),
            title = "Hybrid vs EV in India",
            mode = Mode.THINKING,
            ts = now - (Math.random() * 9000000).toLong(),
            messages = listOf(
                Message.User(newId(), "Should I buy a hybrid or an EV in India?", emptyList(), now),
                Message.Ai(
                    id = newId(),
                    mode = Mode.THINKING,
                    model = "gemini-4-hydrogen",
                    blocks = listOf(
                        Block.P("Short answer: the deciding factor is how reversible the purchase is, not which car looks better on paper."),
                        Block.Table(
                            listOf("Option", "Strength", "Weakness"),
                            listOf(
                                listOf("Hybrid", "No charging dependency", "Higher running cost"),
                                listOf("EV", "Low running cost", "Charging + resale uncertainty"),
                            ),
                        ),
                    ),
                    done = true,
                    ts = now,
                ),
            ),
        ),
    )
}

/** JSON codec so that the app can persist chats and settings on the device. */
object StateCodec {

    private const val VERSION = 1

    fun encode(state: AppState): String {
        val root = JSONObject()
        root.put("version", VERSION)
        root.put("theme", state.theme.name)
        root.put("lang", state.lang.name)
        root.put("mode", state.mode.name)
        if (state.activeId != null) root.put("activeId", state.activeId)
        root.put("model", state.model)
        root.put("compare", state.compare)
        root.put("compareB", state.compareB)
        if (state.gem != null) root.put("gem", state.gem)
        root.put("style", state.style.name)
        root.put("thinking", state.thinking.name)
        root.put("grounding", state.grounding)
        root.put("codeExec", state.codeExec)
        root.put("indus", state.indus)
        root.put("personal", state.personal)
        val chats = JSONArray()
        for (chat in state.chats) chats.put(encodeChat(chat))
        root.put("chats", chats)
        val gems = JSONArray()
        for (gem in state.gems) gems.put(encodeGem(gem))
        root.put("gems", gems)
        return root.toString()
    }

    fun decode(text: String): AppState? {
        return try {
            val root = JSONObject(text)
            val lang = enumOrDefault(root.optString("lang"), Language.ENGLISH)
            val theme = enumOrDefault(root.optString("theme"), ThemeMode.DARK)
            val mode = enumOrDefault(root.optString("mode"), Mode.AUTO)
            val style = enumOrDefault(root.optString("style"), Style.BALANCED)
            val thinking = enumOrDefault(root.optString("thinking"), Thinking.HIGH)
            val gems = mutableListOf<Gem>()
            root.optJSONArray("gems")?.let { array ->
                for (i in 0 until array.length()) gems.add(decodeGem(array.getJSONObject(i)))
            }
            if (gems.isEmpty()) gems.addAll(defaultGems())
            val chats = mutableListOf<Chat>()
            root.optJSONArray("chats")?.let { array ->
                for (i in 0 until array.length()) chats.add(decodeChat(array.getJSONObject(i)))
            }
            AppState(
                theme = theme,
                lang = lang,
                mode = mode,
                chats = chats,
                activeId = root.optString("activeId").takeIf { it.isNotEmpty() },
                model = root.optString("model").takeIf { it.isNotEmpty() } ?: "gemini-4-hydrogen",
                compare = root.optBoolean("compare", false),
                compareB = root.optString("compareB").takeIf { it.isNotEmpty() } ?: "deepseek-v4-pro",
                gem = root.optString("gem").takeIf { it.isNotEmpty() },
                gems = gems,
                style = style,
                thinking = thinking,
                grounding = root.optBoolean("grounding", true),
                codeExec = root.optBoolean("codeExec", false),
                indus = root.optBoolean("indus", false),
                personal = root.optBoolean("personal", false),
            )
        } catch (e: Exception) {
            null
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String, default: T): T {
        return enumValues<T>().firstOrNull { it.name == name } ?: default
    }

    private fun encodeChat(chat: Chat): JSONObject {
        val o = JSONObject()
        o.put("id", chat.id)
        if (chat.title != null) o.put("title", chat.title)
        o.put("mode", chat.mode.name)
        o.put("ts", chat.ts)
        val messages = JSONArray()
        for (message in chat.messages) messages.put(encodeMessage(message))
        o.put("messages", messages)
        return o
    }

    private fun decodeChat(o: JSONObject): Chat {
        val messages = mutableListOf<Message>()
        o.optJSONArray("messages")?.let { array ->
            for (i in 0 until array.length()) messages.add(decodeMessage(array.getJSONObject(i)))
        }
        return Chat(
            id = o.getString("id"),
            title = if (o.has("title")) o.getString("title") else null,
            mode = enumOrDefault(o.optString("mode"), Mode.AUTO),
            ts = o.optLong("ts", 0L),
            messages = messages,
        )
    }

    private fun encodeMessage(message: Message): JSONObject {
        val o = JSONObject()
        o.put("id", message.id)
        o.put("ts", message.ts)
        when (message) {
            is Message.User -> {
                o.put("role", "user")
                o.put("text", message.text)
                val files = JSONArray()
                for (file in message.files) {
                    val f = JSONObject()
                    f.put("name", file.name)
                    f.put("isImg", file.isImg)
                    f.put("url", file.url)
                    files.put(f)
                }
                o.put("files", files)
            }
            is Message.Ai -> {
                o.put("role", "ai")
                o.put("mode", message.mode.name)
                o.put("model", message.model)
                if (message.gem != null) o.put("gem", message.gem)
                o.put("indus", message.indus)
                if (message.autoMode != null) o.put("autoMode", message.autoMode)
                val blocks = JSONArray()
                for (block in message.blocks) blocks.put(encodeBlock(block))
                o.put("blocks", blocks)
            }
        }
        return o
    }

    private fun decodeMessage(o: JSONObject): Message {
        val id = o.getString("id")
        val ts = o.optLong("ts", 0L)
        return if (o.optString("role") == "ai") {
            val blocks = mutableListOf<Block>()
            o.optJSONArray("blocks")?.let { array ->
                for (i in 0 until array.length()) blocks.add(decodeBlock(array.getJSONObject(i)))
            }
            Message.Ai(
                id = id,
                mode = enumOrDefault(o.optString("mode"), Mode.AUTO),
                model = o.optString("model"),
                gem = o.optString("gem").takeIf { it.isNotEmpty() },
                indus = o.optBoolean("indus", false),
                blocks = blocks,
                done = true,
                autoMode = o.optString("autoMode").takeIf { it.isNotEmpty() },
                ts = ts,
            )
        } else {
            val files = mutableListOf<Attachment>()
            o.optJSONArray("files")?.let { array ->
                for (i in 0 until array.length()) {
                    val f = array.getJSONObject(i)
                    files.add(Attachment(f.getString("name"), f.optBoolean("isImg", false), f.optString("url")))
                }
            }
            Message.User(id, o.optString("text"), files, ts)
        }
    }

    private fun encodeBlock(block: Block): JSONObject {
        val o = JSONObject()
        when (block) {
            is Block.H -> {
                o.put("type", "h")
                o.put("text", block.text)
            }
            is Block.P -> {
                o.put("type", "p")
                o.put("text", block.text)
            }
            is Block.Ul -> {
                o.put("type", "ul")
                o.put("items", JSONArray(block.items))
            }
            is Block.Ol -> {
                o.put("type", "ol")
                o.put("items", JSONArray(block.items))
            }
            is Block.Steps -> {
                o.put("type", "steps")
                val items = JSONArray()
                for (step in block.items) {
                    val s = JSONObject()
                    s.put("t", step.t)
                    s.put("b", step.b)
                    items.put(s)
                }
                o.put("items", items)
            }
            is Block.Code -> {
                o.put("type", "code")
                o.put("lang", block.lang)
                o.put("src", block.src)
            }
            is Block.Image -> {
                o.put("type", "image")
                o.put("src", block.src)
                o.put("caption", block.caption)
            }
            is Block.Video -> {
                o.put("type", "video")
                o.put("frames", JSONArray(block.frames))
                o.put("meta", block.meta)
            }
            is Block.Audio -> {
                o.put("type", "audio")
                o.put("seed", block.seed)
                o.put("meta", block.meta)
            }
            is Block.Table -> {
                o.put("type", "table")
                o.put("head", JSONArray(block.head))
                val rows = JSONArray()
                for (row in block.rows) rows.put(JSONArray(row))
                o.put("rows", rows)
            }
            is Block.Callout -> {
                o.put("type", "callout")
                o.put("title", block.title)
                o.put("text", block.text)
            }
            is Block.Sources -> {
                o.put("type", "sources")
                val items = JSONArray()
                for (source in block.items) {
                    val s = JSONObject()
                    s.put("n", source.n)
                    s.put("title", source.title)
                    s.put("meta", source.meta)
                    items.put(s)
                }
                o.put("items", items)
            }
            is Block.Reason -> {
                o.put("type", "reason")
                o.put("ms", block.ms)
                o.put("items", JSONArray(block.items))
            }
            is Block.Chips -> {
                o.put("type", "chips")
                o.put("items", JSONArray(block.items))
            }
        }
        return o
    }

    private fun decodeBlock(o: JSONObject): Block = when (o.optString("type")) {
        "h" -> Block.H(o.optString("text"))
        "p" -> Block.P(o.optString("text"))
        "ul" -> Block.Ul(stringList(o.optJSONArray("items")))
        "ol" -> Block.Ol(stringList(o.optJSONArray("items")))
        "steps" -> {
            val steps = mutableListOf<Step>()
            o.optJSONArray("items")?.let { array ->
                for (i in 0 until array.length()) {
                    val s = array.getJSONObject(i)
                    steps.add(Step(s.optString("t"), s.optString("b")))
                }
            }
            Block.Steps(steps)
        }
        "code" -> Block.Code(o.optString("lang"), o.optString("src"))
        "image" -> Block.Image(o.optString("src"), o.optString("caption"))
        "video" -> Block.Video(stringList(o.optJSONArray("frames")), o.optString("meta"))
        "audio" -> Block.Audio(o.optInt("seed", 0), o.optString("meta"))
        "table" -> {
            val head = stringList(o.optJSONArray("head"))
            val rows = mutableListOf<List<String>>()
            o.optJSONArray("rows")?.let { array ->
                for (i in 0 until array.length()) rows.add(stringList(array.getJSONArray(i)))
            }
            Block.Table(head, rows)
        }
        "callout" -> Block.Callout(o.optString("title"), o.optString("text"))
        "sources" -> {
            val sources = mutableListOf<Source>()
            o.optJSONArray("items")?.let { array ->
                for (i in 0 until array.length()) {
                    val s = array.getJSONObject(i)
                    sources.add(Source(s.optInt("n"), s.optString("title"), s.optString("meta")))
                }
            }
            Block.Sources(sources)
        }
        "reason" -> Block.Reason(o.optString("ms"), stringList(o.optJSONArray("items")))
        "chips" -> Block.Chips(stringList(o.optJSONArray("items")))
        else -> Block.P("")
    }

    private fun stringList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        val list = mutableListOf<String>()
        for (i in 0 until array.length()) list.add(array.getString(i))
        return list
    }

    private fun encodeGem(gem: Gem): JSONObject {
        val o = JSONObject()
        o.put("id", gem.id)
        o.put("name", gem.name)
        o.put("emoji", gem.emoji)
        o.put("instructions", gem.instructions)
        return o
    }

    private fun decodeGem(o: JSONObject): Gem = Gem(
        id = o.optString("id").takeIf { it.isNotEmpty() } ?: newId(),
        name = o.optString("name"),
        emoji = o.optString("emoji"),
        instructions = o.optString("instructions"),
    )
}

/** Stores the whole prototype state in a single preferences entry. */
class StateStore(context: Context) {

    private val preferences = context.getSharedPreferences("nijatva-state", Context.MODE_PRIVATE)

    fun hasSavedState(): Boolean = preferences.contains("app-state")

    fun load(): AppState? {
        val raw = preferences.getString("app-state", null) ?: return null
        return StateCodec.decode(raw)
    }

    fun save(state: AppState) {
        preferences.edit().putString("app-state", StateCodec.encode(state)).apply()
    }
}

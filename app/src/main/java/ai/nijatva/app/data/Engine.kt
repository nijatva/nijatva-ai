package ai.nijatva.app.data

import kotlinx.coroutines.delay

/**
 * One request for an answer.  The same request feeds the demo backend and the
 * optional Indus AI API backend.
 */
data class ReplyRequest(
    val prompt: String,
    val mode: Mode,
    val language: Language,
    val model: ModelInfo,
    val files: List<Attachment> = emptyList(),
    val gem: Gem? = null,
    val style: Style = Style.BALANCED,
    val thinking: Thinking = Thinking.HIGH,
    val grounding: Boolean = true,
    val codeExec: Boolean = false,
    val personal: Boolean = false,
    val useIndusApi: Boolean = false,
    val directBlocks: List<Block>? = null,
) {
    val isDirect: Boolean get() = directBlocks != null
}

private val researchWords = Regex(
    "research|sources?|citations?|cite|latest|literature|evidence|survey|report on|data on|compare studies|market|state of",
)

private val thinkingWords = Regex(
    "should i|which is better|vs\\.?|versus|trade-?offs?|decide|decision|best option|pros and cons|worth it|is it better|strategy|plan for|why did|why is it",
)

/** Resolves an automatic mode from the text of the question. */
fun detectMode(prompt: String): Mode {
    val s = prompt.lowercase()
    if (researchWords.containsMatchIn(s)) return Mode.RESEARCH
    if (thinkingWords.containsMatchIn(s)) return Mode.THINKING
    return Mode.STUDY
}

/** A concrete mode is used as is; [Mode.AUTO] is detected from the question. */
fun resolveMode(mode: Mode, prompt: String): Mode = if (mode == Mode.AUTO) detectMode(prompt) else mode

/** Short, readable form of a long question, as used for the demo answers. */
fun cleanTopic(prompt: String): String {
    var s = prompt.replace(Regex("[?!.।]+\\s*$"), "")
    s = s.replaceFirst(Regex("^(please\\s+)?(can you\\s+|could you\\s+|kindly\\s+)?"), "")
    s = s.replaceFirst(Regex("^(deep research[:\\s]+|research[:\\s]+|study[:\\s]+)"), "")
    s = s.replaceFirst(
        Regex(
            "^(what is|what are|explain|describe|tell me about|how does|how do i|how to|why does|why do|define|solve|derive|prove|summarise|summarize|compare)\\s+",
        ),
        "",
    )
    if (s.length > 58) {
        var short = s.substring(0, 58)
        short = short.replaceFirst(Regex("\\s+\\S*$"), "")
        return "$short…"
    }
    return if (s.isEmpty()) prompt.take(48) else s
}

/**
 * A pluggable source of answers.
 *
 * [DemoAnswerSource] is the built-in offline demo.  [IndusApiAnswerSource]
 * is the API integration point: replace the request body / response parsing in
 * [IndusApiClient] with the real Indus AI API and the rest of the app keeps
 * working unchanged.
 */
interface AnswerSource {
    suspend fun answer(request: ReplyRequest): List<Block>
}

/** Builds the demo answer in the request's language. */
class DemoAnswerSource(private val content: Content) : AnswerSource {

    override suspend fun answer(request: ReplyRequest): List<Block> {
        val mode = resolveMode(request.mode, request.prompt)
        val topic = cleanTopic(request.prompt)

        var blocks: List<Block> = when (mode) {
            Mode.STUDY -> content.study(topic)
            Mode.RESEARCH -> content.research(topic)
            Mode.THINKING -> content.thinking(topic)
            Mode.AUTO -> content.study(topic)
        }

        if (request.personal) {
            blocks = listOf(content.personalisedNote()) + blocks
        }

        if (request.model.caps.reasoning && mode != Mode.THINKING) {
            val ms = when (request.thinking) {
                Thinking.HIGH -> "4.1s"
                Thinking.LOW -> "1.1s"
                Thinking.MEDIUM -> "2.4s"
            }
            blocks = listOf(content.reasoningTrace(ms, request.model.name)) + blocks
        }

        if (mode == Mode.RESEARCH && request.grounding) {
            blocks = blocks.toMutableList().also { it.add(1, content.groundingNote()) }
        }

        if (request.codeExec) {
            blocks = blocks + content.codeExecutionBlocks()
        }

        return styleFilter(blocks, request.style, content)
    }
}

/** Sends the question to the configured Indus AI endpoint. */
class IndusApiAnswerSource(private val config: IndusApiConfig) : AnswerSource {

    override suspend fun answer(request: ReplyRequest): List<Block> {
        val text = IndusApiClient(config).complete(request)
        val blocks = MarkdownBlocks.parse(text)
        if (blocks.isEmpty()) throw IndusApiException("The answer came back empty.")
        return blocks
    }
}

/**
 * Streams the answer block by block, and shows the Deep Research progress rows
 * before the answer, as the browser prototype did.
 */
class ReplyEngine(
    private val request: ReplyRequest,
    private val apiConfig: IndusApiConfig = IndusApiConfig(),
) {
    private val content: Content = contentFor(request.language)
    private val demo: AnswerSource = DemoAnswerSource(content)
    private val api: AnswerSource = IndusApiAnswerSource(apiConfig)

    /** Concrete mode that will be used; an AUTO request is detected from the text. */
    val mode: Mode = resolveMode(request.mode, request.prompt)

    /** Whether the request only asked for an automatic mode. */
    val autoMode: Boolean = request.mode == Mode.AUTO

    suspend fun stream(
        onProgress: (List<ProgressStep>) -> Unit,
        onBlock: (Block) -> Unit,
    ) {
        if (request.isDirect) {
            emitBlocks(request.directBlocks.orEmpty(), onBlock)
            return
        }

        if (mode == Mode.RESEARCH) {
            showProgress(onProgress)
        } else {
            delay(420)
        }

        val blocks = answerBlocks()
        emitBlocks(blocks, onBlock)
    }

    /** The answer of the selected backend. */
    private suspend fun answerBlocks(): List<Block> {
        if (request.model.caps.image) return withFileNotes(content.imageAnswer(request.prompt))

        var blocks = demo.answer(request)

        if (request.useIndusApi) {
            blocks = if (!apiConfig.isConfigured) {
                listOf(content.apiNotConfiguredNote()) + blocks
            } else {
                try {
                    api.answer(request)
                } catch (e: Exception) {
                    listOf(content.apiFailureNote(e.message ?: "Unknown error.")) + blocks
                }
            }
        }

        return withFileNotes(blocks)
    }

    private fun withFileNotes(blocks: List<Block>): List<Block> {
        return if (!request.model.caps.vision && request.files.any { it.isImg }) {
            listOf(content.textOnlyNote(request.model.name)) + blocks
        } else {
            blocks
        }
    }

    private suspend fun showProgress(onProgress: (List<ProgressStep>) -> Unit) {
        val steps = content.progressSteps()
        val visible = mutableListOf<ProgressStep>()
        for (step in steps) {
            visible.add(ProgressStep(step, false))
            onProgress(visible.toList())
            delay(420)
            visible[visible.lastIndex] = visible[visible.lastIndex].copy(done = true)
            onProgress(visible.toList())
            if (step != steps.last()) delay(160)
        }
        delay(260)
        onProgress(emptyList())
    }

    private suspend fun emitBlocks(blocks: List<Block>, onBlock: (Block) -> Unit) {
        for (block in blocks) {
            onBlock(block)
            delay(if (block is Block.Table || block is Block.Sources) 480 else 300)
        }
    }
}

/** Keeps a concise answer short and a detailed answer longer. */
private fun styleFilter(blocks: List<Block>, style: Style, content: Content): List<Block> = when (style) {
    Style.CONCISE -> {
        val kept = mutableListOf<Block>()
        var paragraphs = 0
        var stepsUsed = false
        var tableUsed = false
        for (block in blocks) {
            when (block) {
                is Block.H -> if (paragraphs < 3) {
                    kept.add(block)
                    paragraphs++
                }
                is Block.P -> if (paragraphs < 3) {
                    kept.add(block)
                    paragraphs++
                }
                is Block.Ul -> if (paragraphs < 3) {
                    kept.add(block)
                    paragraphs++
                }
                is Block.Ol -> if (paragraphs < 3) {
                    kept.add(block)
                    paragraphs++
                }
                is Block.Steps -> if (!stepsUsed) {
                    kept.add(Block.Steps(block.items.take(3)))
                    stepsUsed = true
                }
                is Block.Table -> if (!tableUsed) {
                    kept.add(Block.Table(block.head, block.rows.take(3)))
                    tableUsed = true
                }
                is Block.Callout -> kept.add(block)
                is Block.Chips -> kept.add(block)
                is Block.Sources -> kept.add(block)
                is Block.Code -> Unit
                is Block.Image -> Unit
                is Block.Video -> Unit
                is Block.Audio -> Unit
                is Block.Reason -> Unit
            }
        }
        kept
    }
    Style.DETAILED -> blocks + content.detailedNote()
    Style.BALANCED -> blocks
}

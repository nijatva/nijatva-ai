package ai.nijatva.app.data

/**
 * Text of the generated answers.  Two implementations, [ContentEn] and
 * [ContentHi], keep the demo engine language aware.
 */
interface Content {
    val language: Language

    /** Study mode answer. */
    fun study(topic: String): List<Block>

    /** Deep Research answer. */
    fun research(topic: String): List<Block>

    /** Thinking mode answer. */
    fun thinking(topic: String): List<Block>

    /** Progress rows shown while a Deep Research answer is generated. */
    fun progressSteps(): List<String>

    /** Note prepended when Personal Intelligence is on. */
    fun personalisedNote(): Block

    /** Reasoning trace prepended for reasoning models. */
    fun reasoningTrace(ms: String, modelName: String): Block

    /** Note inserted into a Deep Research answer when grounding is on. */
    fun groundingNote(): Block

    /** Code and output appended when Code execution is on. */
    fun codeExecutionBlocks(): List<Block>

    /** Note appended for the Detailed response style. */
    fun detailedNote(): Block

    /** Warning that the selected model cannot read images. */
    fun textOnlyNote(modelName: String): Block

    /** Note shown when the Indus API endpoint is not configured. */
    fun apiNotConfiguredNote(): Block

    /** Note shown when the configured Indus API endpoint fails. */
    fun apiFailureNote(message: String): Block

    /** Image generation answer. */
    fun imageAnswer(prompt: String): List<Block>

    /** Video storyboard answer. */
    fun videoAnswer(prompt: String): List<Block>

    /** Music sketch answer. */
    fun musicAnswer(prompt: String): List<Block>

    /** Guided Learning answer. */
    fun guidedAnswer(topic: String): List<Block>

    /** Avatar answer. */
    fun avatarAnswer(): List<Block>
}

fun contentFor(language: Language): Content = if (language == Language.HINDI) ContentHi else ContentEn

/** Small deterministic hash used by the demo generators. */
fun hashString(s: String): Int {
    var h = 0x811C9DC5.toInt()
    for (ch in s) {
        h = h xor ch.code
        h *= 16777619
    }
    return h
}

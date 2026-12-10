package ai.nijatva.app.data

/**
 * Catalogue of the models the prototype offers.
 *
 * The entries are the sample data of the browser prototype.  They are not
 * live provider data, so wire real provider metadata in here before shipping.
 */
object ModelCatalogue {

    const val DEFAULT_MODEL: String = "gemini-4-hydrogen"

    val groups: List<String> = listOf("Google Gemini", "DeepSeek", "Open weights", "On-device", "Forks & fine-tunes")

    val models: List<ModelInfo> = listOf(
        // ---- Google Gemini ----
        ModelInfo(
            "gemini-4-hydrogen", "Gemini 4 Hydrogen", "Google", "Google Gemini", "1M", "$1.50 / $7.50", "Proprietary",
            "Default workhorse: fast coding, agentic workflows, multimodal knowledge work.",
            listOf("Vision", "Tools", "1M ctx", "Fast"),
            ModelCaps(vision = true, fast = true),
        ),
        ModelInfo(
            "gemini-4-neon", "Gemini 4 Neon", "Google", "Google Gemini", "1M", "$3 / $15", "Proprietary",
            "Highest thinking range (low → xhigh). Best for hard, multi-step problems.",
            listOf("Reasoning", "Vision", "1M ctx", "xhigh"),
            ModelCaps(vision = true, reasoning = true),
        ),
        ModelInfo(
            "gemini-4-carbon", "Gemini 4 Carbon", "Google", "Google Gemini", "1M", "$4 / $20", "Proprietary",
            "Frontier model for deep work across coding, finance, legal, cybersecurity and science.",
            listOf("Frontier", "Reasoning", "Vision", "1M ctx"),
            ModelCaps(vision = true, reasoning = true),
        ),
        ModelInfo(
            "gemini-4-argon", "Gemini 4 Argon", "Google", "Google Gemini", "1M", "—", "Proprietary",
            "Reasoning-first model with adaptive thinking for agentic and coding work.",
            listOf("Reasoning", "Vision", "1M ctx"),
            ModelCaps(vision = true, reasoning = true),
        ),
        ModelInfo(
            "gemini-3.8-flash", "Gemini 3.8 Flash", "Google", "Google Gemini", "1M", "—", "Proprietary",
            "Workhorse Flash for long-horizon coding and autonomous agents.",
            listOf("Vision", "Fast", "1M ctx"),
            ModelCaps(vision = true, fast = true),
        ),
        ModelInfo(
            "gemini-3.5-flash-lite", "Gemini 3.5 Flash-Lite", "Google", "Google Gemini", "1M", "$0.30 / $2.50", "Proprietary",
            "Cheapest and fastest: routing, subagents, high-volume extraction.",
            listOf("Cheap", "Fastest", "1M ctx"),
            ModelCaps(vision = true, fast = true),
        ),
        ModelInfo(
            "gemini-4-live", "Gemini 4 Live", "Google", "Google Gemini", "Voice", "—", "Proprietary",
            "Real-time voice agents and live speech translation.",
            listOf("Audio", "Live"),
            ModelCaps(audio = true, fast = true),
        ),
        ModelInfo(
            "gemini-nano-banana-3", "Gemini Nano Banana 3", "Google", "Google Gemini", "Image", "—", "Proprietary",
            "Image generation and multi-turn editing: alpha, layers, up to 8K.",
            listOf("Image gen", "Editing"),
            ModelCaps(vision = true, image = true),
        ),
        ModelInfo(
            "gemini-omni-1.2-flash", "Gemini Omni 1.2 Flash", "Google", "Google Gemini", "Video", "—", "Proprietary",
            "Video generation and editing up to 4K with synchronised audio.",
            listOf("Video", "Multimodal"),
            ModelCaps(vision = true, video = true, audio = true, fast = true),
        ),
        ModelInfo(
            "gemini-3.5-transcribe", "Gemini 3.5 Transcribe", "Google", "Google Gemini", "Audio", "—", "Proprietary",
            "Diarised speech-to-text for meetings, calls and voice notes.",
            listOf("Audio", "Transcribe"),
            ModelCaps(audio = true, fast = true),
        ),

        // ---- DeepSeek ----
        ModelInfo(
            "deepseek-flash", "DeepSeek V4.1 Flash", "DeepSeek", "DeepSeek", "1M", "$0.15 / $0.60", "MIT · open weights",
            "Cheapest strong workhorse: native image input, 384K output, tool calls.",
            listOf("Open weights", "Vision", "Tools", "Cheap"),
            ModelCaps(vision = true, open = true, fast = true),
        ),
        ModelInfo(
            "deepseek-v4-pro", "DeepSeek V4 Pro", "DeepSeek", "DeepSeek", "1M", "$0.66 / $1.98", "MIT · open weights",
            "Text-only larger model for the hardest reasoning and long coding.",
            listOf("Open weights", "Reasoning", "Text only"),
            ModelCaps(reasoning = true, open = true),
        ),
        ModelInfo(
            "deepseek-r2", "DeepSeek R2", "DeepSeek", "DeepSeek", "1M", "not published", "Open weights",
            "Reasoning model released Nov 2026; DeepSeek reports ~23% better accuracy than V3.",
            listOf("Reasoning", "Open weights", "New"),
            ModelCaps(reasoning = true, open = true),
        ),

        // ---- Open weights ----
        ModelInfo(
            "kimi-k3.1-pro", "Kimi K3.1 Pro", "Moonshot AI", "Open weights", "1M", "$2 / $10", "Kimi licence (MIT-based)",
            "2.8T MoE, 104B active. Top-ranked downloadable model; needs a multi-GPU cluster.",
            listOf("Top open", "Vision", "Heavy"),
            ModelCaps(vision = true, reasoning = true, open = true),
        ),
        ModelInfo(
            "qwen4-35b-a3b", "Qwen4 35B-A3B", "Alibaba", "Open weights", "1M", "$0.06 / $0.36", "Apache 2.0",
            "35B total / 3B active — the single-GPU class leader, cheapest tokens here.",
            listOf("Open weights", "Apache", "Small", "Cheap"),
            ModelCaps(open = true, fast = true),
        ),
        ModelInfo(
            "qwen3.8-27b", "Qwen 3.8 27B", "Alibaba", "Open weights", "262K", "self-host", "Apache 2.0",
            "Small model that still reads images and video. Good Hindi and Indic coverage.",
            listOf("Open weights", "Vision", "Indic"),
            ModelCaps(vision = true, open = true, fast = true),
        ),
        ModelInfo(
            "glm-5.3", "GLM-5.3", "Z.ai", "Open weights", "1M", "$1.40 / $4.40", "GLM licence (MIT-style)",
            "Long-horizon agents, text only. Security review for the largest hosting businesses.",
            listOf("Open weights", "Agents", "Text only"),
            ModelCaps(reasoning = true, open = true),
        ),
        ModelInfo(
            "minimax-m3", "MiniMax M3", "MiniMax", "Open weights", "1M", "$0.30 / $1.20", "MiniMax Community",
            "Long inputs at a low token price; community licence with attribution.",
            listOf("Open weights", "Long input"),
            ModelCaps(open = true, fast = true),
        ),
        ModelInfo(
            "llama-4-scout", "Llama 4 Scout", "Meta", "Open weights", "10M", "self-host", "Llama 4 Community",
            "Largest context window in this list — whole codebases or books in one prompt.",
            listOf("Open weights", "10M ctx"),
            ModelCaps(vision = true, open = true),
        ),
        ModelInfo(
            "mistral-large-4", "Mistral Large 4", "Mistral", "Open weights", "—", "self-host", "Mistral licence",
            "European open-weight family; separate agreement for some hosted businesses.",
            listOf("Open weights"),
            ModelCaps(open = true),
        ),
        ModelInfo(
            "gemma-4", "Gemma 4", "Google", "Open weights", "—", "self-host", "Apache 2.0",
            "Google's open model family — small enough to fine-tune, free to ship.",
            listOf("Open weights", "Apache", "Small"),
            ModelCaps(vision = true, open = true, fast = true),
        ),
        ModelInfo(
            "gpt-oss-120b", "gpt-oss 120B", "OpenAI", "Open weights", "—", "self-host", "Apache 2.0",
            "OpenAI's open-weight release; single-GPU class for self-hosting.",
            listOf("Open weights", "Apache"),
            ModelCaps(reasoning = true, open = true),
        ),
        ModelInfo(
            "amazon-ergo", "Amazon Ergo", "Amazon", "Open weights", "1M", "$1 / $3", "Ergo Open-Weights",
            "Strongest US-origin open weights for coding and agents; 128K output.",
            listOf("Open weights", "Agents"),
            ModelCaps(reasoning = true, open = true),
        ),
        ModelInfo(
            "olmo", "OLMo", "Allen AI", "Open weights", "—", "self-host", "Fully open source",
            "Weights, training code and data all public — the one you can actually reproduce.",
            listOf("Fully open", "Research"),
            ModelCaps(open = true, fast = true),
        ),

        // ---- On-device ----
        ModelInfo(
            "gemma-4-e4b", "Gemma 4 E4B", "On-device", "On-device", "local", "free", "Apache 2.0",
            "Runs inside the app on the phone. No request leaves the device.",
            listOf("On-device", "Private", "Offline"),
            ModelCaps(open = true, fast = true, local = true),
        ),
        ModelInfo(
            "qwen3.8-4b", "Qwen 3.8 4B", "On-device", "On-device", "local", "free", "Apache 2.0",
            "Phone-sized model with the best Hindi/Indic output in this list.",
            listOf("On-device", "Indic", "Offline"),
            ModelCaps(open = true, fast = true, local = true),
        ),

        // ---- Forks & fine-tunes ----
        ModelInfo(
            "r2-distill-qwen", "DeepSeek R2 · community distill", "Community", "Forks & fine-tunes", "128K", "self-host", "MIT",
            "Sample fork entry: R2 reasoning distilled into a small Qwen base for laptops.",
            listOf("Fork", "Self-host", "Reasoning"),
            ModelCaps(reasoning = true, open = true, fast = true),
        ),
        ModelInfo(
            "llama4-indic", "Llama 4 · Indic fine-tune", "Community", "Forks & fine-tunes", "128K", "self-host", "Llama 4 Community",
            "Sample fork: Hindi, Marathi and Tamil tuning for local use.",
            listOf("Fork", "Indic"),
            ModelCaps(open = true, fast = true),
        ),
        ModelInfo(
            "gemma-ocr", "Gemma 4 · OCR fine-tune", "Community", "Forks & fine-tunes", "32K", "self-host", "Apache 2.0",
            "Sample fork for scanned documents, invoices and handwritten pages.",
            listOf("Fork", "Vision", "Documents"),
            ModelCaps(vision = true, open = true, fast = true),
        ),
    )

    fun byId(id: String): ModelInfo = models.firstOrNull { it.id == id } ?: models.first()

    fun defaultModel(): ModelInfo = byId(DEFAULT_MODEL)
}

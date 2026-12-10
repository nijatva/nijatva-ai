package ai.nijatva.app.data

/** English demo answers. */
object ContentEn : Content {

    override val language: Language = Language.ENGLISH

    override fun study(topic: String): List<Block> = listOf(
        Block.Callout(
            "Study Mode",
            "Let's build \u201c$topic\u201d from the ground up — the idea first, then a worked example, then a quick self-check.",
        ),
        Block.H("The core idea"),
        Block.P(
            "**$topic** is easiest to hold on to when you split it into three questions: what it is, how it works, " +
                "and where it is used. Answer those three and most of the topic follows.",
        ),
        Block.Steps(
            listOf(
                Step("Name it plainly", "Say $topic in one sentence with no jargon. If you can't, the definition is still fuzzy."),
                Step(
                    "Find the mechanism",
                    "Ask \u201cwhat causes what?\u201d. Write the cause \u2192 effect chain in order — this is the part examiners test.",
                ),
                Step("Anchor with an example", "Keep one everyday example and one textbook example. Two anchors make recall much easier."),
                Step("Mark the limits", "Note where the usual rule stops working. That is where marks are usually lost."),
            ),
        ),
        Block.H("Worked example"),
        Block.P("Take one simple case of $topic and run the same chain. Do it slowly once, out loud, then once from memory."),
        Block.Code(
            "method",
            "1. Write down what is given\n" +
                "2. State the rule or definition that applies\n" +
                "3. Substitute and simplify — one line per step\n" +
                "4. Sanity-check the units and the size of the answer\n" +
                "5. Write the conclusion as a full sentence",
        ),
        Block.H("Quick self-check"),
        Block.Table(
            listOf("Layer", "What to remember", "Check yourself"),
            listOf(
                listOf("Definition", "One clean sentence, no jargon", "Can you say it in 10 seconds?"),
                listOf("Mechanism", "Cause \u2192 effect, in order", "Can you draw it as three arrows?"),
                listOf("Application", "One everyday + one textbook example", "Can you invent a new example?"),
                listOf("Limits", "When the rule breaks", "Can you name one exception?"),
            ),
        ),
        Block.Callout("Common mistake", "Memorising the definition and skipping the mechanism. Most of the marks sit in the mechanism and the example."),
        Block.Chips(listOf("Quiz me on this", "Explain it more simply", "Give me 3 practice questions")),
    )

    override fun research(topic: String): List<Block> = listOf(
        Block.P(
            "**Research brief — $topic.** This is a simulated report running in the prototype; " +
                "the sources below are demo placeholders for live search results.",
        ),
        Block.H("What the sources agree on"),
        Block.Ul(
            listOf(
                "The core claim about $topic is repeated across independent sources, so confidence in the direction is high [1][3].",
                "The effect is larger in the conditions the studies actually measured, and smaller outside them [2].",
                "Sample size, not the publisher, is what separates the strong papers from the weak ones here [4].",
            ),
        ),
        Block.H("Where they differ"),
        Block.Table(
            listOf("Point", "Source A [1]", "Source B [2]", "How I read it"),
            listOf(
                listOf("Size of the effect", "Large", "Modest", "Depends on how the outcome was measured"),
                listOf("Time horizon", "Short term", "2–5 years", "No long-run evidence yet — treat as open"),
                listOf("Mechanism", "Explained", "Not addressed", "Plausible, not yet demonstrated"),
            ),
        ),
        Block.Callout(
            "Confidence: medium-high",
            "Three of four sources point the same way. The disagreement is about magnitude, not direction — " +
                "worth saying out loud rather than averaging away.",
        ),
        Block.H("Gaps and next steps"),
        Block.Ol(
            listOf(
                "No long-run or India-specific data in this set — that is the biggest hole.",
                "Two sources may share a dataset; check before counting them as independent.",
                "Next step: pull primary data for the last 24 months before making a decision.",
            ),
        ),
        Block.H("Sources (demo data)"),
        Block.Sources(
            listOf(
                Source(1, "Overview of $topic — a literature review", "Demo source · Academic journal, 2024"),
                Source(2, "Applied study of $topic: methods and limits", "Demo source · Research institute report, 2023"),
                Source(3, "Practitioner survey on $topic", "Demo source · Industry survey, 2025"),
                Source(4, "Replication notes and critical response", "Demo source · Working paper, 2024"),
            ),
        ),
        Block.Chips(listOf("Go deeper on the disagreement", "Find India-specific data", "Turn this into a one-page memo")),
    )

    override fun thinking(topic: String): List<Block> = listOf(
        Block.Reason(
            "2.6s",
            listOf(
                "Restated the question as a decision about $topic, not a definition request.",
                "Listed the constraints that actually bind: time, cost, reversibility.",
                "Compared three plausible options against those constraints.",
                "Looked for the case that would break the leading option — it survives, but only narrowly.",
            ),
        ),
        Block.P(
            "**Short answer:** on \u201c$topic\u201d, the deciding factor is usually how reversible the choice is — " +
                "not which option looks best on paper.",
        ),
        Block.Steps(
            listOf(
                Step("Separate the question", "Split \u201cwhat should I do?\u201d into \u201cwhat do I need?\u201d and \u201cwhat can I undo?\u201d."),
                Step("Weight the downside", "A small chance of an unrecoverable loss outweighs a large chance of a modest gain."),
                Step("Pick the reversible path", "If two options are close, take the one you can back out of."),
                Step("Set a review point", "Decide now when you will re-check the decision, and what evidence would make you switch."),
            ),
        ),
        Block.H("Options compared"),
        Block.Table(
            listOf("Option", "Strength", "Weakness", "Fits when"),
            listOf(
                listOf("Act now", "Fastest, captures the upside early", "Little room to correct", "Cost of waiting is high"),
                listOf("Wait for data", "Better information, lower regret", "Opportunity may close", "The decision is reversible anyway"),
                listOf("Small test first", "Learns at low cost", "Slower, needs discipline", "You can run a limited version"),
            ),
        ),
        Block.Callout("What would change this answer", "If the downside is capped, act now. If the loss is permanent, wait for the data."),
        Block.Chips(listOf("Argue the other side", "List my hidden assumptions", "Turn this into a checklist")),
    )

    override fun progressSteps(): List<String> = listOf(
        "Searching 6 sources…",
        "Comparing claims across sources…",
        "Verifying facts…",
        "Writing the structured report…",
    )

    override fun personalisedNote(): Block = Block.Callout(
        "Personalised for you",
        "Using what this chat knows about you: short paragraphs, one worked example, exam-style checklists.",
    )

    override fun reasoningTrace(ms: String, modelName: String): Block = Block.Reason(
        ms,
        listOf(
            "Split the question into what is being asked and what is assumed.",
            "Checked what $modelName can and cannot do with this input.",
            "Drafted the answer, then re-read it once for anything unsupported.",
        ),
    )

    override fun groundingNote(): Block = Block.Callout(
        "Grounded with web search",
        "This answer is anchored to 6 retrieved sources (demo). Each claim below carries its citation number.",
    )

    override fun codeExecutionBlocks(): List<Block> = listOf(
        Block.Code("python", "import statistics\nnums = [12, 18, 7, 25, 19]\nprint(statistics.mean(nums))"),
        Block.Callout("Code ran in the sandbox", "Output: 16.2 · 0.04s (demo run, sandboxed)"),
    )

    override fun detailedNote(): Block = Block.Callout(
        "Going further",
        "Ask a follow-up and I will go one level deeper — worked variants, edge cases, or a practice set on the same topic.",
    )

    override fun textOnlyNote(modelName: String): Block = Block.Callout(
        "Heads-up: text-only model",
        "$modelName does not accept images. I answered from your text; switch to a vision model to read the picture.",
    )

    override fun apiNotConfiguredNote(): Block = Block.Callout(
        "Indus AI not configured",
        "The Indus AI endpoint is not set, so this answer comes from the built-in demo.",
    )

    override fun apiFailureNote(message: String): Block = Block.Callout(
        "Indus AI request failed",
        "$message This answer comes from the built-in demo.",
    )

    override fun imageAnswer(prompt: String): List<Block> = listOf(
        Block.P("Here is an image for **$prompt**. Generated locally in the prototype — no request left the device."),
        Block.Image(prompt, prompt),
        Block.Callout(
            "Model note",
            "Nano Banana class models do this natively at up to 8K with layer editing. " +
                "This prototype renders a placeholder so the flow works offline.",
        ),
        Block.Chips(listOf("Make it brighter", "Try a different style", "Use it as a wallpaper")),
    )

    override fun videoAnswer(prompt: String): List<Block> = listOf(
        Block.P("Storyboard for **$prompt** — four shots, 4 seconds at 24fps."),
        Block.Video(listOf("$prompt · shot 1", "$prompt · shot 2", "$prompt · shot 3", "$prompt · shot 4"), "0:04 · 720p · 24fps · demo render"),
        Block.Callout(
            "Video sits behind a paid tier",
            "Veo-class generation is an Upgrade feature in the Gemini app. " +
                "This prototype renders the storyboard locally so the flow is testable offline.",
        ),
        Block.Chips(listOf("Make it longer", "Change the style", "Add a voiceover")),
    )

    override fun musicAnswer(prompt: String): List<Block> = listOf(
        Block.P("Sketching a track for **$prompt** — 12 seconds, lo-fi, 84 BPM."),
        Block.Audio(hashString(prompt), "0:12 · lo-fi · demo synth"),
        Block.Callout(
            "Played on your device",
            "The player synthesises a short phrase with the device audio engine — nothing is downloaded. " +
                "Swap in a music model for real tracks.",
        ),
        Block.Chips(listOf("Make it calmer", "Faster tempo", "Add drums")),
    )

    override fun guidedAnswer(topic: String): List<Block> = listOf(
        Block.Callout(
            "Guided Learning",
            "We go one step at a time on $topic. I will not dump the whole answer — answer each checkpoint and I move on.",
        ),
        Block.Steps(
            listOf(
                Step("Step 1 · What you already know", "In one line: what does $topic mean to you right now?"),
                Step("Step 2 · The one rule that matters", "I give you the rule, you apply it to a tiny case."),
                Step("Step 3 · A worked example together", "We do it once slowly with the method written out."),
                Step("Step 4 · Your turn", "One fresh question. You answer, I mark it out of 5."),
            ),
        ),
        Block.Table(
            listOf("Checkpoint", "You do", "I check"),
            listOf(
                listOf("Recall", "Say it in one sentence", "Wording and gaps"),
                listOf("Apply", "One small case", "Method, step order"),
                listOf("Transfer", "A new example", "Whether the idea moved"),
            ),
        ),
        Block.Chips(listOf("Start step 1", "I already know the basics", "Give me the whole plan")),
    )

    override fun avatarAnswer(): List<Block> = listOf(
        Block.P("Here is a fresh avatar. Tap download to keep it."),
        Block.Image("nijatva avatar", "Avatar · generated"),
        Block.Callout(
            "Avatar in the real app",
            "Photos → Avatar uses your selfie to build a stylised profile picture. " +
                "Here it renders a local placeholder so the flow works offline.",
        ),
        Block.Chips(listOf("Try a warmer style", "Make it a sticker", "Use it in chat")),
    )
}

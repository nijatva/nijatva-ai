package ai.nijatva.app.data

/** Gems that exist on a fresh install. */
fun defaultGems(): List<Gem> = listOf(
    Gem("study-coach", "Study coach", "📚", "Explain step by step, use one everyday example, end with a practice question."),
    Gem("code-reviewer", "Code reviewer", "⌨️", "Find bugs first, then style. Quote the exact line and give the fix."),
    Gem("interview", "Interview prep", "🎯", "Ask one question at a time, wait for my answer, then score it out of 10."),
)

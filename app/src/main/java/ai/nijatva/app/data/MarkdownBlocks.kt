package ai.nijatva.app.data

/**
 * A very small Markdown-to-blocks converter, used when the Indus AI API backend
 * returns plain Markdown text.  It understands headings, bullet lists, numbered
 * lists, fenced code blocks and paragraphs; inline `code` and **bold** markers
 * stay in the text and are highlighted when the block is rendered.
 *
 * The demo answers do not go through this converter — they are built directly.
 */
object MarkdownBlocks {

    fun parse(markdown: String): List<Block> {
        val blocks = mutableListOf<Block>()
        val lines = markdown.replace("\r\n", "\n").split("\n")
        var i = 0

        while (i < lines.size) {
            val line = lines[i]

            if (line.startsWith("```")) {
                val lang = line.removePrefix("```").trim()
                i++
                val code = mutableListOf<String>()
                while (i < lines.size && !lines[i].startsWith("```")) {
                    code.add(lines[i])
                    i++
                }
                // Skip the closing fence if one is present.
                if (i < lines.size) i++
                blocks.add(Block.Code(lang, code.joinToString("\n")))
                continue
            }

            if (line.isBlank()) {
                i++
                continue
            }

            if (line.startsWith("#")) {
                blocks.add(Block.H(line.trimStart('#').trim()))
                i++
                continue
            }

            if (isBullet(line)) {
                val items = mutableListOf<String>()
                while (i < lines.size && isBullet(lines[i])) {
                    items.add(lines[i].trimStart('-', '*').trim())
                    i++
                }
                blocks.add(Block.Ul(items))
                continue
            }

            if (isNumbered(lines[i])) {
                val items = mutableListOf<String>()
                while (i < lines.size && isNumbered(lines[i])) {
                    items.add(lines[i].replace(Regex("^\\d+\\.\\s*"), ""))
                    i++
                }
                blocks.add(Block.Ol(items))
                continue
            }

            // Paragraph: consecutive non-empty lines that start a new kind of line.
            val paragraph = mutableListOf<String>()
            while (i < lines.size && lines[i].isNotBlank() && !isBullet(lines[i]) && !isNumbered(lines[i]) && !lines[i].startsWith("```")) {
                paragraph.add(lines[i])
                i++
            }
            blocks.add(Block.P(paragraph.joinToString("\n")))
        }

        return blocks
    }

    private fun isBullet(line: String): Boolean {
        val s = line.trimStart()
        return s.startsWith("- ") || s.startsWith("* ")
    }

    private fun isNumbered(line: String): Boolean = Regex("^\\d+\\.\\s").containsMatchIn(line)
}

package cn.sysu.kcb.domain

object CourseCardText {
    fun wrappedLineCount(text: String, charsPerLine: Int): Int {
        val width = charsPerLine.coerceAtLeast(1)
        if (text.isBlank()) return 0
        return text.split('\n').sumOf { line ->
            val length = line.length
            if (length == 0) 1 else (length + width - 1) / width
        }
    }

    fun nameMaxLines(
        cardHeightPx: Int,
        nameLinePx: Int,
        reservedPx: Int,
        minLines: Int = 1,
    ): Int {
        val min = minLines.coerceAtLeast(1)
        if (nameLinePx <= 0) return min
        val remain = cardHeightPx - reservedPx
        if (remain <= 0) return min
        return (remain / nameLinePx).coerceAtLeast(min)
    }
}

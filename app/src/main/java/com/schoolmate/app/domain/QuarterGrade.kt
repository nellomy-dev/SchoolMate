package com.schoolmate.app.domain

/** Расчёт четвертной оценки: среднее арифметическое с обычным школьным округлением (x.5 и выше — вверх). */
data class QuarterResult(
    val grade: Int,
    val sum: Int,
    val count: Int,
    /** Среднее, усечённое до сотых (4,497 → «4,49»), чтобы текст не противоречил итогу. */
    val averageText: String
)

object QuarterGrade {
    val ALLOWED = listOf(2, 3, 4, 5)

    fun calculate(grades: List<Int>): QuarterResult? {
        if (grades.isEmpty()) return null
        val sum = grades.sum()
        val count = grades.size
        // floor(sum/count + 0.5) в целых числах, без ошибок плавающей точки
        val rounded = (2 * sum + count) / (2 * count)
        val hundredths = sum * 100 / count
        val text = "${hundredths / 100},${(hundredths % 100).toString().padStart(2, '0')}"
        return QuarterResult(rounded.coerceIn(2, 5), sum, count, text)
    }
}

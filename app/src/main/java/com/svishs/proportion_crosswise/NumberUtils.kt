package com.svishs.proportion_crosswise

/**
 * Утилиты для работы с числовым текстом в полях ввода.
 */
object NumberUtils {

    /**
     * Убирает незначащие нули после запятой:
     * «62.500000» → «62.5», «5.000» → «5», «0.500» → «0.5».
     *
     * Ведущие нули, текст без запятой и незавершённый ввод с точкой
     * на конце («5.») не изменяются.
     */
    fun trimInsignificantZeros(value: String): String {
        val dotIndex = value.indexOf('.')
        if (dotIndex < 0 || dotIndex == value.length - 1) return value

        var fraction = value.substring(dotIndex + 1)
        while (fraction.isNotEmpty() && fraction.endsWith('0')) {
            fraction = fraction.substring(0, fraction.length - 1)
        }
        return if (fraction.isEmpty()) {
            value.substring(0, dotIndex)
        } else {
            value.substring(0, dotIndex + 1) + fraction
        }
    }
}

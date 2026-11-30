package com.svishs.proportion_crosswise

/**
 * Общее состояние приложения в пределах жизни процесса.
 *
 * Хранит текущие значения полей первого экрана, чтобы экран «Сравнение»
 * мог подставить их при первом открытии и по кнопке «загрузить из первого экрана»,
 * а также признак того, что автоподстановка уже выполнялась.
 */
object ProportionState {
    var num1: String = ""
    var num2: String = ""
    var num3: String = ""
    var num4: String = ""
    var autoCopiedToCompare: Boolean = false

    // количество десятичных знаков в результатах (задаётся через меню, 0–6)
    var decimalPlaces: Int = 6
}

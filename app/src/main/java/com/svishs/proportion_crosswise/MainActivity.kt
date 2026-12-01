package com.svishs.proportion_crosswise

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.MenuItem
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.svishs.proportion_crosswise.databinding.ActivityMainBinding
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    // текущий размер текста полей (кнопки «А+» / «А-», шаг 2sp)
    private var fieldTextSizeSp = 20f

    // вычисленное поле (неизвестная «X») и его значение
    private var computedField: EditText? = null
    private var computedValue: Float? = null

    // признак заблокированной попытки ввода в вычисленное поле
    private var blockMessagePending = false

    private val fields: List<EditText>
        get() = listOf(binding.num1, binding.num2, binding.num3, binding.num4)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // панель с заголовком и кнопкой меню слева
        setSupportActionBar(binding.toolbar)
        setupDrawer()

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // пересчёт при каждом изменении ввода; X-метка скрывается на время фокуса
        fields.forEach { it.addTextChangedListener(inputWatcher) }
        fields.forEach { it.setOnFocusChangeListener { _, _ -> refreshXOverlays() } }
        applyFieldTextSize()
        // начальное состояние: показать подсказку о заполнении полей
        updateCalculation()

        // жёлтая кнопка: очистка всех полей (вычисленное поле очищается тоже)
        binding.btnClearAll.setOnClickListener {
            fields.forEach { it.text.clear() }
        }

        // изменение размера текста в полях и X-метках
        binding.btnFontInc.setOnClickListener { changeFieldTextSize(2f) }
        binding.btnFontDec.setOnClickListener { changeFieldTextSize(-2f) }

        // нижняя навигация: правая кнопка открывает экран «Сравнение»,
        // левая соответствует текущему экрану и ничего не делает
        binding.btnNavCompare.setOnClickListener {
            startActivity(
                Intent(this, ComparisonActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            )
        }
    }

    // Боковое меню: открывается кнопкой слева в тулбаре и свайпом слева направо
    private fun setupDrawer() {
        val toggle = ActionBarDrawerToggle(
            this, binding.drawerLayout, binding.toolbar,
            R.string.drawer_open, R.string.drawer_close
        )
        binding.drawerLayout.addDrawerListener(toggle)
        toggle.syncState()

        binding.navView.setNavigationItemSelectedListener { menuItem: MenuItem ->
            onDrawerItemSelected(menuItem)
            binding.drawerLayout.closeDrawer(GravityCompat.START)
            true
        }
    }

    private fun onDrawerItemSelected(item: MenuItem) {
        when (item.itemId) {
            R.id.action_compare -> startActivity(
                Intent(this, ComparisonActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            )
            R.id.action_decimals -> showDecimalPlacesSheet()
            R.id.action_help -> startActivity(Intent(this, HelpActivity::class.java))
            R.id.action_about -> startActivity(Intent(this, AboutActivity::class.java))
        }
    }

    // Нижняя панель с SeekBar: количество десятичных знаков от 0 до 6
    private fun showDecimalPlacesSheet() {
        val sheet = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.sheet_decimals, null)
        val seek: SeekBar = view.findViewById(R.id.seekDecimals)
        val valueView: TextView = view.findViewById(R.id.tvDecimalsValue)

        seek.max = 6
        seek.progress = ProportionState.decimalPlaces
        valueView.text = ProportionState.decimalPlaces.toString()

        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                valueView.text = progress.toString()
                ProportionState.decimalPlaces = progress
                updateCalculation()
                saveState()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        sheet.setContentView(view)
        sheet.show()
    }

    // Отслеживание ввода: блокировка ввода в вычисленное поле,
    // удаление незначащих нулей, пересчёт и сохранение состояния
    private val inputWatcher = object : TextWatcher {
        private var justTypedTrailingZero = false

        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
            // ноль, только что введённый в конец дробной части, не удаляем сразу,
            // чтобы не мешать набору чисел вида «5.05»
            justTypedTrailingZero = s != null && count == 1 && before == 0 &&
                    s.isNotEmpty() && s.last() == '0' && s.contains('.')
        }

        override fun afterTextChanged(s: Editable?) {
            if (s == null) return
            val changed: EditText? = fields.firstOrNull { it.text === s }
            val text = s.toString()

            // попытка задать значение в вычисленное поле — отменяем ввод
            if (changed != null && changed == computedField && text.isNotEmpty()) {
                blockMessagePending = true
                s.replace(0, s.length, "")
                return
            }

            // удаление незначащих нулей после запятой
            if (text.isNotEmpty() && !justTypedTrailingZero) {
                val trimmed = NumberUtils.trimInsignificantZeros(text)
                if (trimmed != text) {
                    s.replace(0, s.length, trimmed)
                    return
                }
            }
            justTypedTrailingZero = false
            updateCalculation()
            saveState()
        }
    }

    // Главная логика экрана:
    // заполнены 3 поля — четвёртое помечается X и вычисляется;
    // заполнены меньше 3 — выводится подсказка; при 4 — только фраза
    private fun updateCalculation() {
        val v = fields.map { it.text.toString().toFloatOrNull() }
        val filled = v.count { it != null }

        if (blockMessagePending) {
            blockMessagePending = false
            binding.resultSentence.text = getString(R.string.need_three_values)
            refreshXOverlays()
            return
        }

        // ноль в любом заполненном поле: расчёт не выполняется
        if (v.any { it != null && it == 0f }) {
            if (filled == 3) {
                // пустое поле остаётся помеченным X, но без значения
                computedField = fields[v.indexOfFirst { it == null }]
            } else {
                computedField = null
            }
            computedValue = null
            binding.resultSentence.text = getString(R.string.zero_not_calculated)
            refreshXOverlays()
            return
        }

        if (filled == 3) {
            val idx = v.indexOfFirst { it == null }
            val divisor: Float? = when (idx) {
                0 -> v[3]
                1 -> v[2]
                2 -> v[1]
                else -> v[0]
            }
            if (divisor != null && divisor != 0f) {
                val value: Float = when (idx) {
                    0 -> (v[1]!! * v[2]!!) / v[3]!!
                    1 -> (v[0]!! * v[3]!!) / v[2]!!
                    2 -> (v[0]!! * v[3]!!) / v[1]!!
                    else -> (v[1]!! * v[2]!!) / v[0]!!
                }
                computedField = fields[idx]
                computedValue = value

                val line1 = when (idx) {
                    0 -> getString(R.string.formula_line, disp(1), disp(2), disp(3), formatNumber(value))
                    1 -> getString(R.string.formula_line, disp(0), disp(3), disp(2), formatNumber(value))
                    2 -> getString(R.string.formula_line, disp(0), disp(3), disp(1), formatNumber(value))
                    else -> getString(R.string.formula_line, disp(2), disp(1), disp(0), formatNumber(value))
                }
                binding.resultSentence.text = line1 + "\n" + buildPhrase()
            } else {
                // деление на ноль — вычисление невозможно
                computedField = null
                computedValue = null
                binding.resultSentence.text = ""
            }
        } else {
            computedField = null
            computedValue = null
            binding.resultSentence.text =
                if (filled == 4) buildPhrase() else getString(R.string.need_three_values)
        }
        refreshXOverlays()
    }

    // Фраза: «Если {num3} соответствует {num1}, то {num4} соответствует {num2}»;
    // для вычисленного поля подставляется его значение
    private fun buildPhrase(): String {
        val d1 = displayOf(binding.num1) ?: return ""
        val d2 = displayOf(binding.num2) ?: return ""
        val d3 = displayOf(binding.num3) ?: return ""
        val d4 = displayOf(binding.num4) ?: return ""
        return getString(R.string.result_sentence, d3, d1, d4, d2)
    }

    // отображаемое значение поля: текст без незначащих нулей,
    // а для вычисленного поля — само вычисленное значение
    private fun displayOf(field: EditText): String? {
        if (field == computedField) {
            return computedValue?.let { formatNumber(it) }
        }
        val text = field.text.toString()
        return if (text.toFloatOrNull() != null) {
            NumberUtils.trimInsignificantZeros(text)
        } else {
            null
        }
    }

    // обновление видимости красных X поверх вычисленного поля
    private fun refreshXOverlays() {
        val marks = listOf(
            binding.num1 to binding.xMark1,
            binding.num2 to binding.xMark2,
            binding.num3 to binding.xMark3,
            binding.num4 to binding.xMark4
        )
        marks.forEach { (field, mark) ->
            val show = field == computedField &&
                    field.text.toString().isEmpty() && !field.hasFocus()
            mark.visibility = if (show) View.VISIBLE else View.GONE
        }
    }

    // сохранение значений: для вычисленного поля — его значение
    private fun saveState() {
        ProportionState.num1 = storedText(binding.num1)
        ProportionState.num2 = storedText(binding.num2)
        ProportionState.num3 = storedText(binding.num3)
        ProportionState.num4 = storedText(binding.num4)
    }

    private fun storedText(field: EditText): String {
        if (field == computedField) {
            return computedValue?.let { formatNumber(it) } ?: ""
        }
        return field.text.toString()
    }

    // текст известного поля по индексу без незначащих нулей
    private fun disp(index: Int): String =
        NumberUtils.trimInsignificantZeros(fields[index].text.toString())

    private fun formatNumber(value: Float): String =
        NumberUtils.trimInsignificantZeros(
            String.format(Locale.US, "%." + ProportionState.decimalPlaces + "f", value)
        )

    private fun changeFieldTextSize(deltaSp: Float) {
        val newSize = (fieldTextSizeSp + deltaSp).coerceIn(10f, 40f)
        if (newSize != fieldTextSizeSp) {
            fieldTextSizeSp = newSize
            applyFieldTextSize()
        }
    }

    private fun applyFieldTextSize() {
        fields.forEach { it.setTextSize(TypedValue.COMPLEX_UNIT_SP, fieldTextSizeSp) }
        listOf(binding.xMark1, binding.xMark2, binding.xMark3, binding.xMark4)
            .forEach { it.setTextSize(TypedValue.COMPLEX_UNIT_SP, fieldTextSizeSp) }
        // фраза с формулой масштабируется вместе с полями
        binding.resultSentence.setTextSize(TypedValue.COMPLEX_UNIT_SP, fieldTextSizeSp)
    }

    // при уходе с экрана снимаем фокус с полей ввода и прячем клавиатуру,
    // чтобы при возврате клавиатура не открывалась автоматически
    override fun onPause() {
        super.onPause()
        currentFocus?.let { focused ->
            focused.clearFocus()
            val imm = getSystemService(InputMethodManager::class.java)
            imm?.hideSoftInputFromWindow(focused.windowToken, 0)
        }
    }
}

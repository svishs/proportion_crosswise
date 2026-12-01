package com.svishs.proportion_crosswise

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.svishs.proportion_crosswise.databinding.ActivityComparisonBinding
import java.util.Locale
import kotlin.math.abs

class ComparisonActivity : AppCompatActivity() {

    private lateinit var binding: ActivityComparisonBinding

    // текущий размер текста полей и результата (кнопки «А+» / «А-», шаг 2sp);
    // не зависит от размера, установленного на первом экране
    private var fieldTextSizeSp = 20f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityComparisonBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // панель с заголовком и кнопкой «назад»
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val inpA: EditText = binding.numA
        val inpB: EditText = binding.numB
        val inpC: EditText = binding.numC
        val inpD: EditText = binding.numD

        // удаление незначащих нулей после запятой при вводе
        listOf(inpA, inpB, inpC, inpD).forEach { it.addTextChangedListener(trimWatcher) }

        // изменение размера текста в полях и результате
        applyFieldTextSize()
        binding.btnFontInc.setOnClickListener { changeFieldTextSize(2f) }
        binding.btnFontDec.setOnClickListener { changeFieldTextSize(-2f) }

        // кнопка «загрузить значения из первого экрана» (numA ← num1, numB ← num2)
        binding.btnImport.setOnClickListener {
            inpA.setText(ProportionState.num1)
            inpB.setText(ProportionState.num2)
        }

        // нижняя навигация: левая кнопка открывает первый экран,
        // правая соответствует текущему экрану и ничего не делает
        binding.btnNavMain.setOnClickListener {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            )
        }

        // расчёт выполняется автоматически при изменении любого поля
        updateComparison()

        binding.btnClearCompare.setOnClickListener(clearListener)
    }

    override fun onResume() {
        super.onResume()
        // при первом открытии экрана пустые numA/numB заполняются значениями
        // num1/num2 первого экрана (только один раз за жизнь приложения)
        if (!ProportionState.autoCopiedToCompare) {
            var copied = false
            if (binding.numA.text.isBlank() && ProportionState.num1.isNotBlank()) {
                binding.numA.setText(ProportionState.num1)
                copied = true
            }
            if (binding.numB.text.isBlank() && ProportionState.num2.isNotBlank()) {
                binding.numB.setText(ProportionState.num2)
                copied = true
            }
            if (copied) {
                ProportionState.autoCopiedToCompare = true
            }
        }
    }

    // Автоматический расчёт: сравниваются дроби b/a и d/c;
    // меньшая дробь отмечается зелёной галочкой, при равенстве — обе
    private fun updateComparison() {
        val a: Float? = binding.numA.text.toString().toFloatOrNull()
        val b: Float? = binding.numB.text.toString().toFloatOrNull()
        val c: Float? = binding.numC.text.toString().toFloatOrNull()
        val d: Float? = binding.numD.text.toString().toFloatOrNull()

        if (a == null || b == null || c == null || d == null) {
            binding.checkA.visibility = View.INVISIBLE
            binding.checkC.visibility = View.INVISIBLE
            binding.compareResult.text = getString(R.string.need_all_four)
            return
        }

        if (a == 0f || b == 0f || c == 0f || d == 0f) {
            binding.checkA.visibility = View.INVISIBLE
            binding.checkC.visibility = View.INVISIBLE
            binding.compareResult.text = getString(R.string.zero_not_compared)
            return
        }

        // дроби для сравнения: b/a и d/c; крест-накрест: b/a и d/c  <=>  b·c и d·a
        val cross1: Float = b * c
        val cross2: Float = d * a
        val equal = abs(cross1 - cross2) < 0.000001f

        val verdictRes = when {
            equal -> R.string.compare_result_equal
            cross1 < cross2 -> R.string.compare_result_first
            else -> R.string.compare_result_second
        }

        val f1: Float = b / a
        val f2: Float = d / c
        val fmt = "%." + ProportionState.decimalPlaces + "f"
        val details: String = getString(
            R.string.compare_details_format,
            NumberUtils.trimInsignificantZeros(String.format(Locale.US, fmt, f1)),
            NumberUtils.trimInsignificantZeros(String.format(Locale.US, fmt, f2)),
            NumberUtils.trimInsignificantZeros(String.format(Locale.US, fmt, abs(f1 - f2)))
        )
        binding.compareResult.text = getString(verdictRes) + "\n\n" + details

        // галочка у дроби, которая меньше; при равенстве — у обеих
        binding.checkA.visibility = if (equal || cross1 < cross2) View.VISIBLE else View.INVISIBLE
        binding.checkC.visibility = if (equal || cross2 < cross1) View.VISIBLE else View.INVISIBLE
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

    private fun changeFieldTextSize(deltaSp: Float) {
        val newSize = (fieldTextSizeSp + deltaSp).coerceIn(10f, 40f)
        if (newSize != fieldTextSizeSp) {
            fieldTextSizeSp = newSize
            applyFieldTextSize()
        }
    }

    private fun applyFieldTextSize() {
        val fields: List<EditText> = listOf(binding.numA, binding.numB, binding.numC, binding.numD)
        fields.forEach { it.setTextSize(TypedValue.COMPLEX_UNIT_SP, fieldTextSizeSp) }
        binding.compareResult.setTextSize(TypedValue.COMPLEX_UNIT_SP, fieldTextSizeSp)
    }

    // Удаляет незначащие нули после запятой при изменении текста в полях
    private val trimWatcher = object : TextWatcher {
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
            val text = s.toString()
            if (text.isNotEmpty() && !justTypedTrailingZero) {
                val trimmed = NumberUtils.trimInsignificantZeros(text)
                if (trimmed != text) {
                    s.replace(0, s.length, trimmed)
                }
            }
            justTypedTrailingZero = false
            // пересчёт при каждом изменении ввода
            updateComparison()
        }
    }

    // Общий слушатель: очистка всех полей и результата
    private val clearListener = View.OnClickListener {
        binding.numA.text.clear()
        binding.numB.text.clear()
        binding.numC.text.clear()
        binding.numD.text.clear()
        binding.compareResult.text = ""
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}

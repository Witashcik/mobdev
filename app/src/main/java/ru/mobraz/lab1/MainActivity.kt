package ru.mobraz.lab1

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var display: TextView

    private var currentInput = "0"
    private var storedValue: Double? = null
    private var pendingOperation: Char? = null
    private var startNewInput = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        display = findViewById(R.id.tvDisplay)

        if (savedInstanceState != null) {
            currentInput = savedInstanceState.getString(KEY_CURRENT_INPUT, "0")
            startNewInput = savedInstanceState.getBoolean(KEY_START_NEW_INPUT, false)

            val hasStoredValue = savedInstanceState.getBoolean(KEY_HAS_STORED_VALUE, false)
            storedValue = if (hasStoredValue) {
                savedInstanceState.getDouble(KEY_STORED_VALUE)
            } else {
                null
            }

            pendingOperation = savedInstanceState
                .getString(KEY_PENDING_OPERATION)
                ?.firstOrNull()
        }

        bindDigitButton(R.id.btn0, "0")
        bindDigitButton(R.id.btn1, "1")
        bindDigitButton(R.id.btn2, "2")
        bindDigitButton(R.id.btn3, "3")
        bindDigitButton(R.id.btn4, "4")
        bindDigitButton(R.id.btn5, "5")
        bindDigitButton(R.id.btn6, "6")
        bindDigitButton(R.id.btn7, "7")
        bindDigitButton(R.id.btn8, "8")
        bindDigitButton(R.id.btn9, "9")

        findViewById<Button>(R.id.btnDot).setOnClickListener {
            appendDecimalSeparator()
        }
        findViewById<Button>(R.id.btnPlus).setOnClickListener { setOperation('+') }
        findViewById<Button>(R.id.btnMinus).setOnClickListener { setOperation('-') }
        findViewById<Button>(R.id.btnMultiply).setOnClickListener { setOperation('*') }
        findViewById<Button>(R.id.btnDivide).setOnClickListener { setOperation('/') }
        findViewById<Button>(R.id.btnEquals).setOnClickListener { calculateResult() }
        findViewById<Button>(R.id.btnClear).setOnClickListener { clearAll() }
        findViewById<Button>(R.id.btnBackspace).setOnClickListener { backspace() }
        findViewById<Button>(R.id.btnSign).setOnClickListener { toggleSign() }
        findViewById<Button>(R.id.btnPercent).setOnClickListener { applyPercent() }

        updateDisplay()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_CURRENT_INPUT, currentInput)
        outState.putBoolean(KEY_START_NEW_INPUT, startNewInput)

        val hasStoredValue = storedValue != null
        outState.putBoolean(KEY_HAS_STORED_VALUE, hasStoredValue)
        if (hasStoredValue) {
            outState.putDouble(KEY_STORED_VALUE, storedValue ?: 0.0)
        }

        outState.putString(KEY_PENDING_OPERATION, pendingOperation?.toString())
    }

    private fun bindDigitButton(buttonId: Int, digit: String) {
        findViewById<Button>(buttonId).setOnClickListener {
            appendDigit(digit)
        }
    }

    private fun appendDigit(digit: String) {
        currentInput = when {
            startNewInput -> digit
            currentInput == "0" -> digit
            else -> currentInput + digit
        }
        startNewInput = false
        updateDisplay()
    }

    private fun appendDecimalSeparator() {
        if (startNewInput) {
            currentInput = "0."
            startNewInput = false
        } else if (!currentInput.contains('.')) {
            currentInput += "."
        }
        updateDisplay()
    }

    private fun setOperation(operation: Char) {
        val inputValue = currentInput.toDoubleOrNull() ?: run {
            showErrorAndReset()
            return
        }

        if (storedValue == null) {
            storedValue = inputValue
        } else if (!startNewInput && pendingOperation != null) {
            val intermediate = perform(storedValue ?: 0.0, inputValue, pendingOperation ?: '+') ?: run {
                showErrorAndReset()
                return
            }
            storedValue = intermediate
            currentInput = formatDouble(intermediate)
        }

        pendingOperation = operation
        startNewInput = true
        updateDisplay()
    }

    private fun calculateResult() {
        val operation = pendingOperation ?: return
        val first = storedValue ?: return
        val second = currentInput.toDoubleOrNull() ?: run {
            showErrorAndReset()
            return
        }

        val result = perform(first, second, operation) ?: run {
            showErrorAndReset()
            return
        }

        currentInput = formatDouble(result)
        storedValue = result
        pendingOperation = null
        startNewInput = true
        updateDisplay()
    }

    private fun toggleSign() {
        val value = currentInput.toDoubleOrNull() ?: return
        val toggled = value * -1.0
        currentInput = formatDouble(toggled)
        updateDisplay()
    }

    private fun applyPercent() {
        val value = currentInput.toDoubleOrNull() ?: return
        currentInput = formatDouble(value / 100.0)
        startNewInput = false
        updateDisplay()
    }

    private fun backspace() {
        if (startNewInput) {
            currentInput = "0"
            startNewInput = false
        } else {
            currentInput = if (currentInput.length <= 1) {
                "0"
            } else {
                currentInput.dropLast(1)
            }
            if (currentInput == "-" || currentInput.isEmpty()) {
                currentInput = "0"
            }
        }
        updateDisplay()
    }

    private fun clearAll() {
        currentInput = "0"
        storedValue = null
        pendingOperation = null
        startNewInput = false
        updateDisplay()
    }

    private fun perform(left: Double, right: Double, operation: Char): Double? {
        return when (operation) {
            '+' -> left + right
            '-' -> left - right
            '*' -> left * right
            '/' -> if (right == 0.0) null else left / right
            else -> null
        }
    }

    private fun updateDisplay() {
        display.text = currentInput
    }

    private fun showErrorAndReset() {
        display.text = getString(R.string.error_text)
        currentInput = "0"
        storedValue = null
        pendingOperation = null
        startNewInput = true
    }

    private fun formatDouble(value: Double): String {
        if (!value.isFinite()) {
            return getString(R.string.error_text)
        }
        val asLong = value.toLong()
        return if (value == asLong.toDouble()) {
            asLong.toString()
        } else {
            value.toString()
        }
    }

    companion object {
        private const val KEY_CURRENT_INPUT = "key_current_input"
        private const val KEY_STORED_VALUE = "key_stored_value"
        private const val KEY_HAS_STORED_VALUE = "key_has_stored_value"
        private const val KEY_PENDING_OPERATION = "key_pending_operation"
        private const val KEY_START_NEW_INPUT = "key_start_new_input"
    }
}

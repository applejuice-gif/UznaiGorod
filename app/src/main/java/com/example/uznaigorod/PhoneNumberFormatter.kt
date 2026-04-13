package com.example.uznaigorod

import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText

class PhoneNumberFormatter(private val editText: EditText) : TextWatcher {

    private var isFormatting = false
    private var deletingHyphen = false
    private var hyphenStart = 0

    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
        if (isFormatting) return
        deletingHyphen = count == 1 && after == 0 &&
                (s?.getOrNull(start) == '-' || s?.getOrNull(start) == ' ' || s?.getOrNull(start) == '(')
        hyphenStart = start
    }

    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

    override fun afterTextChanged(s: Editable?) {
        if (isFormatting || s == null) return
        isFormatting = true

        val digits = s.toString().filter { it.isDigit() }
        val formatted = formatPhone(digits)

        s.replace(0, s.length, formatted)
        isFormatting = false
    }

    private fun formatPhone(digits: String): String {
        if (digits.isEmpty()) return ""
        val sb = StringBuilder("+7")
        val local = if (digits.startsWith("7") || digits.startsWith("8"))
            digits.drop(1) else digits

        if (local.isNotEmpty()) sb.append(" (")
        local.forEachIndexed { i, c ->
            when (i) {
                3 -> sb.append(") ")
                6 -> sb.append("-")
                8 -> sb.append("-")
            }
            if (i < 10) sb.append(c)
        }
        return sb.toString()
    }
}
package com.example.tp_calcufrsv

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import org.mariuszgromada.math.mxparser.Expression
import java.text.DecimalFormat

class MainActivity : AppCompatActivity() {

    private lateinit var etShowNumber: EditText
    private var isNewOp = true

    companion object {
        private const val IS_NEW_OP_KEY = "IS_NEW_OP_KEY"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        etShowNumber = findViewById(R.id.etShowNumber)


        etShowNumber.showSoftInputOnFocus = false


        etShowNumber.customSelectionActionModeCallback = object : ActionMode.Callback {
            override fun onCreateActionMode(mode: ActionMode?, menu: Menu?): Boolean = false
            override fun onPrepareActionMode(mode: ActionMode?, menu: Menu?): Boolean = false
            override fun onActionItemClicked(mode: ActionMode?, item: MenuItem?): Boolean = false
            override fun onDestroyActionMode(mode: ActionMode?) {}
        }


        etShowNumber.customInsertionActionModeCallback = object : ActionMode.Callback {
            override fun onCreateActionMode(mode: ActionMode?, menu: Menu?): Boolean = false
            override fun onPrepareActionMode(mode: ActionMode?, menu: Menu?): Boolean = false
            override fun onActionItemClicked(mode: ActionMode?, item: MenuItem?): Boolean = false
            override fun onDestroyActionMode(mode: ActionMode?) {}
        }


        etShowNumber.setOnLongClickListener { true }

        if (savedInstanceState == null) {
            etShowNumber.setText("")
            isNewOp = true
        } else {
            isNewOp = savedInstanceState.getBoolean(IS_NEW_OP_KEY, true)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(IS_NEW_OP_KEY, isNewOp)
    }

    fun buAppend(view: View) {
        val buSelect = view as Button
        val buttonText = buSelect.text.toString()
        val currentText = etShowNumber.text.toString()
        val isButtonOperator = listOf("+", "-", "*", "÷", "%").contains(buttonText)


        if (currentText.isEmpty() && isButtonOperator) {
            return
        }


        if (isButtonOperator) {

            if (currentText.isNotEmpty() && currentText.last() in "+-*÷%") {
                val newText = currentText.substring(0, currentText.length - 1) + buttonText
                etShowNumber.setText(newText)
                etShowNumber.setSelection(newText.length)
                return
            }



            val hasOperatorAfterFirstChar = currentText.substring(1).any { it in "+-*÷%" }
            val expression = Expression(currentText.replace("%", "#").replace("÷", "/"))

            if (hasOperatorAfterFirstChar && expression.checkSyntax()) {
                buEqualEvent(view)
                etShowNumber.append(buttonText)
                isNewOp = false
                return
            }
        }


        if (isNewOp) {
            if (isButtonOperator) {

                etShowNumber.append(buttonText)
            } else {

                etShowNumber.setText(buttonText)
            }
            isNewOp = false
        } else {

            etShowNumber.append(buttonText)
        }

        etShowNumber.setSelection(etShowNumber.text.length)
    }

    fun buBackspace(view: View) {
        val currentText = etShowNumber.text.toString()
        if (currentText.isEmpty()) return

        var newText: String


        if (currentText.matches(Regex("^-\\(.*\\)$"))) {
            newText = currentText.substring(2, currentText.length - 1)
        }

        else if (currentText.length == 2 && currentText.startsWith("-")) {
            newText = "" // Erase everything
        }

        else {
            newText = currentText.substring(0, currentText.length - 1)
        }

        etShowNumber.setText(newText)

        if (newText.isEmpty()) {
            isNewOp = true
        }


        etShowNumber.setSelection(etShowNumber.text.length)
    }
    fun buEqualEvent(view: View) {
        val expressionString = etShowNumber.text.toString()
        if (expressionString.isEmpty() || expressionString.last() in "+-*÷%") {
            return
        }

        val preparedExpression = expressionString.replace("%", "#").replace("÷", "/")
        val expression = Expression(preparedExpression)
        val result = expression.calculate()


        if (result.isInfinite() || result.isNaN()) {
            Toast.makeText(this, "Division par 0 impossible", Toast.LENGTH_SHORT).show()
            isNewOp = false
        } else {
            displayResult(result)
            isNewOp = true
        }
    }

    fun buClean(view: View) {
        etShowNumber.setText("")
        isNewOp = true
    }

    fun buPlusMinusEvent(view: View) {
        val expression = etShowNumber.text.toString()
        if (expression.isEmpty() || expression == "0" || expression.endsWith(".")) {
            return
        }


        val lastOpIndex = expression.lastIndexOfAny(charArrayOf('+', '-', '*', '÷', '%'))


        if (lastOpIndex == -1 || (lastOpIndex == 0 && expression.startsWith("-"))) {

            if (expression.startsWith("-")) {
                etShowNumber.setText(expression.substring(1))
            } else {
                etShowNumber.setText("-$expression")
            }
        } else {
            val op = expression[lastOpIndex]
            val prefix = expression.substring(0, lastOpIndex)
            val suffix = expression.substring(lastOpIndex + 1)

            when (op) {
                '+' -> {

                    etShowNumber.setText("$prefix-$suffix")
                }
                '-' -> {

                    val isUnary = lastOpIndex > 0 && expression[lastOpIndex - 1] in "*/÷%"
                    if (isUnary) {

                        etShowNumber.setText("$prefix$suffix")
                    } else {

                        etShowNumber.setText("$prefix+$suffix")
                    }
                }
                else -> {

                    if (suffix.startsWith("-")) {
                        etShowNumber.setText("$prefix$op${suffix.substring(1)}")
                    } else {
                        etShowNumber.setText("$prefix$op-$suffix")
                    }
                }
            }
        }


        etShowNumber.setSelection(etShowNumber.text.length)
        isNewOp = false
    }

    fun buCopyEvent(view: View) {
        val textToCopy = etShowNumber.text.toString()
        if (textToCopy.isNotEmpty() && textToCopy != "0") {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("Copied Text", textToCopy)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(this, getString(R.string.copied_to_clipboard), Toast.LENGTH_SHORT).show()
        }
    }

    private fun displayResult(number: Double?) {
        if (number == null) {
            etShowNumber.setText("Error")
            return
        }

        val decimalFormat = DecimalFormat("#.##########")
        etShowNumber.setText(decimalFormat.format(number))
        etShowNumber.setSelection(etShowNumber.text.length)
    }
}
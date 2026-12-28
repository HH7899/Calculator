package com.calculator.app.ui.calculator

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.calculator.app.ui.common.AppSettings

/** 自研现代计算器配色：深炭底、深灰圆键、橙色强调。 */
private val CalcBg = Color(0xFF0F1115)
private val KeyBg = Color(0xFF1E2026)
private val KeyBgSoft = Color(0xFF2A2D34)
private val Accent = Color(0xFFFF7433)
private val TextWhite = Color(0xFFF5F6F8)
private val TextGray = Color(0xFF9AA0AA)
private val KeyCorner = RoundedCornerShape(22.dp)

/**
 * 计算器掩护壳：只保留基础加减乘除；
 * 暗号：连续输入六个 0（000000）后点等号，进入真正的主界面。
 */
@Composable
fun CalculatorScreen(nav: NavHostController) {
    val context = LocalContext.current
    var display by remember { mutableStateOf("0") }
    var left by remember { mutableStateOf<Double?>(null) }
    var op by remember { mutableStateOf<String?>(null) }
    var waitingOperand by remember { mutableStateOf(false) }
    // 算式行：左侧操作数 / 运算符 / 右侧操作数，分段拼接。
    var exprLeft by remember { mutableStateOf("") }
    var exprOp by remember { mutableStateOf("") }
    var exprRight by remember { mutableStateOf("") }
    var exprDone by remember { mutableStateOf(false) }
    // 暗号计数：只统计连续按下的 0，按其他数字/运算符/退格/清除即清零。
    var secretCount by remember { mutableStateOf(0) }

    fun format(v: Double): String =
        if (v % 1.0 == 0.0) v.toLong().toString()
        else String.format("%.2f", v)

    fun expressionText(): String {
        val base = listOf(exprLeft, exprOp, exprRight).filter { it.isNotEmpty() }.joinToString(" ")
        return if (exprDone && base.isNotEmpty()) "$base =" else base
    }

    fun inputDigit(d: String) {
        if (d == "0") secretCount++ else secretCount = 0
        android.util.Log.d("Calculator_CALC", "digit=$d count=$secretCount")
        if (waitingOperand) {
            display = d
            waitingOperand = false
            exprRight = d
            exprDone = false
        } else {
            display = if (display == "0") d else (display + d).take(12)
            exprRight = if (exprOp.isEmpty()) "" else display
        }
    }

    fun inputDot() {
        secretCount = 0
        if (waitingOperand) {
            display = "0."
            waitingOperand = false
            exprRight = "0."
        } else if (!display.contains(".")) {
            display += "."
            exprRight = if (exprOp.isEmpty()) "" else display
        }
    }

    fun clearAll() {
        display = "0"
        left = null
        op = null
        waitingOperand = false
        secretCount = 0
        exprLeft = ""
        exprOp = ""
        exprRight = ""
        exprDone = false
    }

    fun backspace() {
        secretCount = 0
        display = if (display.length > 1) display.dropLast(1) else "0"
        if (exprOp.isNotEmpty()) exprRight = display
    }

    fun setOperator(o: String) {
        secretCount = 0
        left = display.toDoubleOrNull()
        op = o
        waitingOperand = true
        exprLeft = display
        exprOp = o
        exprRight = ""
        exprDone = false
    }

    fun equals() {
        android.util.Log.d("Calculator_CALC", "equal count=$secretCount")
        // 暗号：连续六个 0 点等号 → 进入主界面，不做普通计算。
        if (secretCount >= 6) {
            AppSettings.setUnlocked(context, true)
            nav.navigate(com.calculator.app.ui.navigation.Routes.HOME) {
                popUpTo(com.calculator.app.ui.navigation.Routes.CALC) { inclusive = true }
            }
            return
        }
        val l = left ?: return
        val r = display.toDoubleOrNull() ?: return
        val res = when (op) {
            "+" -> l + r
            "-" -> l - r
            "×" -> l * r
            "÷" -> if (r == 0.0) 0.0 else l / r
            else -> r
        }
        exprRight = display
        exprDone = true
        display = format(res)
        left = null
        op = null
        waitingOperand = true
    }

    fun onAction(action: String) {
        android.util.Log.d("Calculator_CALC", "action=$action")
        when (action) {
            "clear" -> clearAll()
            "back" -> backspace()
            "div" -> setOperator("÷")
            "mul" -> setOperator("×")
            "minus" -> setOperator("-")
            "plus" -> setOperator("+")
            "dot" -> inputDot()
            "equal" -> equals()
            else -> {}
        }
    }

    Column(
        Modifier.fillMaxSize().background(CalcBg).statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // 结果区：上算式小字，下结果大数字，右对齐。
        Box(
            Modifier.fillMaxWidth().weight(1.7f).padding(horizontal = 28.dp),
            contentAlignment = Alignment.BottomEnd,
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Text(
                    expressionText(),
                    fontSize = 22.sp,
                    color = TextGray,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                )
                Text(
                    display,
                    fontSize = 68.sp,
                    fontWeight = FontWeight.Normal,
                    color = TextWhite,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                )
            }
        }

        // 键盘区：5 行 4 列圆角键，行高均分。
        Column(
            Modifier.fillMaxWidth().weight(4.3f).padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            CalcRow(
                Modifier.weight(1f),
                listOf(
                    KeyText("AC", action = "clear", color = Accent, bg = KeyBgSoft),
                    KeyIcon(CalcIcon.BACKSPACE, action = "back", color = TextGray, bg = KeyBgSoft),
                    KeyText("%", action = "percent", color = TextGray, bg = KeyBgSoft),
                    KeyText("÷", action = "div", color = Accent, bg = KeyBgSoft),
                ),
                ::inputDigit,
                ::onAction,
            )
            CalcRow(
                Modifier.weight(1f),
                listOf(
                    KeyDigit("7"), KeyDigit("8"), KeyDigit("9"),
                    KeyText("×", action = "mul", color = Accent, bg = KeyBgSoft),
                ),
                ::inputDigit,
                ::onAction,
            )
            CalcRow(
                Modifier.weight(1f),
                listOf(
                    KeyDigit("4"), KeyDigit("5"), KeyDigit("6"),
                    KeyText("−", action = "minus", color = Accent, bg = KeyBgSoft),
                ),
                ::inputDigit,
                ::onAction,
            )
            CalcRow(
                Modifier.weight(1f),
                listOf(
                    KeyDigit("1"), KeyDigit("2"), KeyDigit("3"),
                    KeyText("+", action = "plus", color = Accent, bg = KeyBgSoft),
                ),
                ::inputDigit,
                ::onAction,
            )
            CalcRow(
                Modifier.weight(1f),
                listOf(
                    KeyIcon(CalcIcon.HISTORY, action = "history", color = TextGray, bg = KeyBg),
                    KeyDigit("0"),
                    KeyText(".", action = "dot", color = TextWhite, bg = KeyBg),
                    KeyEqual,
                ),
                ::inputDigit,
                ::onAction,
            )
        }
    }
}

private enum class CalcIcon { BACKSPACE, HISTORY }

/** 按键类型。 */
private sealed class KeyItem
private data class KeyText(
    val text: String,
    val action: String,
    val color: Color,
    val bg: Color,
) : KeyItem()
private data class KeyDigit(val digit: String) : KeyItem()
private data class KeyIcon(val icon: CalcIcon, val action: String, val color: Color, val bg: Color) : KeyItem()
private object KeyEqual : KeyItem()

@Composable
private fun CalcRow(
    modifier: Modifier,
    keys: List<KeyItem>,
    onDigit: (String) -> Unit,
    onAction: (String) -> Unit,
) {
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        keys.forEach { item ->
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(
                        when (item) {
                            is KeyDigit -> KeyBg
                            is KeyText -> item.bg
                            is KeyIcon -> item.bg
                            KeyEqual -> Accent
                        },
                        KeyCorner,
                    )
                    .clickable {
                        when (item) {
                            is KeyDigit -> onDigit(item.digit)
                            is KeyText -> onAction(item.action)
                            is KeyIcon -> onAction(item.action)
                            KeyEqual -> onAction("equal")
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                when (item) {
                    is KeyDigit -> Text(
                        item.digit, fontSize = 32.sp, color = TextWhite,
                        fontWeight = FontWeight.Normal, textAlign = TextAlign.Center,
                    )
                    is KeyText -> Text(
                        item.text, fontSize = 30.sp, color = item.color,
                        fontWeight = FontWeight.Normal, textAlign = TextAlign.Center,
                    )
                    is KeyIcon -> {
                        val icon = when (item.icon) {
                            CalcIcon.BACKSPACE -> Icons.Filled.Backspace
                            CalcIcon.HISTORY -> Icons.Filled.History
                        }
                        Icon(icon, contentDescription = null, tint = item.color, modifier = Modifier.size(28.dp))
                    }
                    KeyEqual -> Text(
                        "=", fontSize = 34.sp, color = Color.White,
                        fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

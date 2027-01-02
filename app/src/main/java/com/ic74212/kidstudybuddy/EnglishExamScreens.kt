package com.ic74212.kidstudybuddy

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Blue = Color(0xFF42A5F5)
private val Peach = Color(0xFFFFCCBC)
private val Teal = Color(0xFFB2DFDB)
private val Ink = Color(0xFF3E2723)

@Composable
fun ExamMenuScreen(subject: ExamSubject, onBack: () -> Unit, onStart: (ExamScope) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TopBar(subject.title, onBack)
        Text("課本：${subject.book}。每次 10 題，選一個範圍：", fontSize = 18.sp)
        val color = if (subject == ExamSubject.Math) Teal else Peach
        for (scope in ExamScope.entries) {
            MenuCard(scope.emoji, scope.title, subject.desc(scope), color) { onStart(scope) }
        }
    }
}

@Composable
fun ExamScreen(
    subject: ExamSubject,
    scope: ExamScope,
    speaker: Speaker,
    onBack: () -> Unit,
    onFinish: (score: Int, total: Int) -> Unit,
) {
    val questions = remember { subject.generate(scope, QUIZ_SIZE) }
    var input by remember { mutableStateOf("") }
    var index by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var chosen by remember { mutableStateOf<String?>(null) }
    val question = questions[index]
    val isLast = index == questions.lastIndex
    val answered = chosen != null

    // 聽力題：一出題就念；答完後念出正確答案
    LaunchedEffect(index, chosen) {
        if (chosen != null) { if (question.after.isNotEmpty()) speaker.speak(question.after) }
        else question.say?.let { speaker.speak(it) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TopBar(if (subject == ExamSubject.Time) subject.title else scope.title, onBack)
        Text("第 ${index + 1} / ${questions.size} 題　⭐ $score", fontSize = 18.sp)
        LinearProgressIndicator(
            progress = { index / questions.size.toFloat() },
            modifier = Modifier.fillMaxWidth(),
        )

        val bigSize = when {
            question.big.length <= 3 -> 84.sp
            question.big.length <= 10 -> 48.sp
            question.big.length <= 22 -> 32.sp
            else -> 24.sp
        }
        question.clock?.let { (h, m) -> ClockFace(h, m) }
        if (question.big.isNotEmpty()) Text(
            question.big,
            fontSize = bigSize,
            lineHeight = bigSize * 1.25f,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(question.sub, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Blue, textAlign = TextAlign.Center)
        question.say?.let { say ->
            TextButton(onClick = { speaker.speak(say) }) {
                Text("🔊 再聽一次", fontSize = 20.sp, color = Blue)
            }
        }

        val onChoose = { option: String ->
            if (chosen == null) {
                if (option == question.answer) score++
                chosen = option
            }
        }
        if (question.pad) {
            val boxColor = when {
                !answered -> Color.White
                chosen == question.answer -> Color(0xFFC8E6C9)
                else -> Color(0xFFFFCDD2)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(boxColor, RoundedCornerShape(20.dp))
                    .padding(12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(input.ifEmpty { " " }, fontSize = 40.sp, fontWeight = FontWeight.Bold)
            }
            if (!answered) {
                NumberPad(allowDecimal = false, onKey = { key -> input = nextInput(input, key) })
                BigButton(text = "確定", enabled = input.isNotEmpty(), onClick = { onChoose(input) })
            }
        } else if (question.options.size == 2 || (question.options.size == 3 && question.options.all { it.length <= 3 })) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (option in question.options) {
                    OptionButton(option, question.answer, chosen, onChoose, Modifier.weight(1f))
                }
            }
        } else {
            for (option in question.options) {
                OptionButton(option, question.answer, chosen, onChoose, Modifier.fillMaxWidth())
            }
        }

        if (answered) {
            val ok = chosen == question.answer
            Text(
                if (ok) "🎉 答對了！" else "💪 答案是 ${question.answer}",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = if (ok) Green else Red,
                textAlign = TextAlign.Center,
            )
            BigButton(
                text = if (isLast) "看成績 🏆" else "下一題 →",
                color = Blue,
                onClick = {
                    if (isLast) {
                        onFinish(score, questions.size)
                    } else {
                        index++
                        chosen = null
                        input = ""
                    }
                },
            )
        }
    }
}

/** 指針時鐘：短針指「時」、紅色長針指「分」。 */
@Composable
private fun ClockFace(hour: Int, minute: Int) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier = Modifier.size(200.dp)) {
        val radius = size.minDimension / 2
        fun at(degrees: Float, length: Float): Offset {
            val rad = Math.toRadians(degrees - 90.0)
            return Offset(center.x + length * radius * cos(rad).toFloat(), center.y + length * radius * sin(rad).toFloat())
        }
        drawCircle(Color.White, radius * 0.96f)
        drawCircle(Color(0xFFFF8A3D), radius * 0.96f, style = Stroke(width = radius * 0.06f))
        for (i in 0 until 60) {
            val big = i % 5 == 0
            drawLine(Ink, at(i * 6f, if (big) 0.84f else 0.88f), at(i * 6f, 0.92f), strokeWidth = radius * (if (big) 0.03f else 0.01f))
        }
        for (n in 1..12) {
            val text = measurer.measure(n.toString(), TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink))
            val p = at(n * 30f, 0.7f)
            drawText(text, topLeft = Offset(p.x - text.size.width / 2f, p.y - text.size.height / 2f))
        }
        drawLine(Ink, center, at((hour % 12 + minute / 60f) * 30f, 0.46f), strokeWidth = radius * 0.08f, cap = StrokeCap.Round)
        drawLine(Red, center, at(minute * 6f, 0.78f), strokeWidth = radius * 0.05f, cap = StrokeCap.Round)
        drawCircle(Ink, radius * 0.06f)
    }
}

@Composable
private fun OptionButton(
    option: String,
    answer: String,
    chosen: String?,
    onChoose: (String) -> Unit,
    modifier: Modifier,
) {
    val color = when {
        chosen == null -> Color.White
        option == answer -> Color(0xFFC8E6C9)
        option == chosen -> Color(0xFFFFCDD2)
        else -> Color.White
    }
    Button(
        onClick = { onChoose(option) },
        modifier = modifier.heightIn(min = 60.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color(0xFF3E2723)),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
    ) {
        Text(option, fontSize = 26.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

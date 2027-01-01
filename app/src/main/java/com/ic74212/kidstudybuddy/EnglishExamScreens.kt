package com.ic74212.kidstudybuddy

import androidx.compose.foundation.layout.Arrangement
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

@Composable
fun ExamMenuScreen(onBack: () -> Unit, onStart: (ExamScope) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TopBar("二上英文考試練習", onBack)
        Text("課本：翰林 Here We Go 1。每次 10 題，選一個範圍：", fontSize = 18.sp)
        for (scope in ExamScope.entries) {
            MenuCard(scope.emoji, scope.title, scope.desc, Peach) { onStart(scope) }
        }
    }
}

@Composable
fun ExamScreen(scope: ExamScope, speaker: Speaker, onBack: () -> Unit, onFinish: (score: Int, total: Int) -> Unit) {
    val questions = remember { EnglishExam.generate(scope, QUIZ_SIZE) }
    var index by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var chosen by remember { mutableStateOf<String?>(null) }
    val question = questions[index]
    val isLast = index == questions.lastIndex
    val answered = chosen != null

    // 聽力題：一出題就念；答完後念出正確答案
    LaunchedEffect(index, chosen) {
        if (chosen != null) speaker.speak(question.after)
        else question.say?.let { speaker.speak(it) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TopBar(scope.title, onBack)
        Text("第 ${index + 1} / ${questions.size} 題　⭐ $score", fontSize = 18.sp)
        LinearProgressIndicator(
            progress = { index / questions.size.toFloat() },
            modifier = Modifier.fillMaxWidth(),
        )

        val bigSize = when {
            question.big.length <= 3 -> 84.sp
            question.big.length <= 10 -> 48.sp
            else -> 32.sp
        }
        Text(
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
        if (question.options.size == 2) {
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
                    }
                },
            )
        }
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

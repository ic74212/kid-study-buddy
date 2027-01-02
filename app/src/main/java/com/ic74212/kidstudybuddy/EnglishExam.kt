package com.ic74212.kidstudybuddy

/**
 * 一題考試練習題。
 * big 大字題目、sub 小字說明、say 出題時要念的英文（聽力題才有）、
 * options 選項、answer 答案、after 答完後念的英文、
 * pad 用數字鍵盤作答、clock 要畫的鐘面（時、分）。
 */
data class ExamQuestion(
    val big: String,
    val sub: String,
    val answer: String,
    val options: List<String>,
    val say: String? = null,
    val after: String = answer,
    val pad: Boolean = false,
    val clock: Pair<Int, Int>? = null,
)

/** 每一類輪流抽題，讓一次測驗裡各種題型都有。 */
fun drawQuestions(groups: List<List<ExamQuestion>>, count: Int): List<ExamQuestion> {
    val piles = groups.shuffled().map { it.shuffled().toMutableList() }
    val out = mutableListOf<ExamQuestion>()
    while (out.size < count && piles.any { it.isNotEmpty() }) {
        for (pile in piles) {
            if (pile.isNotEmpty() && out.size < count) out += pile.removeAt(pile.lastIndex)
        }
    }
    return out
}

enum class ExamScope(val emoji: String, val title: String, val desc: String) {
    Mid("🍂", "期中範圍", "Starter～Unit 2：字母 A～O、數字 1～10、名字、年齡"),
    Final("⛄", "期末範圍", "Unit 3～4：字母 P～Z、文具、顏色"),
    All("🌟", "全部範圍", "整本課本混合出題"),
}

/**
 * 二上英文考試練習，課本是翰林 Here We Go 1。
 * 範圍依學校課程計畫：Starter～Unit 2 是前半本，Unit 3～4 是後半本。
 */
object EnglishExam {
    private const val MID_LETTERS = "ABCDEFGHIJKLMNO"
    private const val FINAL_LETTERS = "PQRSTUVWXYZ"

    private val numbers = listOf("one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten")

    /** article 是冠詞（a / an），顏色不用冠詞。 */
    private data class Item(val en: String, val zh: String, val emoji: String, val article: String = "")

    private val things = listOf(
        Item("book", "書", "📖", "a"), Item("pencil", "鉛筆", "✏️", "a"), Item("pen", "原子筆", "🖊️", "a"),
        Item("eraser", "橡皮擦", "", "an"), Item("ruler", "尺", "📏", "a"), Item("marker", "彩色筆", "🖍️", "a"),
    )
    private val colors = listOf(
        Item("blue", "藍色", "🔵"), Item("green", "綠色", "🟢"), Item("red", "紅色", "🔴"),
        Item("yellow", "黃色", "🟡"), Item("black", "黑色", "⚫"), Item("white", "白色", "⚪"),
    )

    /** 聽到（或看到）這句話，要怎麼回答。 */
    private val replies = listOf(
        "What's your name?" to "My name is Mia.",
        "How old are you?" to "I'm eight years old.",
        "How are you?" to "I'm fine.",
        "Thank you." to "You're welcome.",
    )

    /** 中文 → 英文。 */
    private val midSay = listOf(
        "你叫什麼名字？" to "What's your name?", "你幾歲？" to "How old are you?", "你好嗎？" to "How are you?",
        "謝謝你。" to "Thank you.", "不客氣。" to "You're welcome.", "我八歲。" to "I'm eight years old.",
        "我很好。" to "I'm fine.",
    )
    private val finalSay = listOf(
        "早安！" to "Good morning.", "午安！" to "Good afternoon.", "做得好！" to "Good job!", "好酷！" to "Cool!",
        "這是什麼？" to "What's this?", "那是什麼？" to "What's that?", "它是什麼顏色？" to "What color is it?",
    )

    private fun question(
        big: String,
        sub: String,
        answer: String,
        wrong: List<String>,
        say: String? = null,
        after: String = answer,
    ) = ExamQuestion(big, sub, answer, (wrong + answer).shuffled(), say, after)

    private fun <T> others(list: List<T>, me: T, n: Int): List<T> = (list - me).shuffled().take(n)

    private fun letterQuestions(letters: String): List<ExamQuestion> {
        val all = letters.map { it.toString() }
        return all.map { upper ->
            val lower = upper.lowercase()
            val wrong = others(all, upper, 3)
            when ((0..2).random()) {
                0 -> question(upper, "小寫是哪一個？", lower, wrong.map { it.lowercase() }, after = upper)
                1 -> question(lower, "大寫是哪一個？", upper, wrong, after = upper)
                else -> question(
                    "🔊", "聽一聽，是哪一個字母？", upper + lower, wrong.map { it + it.lowercase() },
                    say = upper, after = upper,
                )
            }
        }
    }

    private fun numberQuestions(): List<ExamQuestion> = numbers.mapIndexed { i, en ->
        val n = i + 1
        val wrong = others(numbers, en, 3)
        val wrongDigits = wrong.map { (numbers.indexOf(it) + 1).toString() }
        when ((0..2).random()) {
            0 -> question("🍎".repeat(n), "有幾顆蘋果？選出英文", en, wrong)
            1 -> question(en, "是數字幾？", n.toString(), wrongDigits, after = en)
            else -> question("🔊", "聽一聽，是數字幾？", n.toString(), wrongDigits, say = en, after = en)
        }
    }

    private fun replyQuestions(): List<ExamQuestion> {
        val answers = replies.map { it.second }
        return replies.map { (ask, reply) ->
            val wrong = others(answers, reply, 3)
            if ((0..1).random() == 0) {
                question(ask, "要怎麼回答？", reply, wrong, after = "$ask $reply")
            } else {
                question("🔊", "聽一聽，要怎麼回答？", reply, wrong, say = ask, after = "$ask $reply")
            }
        }
    }

    private fun sayQuestions(pairs: List<Pair<String, String>>): List<ExamQuestion> {
        val all = pairs.map { it.second }
        return pairs.map { (zh, en) -> question(zh, "英文怎麼說？", en, others(all, en, 3)) }
    }

    private fun wordQuestions(list: List<Item>): List<ExamQuestion> {
        fun label(w: Item) = if (w.emoji.isEmpty()) w.zh else "${w.emoji} ${w.zh}"
        return list.map { w ->
            val wrong = others(list, w, 3)
            if ((0..1).random() == 0) {
                if (w.emoji.isEmpty()) {
                    question(w.zh, "英文是哪一個？", w.en, wrong.map { it.en })
                } else {
                    question(w.emoji, "${w.zh}的英文是哪一個？", w.en, wrong.map { it.en })
                }
            } else {
                question("🔊", "聽一聽，是哪一個？", label(w), wrong.map { label(it) }, say = w.en, after = w.en)
            }
        }
    }

    private fun sentenceQuestions(): List<List<ExamQuestion>> {
        fun thing(w: Item) = "It's ${w.article} ${w.en}."
        fun color(c: Item) = "It's ${c.en}."
        val aAn = things.map { w ->
            question(
                "It's ___ ${w.en}.", "空格要填哪一個？", w.article,
                listOf(if (w.article == "a") "an" else "a"), after = thing(w),
            )
        }
        val what = things.filter { it.emoji.isNotEmpty() }.map { w ->
            question(
                w.emoji, "What's this?", thing(w),
                others(things, w, 2).map { thing(it) } + color(colors.random()),
                after = "What's this? ${thing(w)}",
            )
        }
        val whatColor = colors.map { c ->
            question(
                c.emoji, "What color is it?", color(c),
                others(colors, c, 2).map { color(it) } + thing(things.random()),
                after = "What color is it? ${color(c)}",
            )
        }
        return listOf(aAn.shuffled().take(3), what, whatColor)
    }

    fun generate(scope: ExamScope, count: Int): List<ExamQuestion> {
        val groups = mutableListOf<List<ExamQuestion>>()
        if (scope != ExamScope.Final) {
            groups.add(letterQuestions(MID_LETTERS))
            groups.add(numberQuestions())
            groups.add(replyQuestions())
            groups.add(sayQuestions(midSay))
        }
        if (scope != ExamScope.Mid) {
            groups.add(letterQuestions(FINAL_LETTERS))
            groups.add(wordQuestions(things))
            groups.add(wordQuestions(colors))
            groups.addAll(sentenceQuestions())
            groups.add(sayQuestions(finalSay))
        }
        return drawQuestions(groups, count)
    }
}

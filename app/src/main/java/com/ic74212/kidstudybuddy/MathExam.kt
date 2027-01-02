package com.ic74212.kidstudybuddy

import kotlin.random.Random

/** 考試練習的科目。 */
enum class ExamSubject(val title: String, val book: String) {
    English("二上英文考試練習", "翰林 Here We Go 1"),
    Math("二上數學考試練習", "翰林數學第三冊"),
    Time("時間小測驗", "翰林數學第三冊"),
    Calc("二上計算練習", "翰林數學第三冊");

    /** 不分範圍、從首頁直接開始的小測驗。 */
    val direct: Boolean get() = this == Time || this == Calc

    fun desc(scope: ExamScope): String = if (this == English) scope.desc else MathExam.desc(scope)

    fun generate(scope: ExamScope, count: Int): List<ExamQuestion> =
        when (this) {
            English -> EnglishExam.generate(scope, count)
            Math -> MathExam.generate(scope, count)
            Time -> MathExam.timeQuiz()
            Calc -> MathExam.calcQuiz()
        }
}

/**
 * 二上數學考試練習，課本是翰林數學第三冊。
 * 範圍依學校課程計畫：第 1～5 單元在期中考前，第 6～10 單元在期末考前。
 */
object MathExam {
    fun desc(scope: ExamScope): String = when (scope) {
        ExamScope.Mid -> "第 1～5 單元：200 以內的數、二位數加減、公分、加減應用、容量"
        ExamScope.Final -> "第 6～10 單元：加減兩步驟、乘法、時間、面的大小"
        ExamScope.All -> "整本課本混合出題"
    }

    private val CMP = listOf(">", "<", "=")

    private fun r(from: Int, to: Int) = Random.nextInt(from, to + 1)
    private fun <T> one(vararg items: T): T = items[Random.nextInt(items.size)]
    private fun cmp(a: Int, b: Int) = if (a > b) ">" else if (a < b) "<" else "="

    /** 用數字鍵盤作答的題目。 */
    private fun nq(big: String, sub: String, answer: Int) =
        ExamQuestion(big, sub, answer.toString(), emptyList(), after = "", pad = true)

    /** 選擇題；keep 表示選項照原本順序（例如 > < =）。 */
    private fun cq(big: String, sub: String, answer: String, options: List<String>, keep: Boolean = false, clock: Pair<Int, Int>? = null) =
        ExamQuestion(big, sub, answer, if (keep) options else options.shuffled(), after = "", clock = clock)

    // 一、200 以內的數
    private fun numbersTo200(): List<ExamQuestion> {
        val t = r(0, 9); val o = r(0, 9); val n = r(101, 199); val m = r(110, 190); val a = r(100, 190); val s = r(10, 17) * 10
        val b = one(a, r(100, 200), a + one(-10, -1, 1, 10))
        val tens = r(10, 19); val ones = r(0, 9)
        val (word, d) = one("多 1" to 1, "少 1" to -1, "多 10" to 10, "少 10" to -10)
        val (place, digit) = one("百位" to 1, "十位" to n / 10 % 10, "個位" to n % 10)
        return listOf(
            nq("1 個百、$t 個十、$o 個一", "合起來是多少？", 100 + t * 10 + o),
            nq("$n", "${place}數字是多少？", digit),
            nq("$tens 個 10 元和 $ones 個 1 元", "合起來是多少元？", tens * 10 + ones),
            cq("$a ○ $b", "○ 裡要填哪一個？", cmp(a, b), CMP, keep = true),
            nq("比 $m ${word}的數", "是多少？", m + d),
            nq("$s、${s + 10}、${s + 20}、□", "□ 是多少？", s + 30),
        )
    }

    // 二、二位數的加減法（加法不會連續進位兩次）
    private fun twoDigitAdd(): Pair<Int, Int> {
        while (true) {
            val a = r(11, 99); val b = r(11, 99)
            val carry1 = a % 10 + b % 10 >= 10
            val carry2 = a / 10 + b / 10 + (if (carry1) 1 else 0) >= 10
            if (!(carry1 && carry2)) return a to b
        }
    }

    private fun twoDigit(): List<ExamQuestion> {
        fun add(): ExamQuestion { val (a, b) = twoDigitAdd(); return nq("$a + $b", "等於多少？", a + b) }
        fun sub(): ExamQuestion { val a = r(21, 99); val b = r(11, a - 1); return nq("$a − $b", "等於多少？", a - b) }
        val (a, b) = twoDigitAdd()
        val c = a + b + one(-10, -1, 0, 0, 1, 10)
        return listOf(add(), add(), sub(), sub(), cq("$a + $b ○ $c", "○ 裡要填哪一個？", cmp(a + b, c), CMP, keep = true))
    }

    // 三、認識公分
    private fun centimeters(): List<ExamQuestion> {
        val a = r(20, 60); val b = r(5, a - 5); val c = r(8, 40); val d = r(8, 40)
        val s = r(1, 8); val e = s + r(3, 12); val f = r(12, 30); val g = r(5, f - 2)
        return listOf(
            nq("一條緞帶長 $a 公分，剪掉 $b 公分", "還剩下幾公分？", a - b),
            nq("紅紙條長 $c 公分，藍紙條長 $d 公分", "接起來一共長幾公分？", c + d),
            nq("鉛筆的一端對齊尺上的刻度 $s，另一端對齊刻度 $e", "鉛筆長幾公分？", e - s),
            nq("紅筆長 $f 公分，藍筆長 $g 公分", "紅筆比藍筆長幾公分？", f - g),
        )
    }

    // 四、加減應用
    private fun addSubRelation(): List<ExamQuestion> {
        val a = r(12, 60); val b0 = r(11, 39); val b = if (b0 == a) b0 + 1 else b0
        val c = a + b; val x = r(15, 50); val y = r(10, 45)
        return listOf(
            nq("$a + □ = $c", "□ 是多少？", b),
            nq("$c − □ = $a", "□ 是多少？", b),
            cq("$c − $b = $a", "可以用哪一個算式驗算？", "$a + $b", listOf("$a + $b", "$c + $b", "$c + $a")),
            nq("小明有 $x 元，媽媽又給他一些錢，現在有 ${x + y} 元", "媽媽給他幾元？", y),
            nq("盒子裡有 ${x + y} 顆糖，吃掉一些後還剩 $x 顆", "吃掉幾顆？", y),
        )
    }

    // 五、容量
    private fun capacity(): List<ExamQuestion> {
        val a = r(3, 9); val b = one(a, r(3, 9)); val c = r(5, 9); val d = r(2, c - 1)
        return listOf(
            cq(
                "水壺的水可以倒滿 $a 杯，茶壺的水可以倒滿 $b 杯（杯子一樣大）", "哪一個裝的水比較多？",
                if (a > b) "水壺" else if (a < b) "茶壺" else "一樣多", listOf("水壺", "茶壺", "一樣多"), keep = true,
            ),
            cq("把一杯水從高高的杯子全部倒進寬寬的杯子", "水會變多還是變少？", "一樣多", listOf("變多", "變少", "一樣多"), keep = true),
            nq("水桶的水可以倒滿 $c 杯，臉盆的水可以倒滿 $d 杯（杯子一樣大）", "水桶比臉盆多裝幾杯？", c - d),
        )
    }

    // 六、加減兩步驟
    private fun twoSteps(): List<ExamQuestion> {
        val a = r(15, 40); val b = r(5, 20); val c = r(5, 20)
        val x = r(50, 90); val y = r(10, 25); val z = r(10, 25)
        val p = r(30, 60); val q1 = r(8, 25); val q2 = r(8, 25)
        val e = r(11, 40); val f = r(11, 30); val g = r(5, 20)
        return listOf(
            nq("公車上有 $a 人，這一站上來 $b 人，下一站又上來 $c 人", "現在車上有幾人？", a + b + c),
            nq("小華有 $x 元，買鉛筆花了 $y 元，買橡皮擦花了 $z 元", "還剩下幾元？", x - y - z),
            nq("盤子裡有 $p 顆草莓，吃掉 $q1 顆，媽媽又放了 $q2 顆", "現在有幾顆？", p - q1 + q2),
            nq("$e + $f + $g", "等於多少？", e + f + g),
            nq("$x − $y − $z", "等於多少？", x - y - z),
            nq("$p − $q1 + $q2", "等於多少？", p - q1 + q2),
        )
    }

    // 七、乘法（一）：2、5、4、8；九、乘法（二）：3、6、7、9
    private val timesThings = listOf(
        Triple("盒", "顆蛋", "顆"), Triple("袋", "顆糖果", "顆"), Triple("盤", "個包子", "個"),
        Triple("束", "朵花", "朵"), Triple("排", "張椅子", "張"),
    )

    private fun times(rows: List<Int>): List<ExamQuestion> {
        fun plain(): ExamQuestion { val a = rows.random(); val b = r(2, 9); return nq("$a × $b", "等於多少？", a * b) }
        val a = rows.random(); val b = r(2, 9); val c = rows.random(); val d = r(2, 9)
        val (u, thing, unit) = timesThings.random()
        val e = rows.random(); val n = r(3, 5)
        val wrong = listOf("$e × ${n + 1}", "$e + $n", if (e == n) "$e × ${n - 1}" else "$n × $n")
        return listOf(
            plain(), plain(), plain(),
            nq("$a 的 $b 倍", "是多少？", a * b),
            nq("一${u}有 $c $thing，$d $u", "一共有幾$unit？", c * d),
            cq(List(n) { e }.joinToString(" + "), "寫成乘法算式是哪一個？", "$e × $n", listOf("$e × $n") + wrong),
        )
    }

    // 八、時間
    private fun hm(h: Int, m: Int) = "$h 時 $m 分"

    private fun readClock(digital: Boolean): ExamQuestion {
        val h = r(1, 12); val m = if (digital) r(1, 59) else r(1, 11) * 5
        val options = linkedSetOf(hm(h, m))
        val wrong = mutableListOf<String>()
        if (m % 5 == 0) wrong += hm(if (m / 5 % 12 == 0) 12 else m / 5 % 12, h * 5 % 60)
        wrong += listOf(hm(h % 12 + 1, m), hm(h, (m + 5) % 60), hm((h + 10) % 12 + 1, m), hm(h, (m + 30) % 60))
        for (w in wrong) if (options.size < 4) options += w
        return if (digital) {
            cq("$h:${m.toString().padStart(2, '0')}", "數字鐘上是幾時幾分？", hm(h, m), options.toList())
        } else {
            cq("", "鐘面上是幾時幾分？", hm(h, m), options.toList(), clock = h to m)
        }
    }

    private fun time(): List<ExamQuestion> {
        val h1 = r(1, 8); val h2 = h1 + r(1, 4); val h = r(1, 12); val m1 = r(0, 6) * 5; val m2 = m1 + r(1, 5) * 5
        return listOf(
            readClock(false), readClock(false), readClock(true),
            nq("從上午 $h1 時到上午 $h2 時", "經過幾小時？", h2 - h1),
            nq("從 $h 時 $m1 分到 $h 時 $m2 分", "經過幾分鐘？", m2 - m1),
            one(nq("長針走 1 大格", "是幾分鐘？", 5), nq("長針走 1 圈", "是幾分鐘？", 60), nq("短針走 1 大格", "是幾小時？", 1)),
        )
    }

    /** 時間小測驗：5 題指針時鐘、2 題數字鐘、3 題經過的時間。 */
    fun timeQuiz(): List<ExamQuestion> {
        val a = time(); val b = time(); val c = time()
        return listOf(a[0], a[1], b[0], b[1], c[0], a[2], b[2], a[3], b[4], c[5]).shuffled()
    }

    /** 二上計算練習：只出算式，二位數加減 4 題、填 □ 1 題、加減兩步驟 2 題、乘法 3 題。 */
    fun calcQuiz(): List<ExamQuestion> {
        val two = twoDigit(); val rel = addSubRelation(); val step = twoSteps()
        val t1 = times(listOf(2, 5, 4, 8)); val t2 = times(listOf(3, 6, 7, 9))
        return listOf(
            two[0], two[1], two[2], two[3], rel[r(0, 1)], step[3], step[r(4, 5)], t1[0], t2[0], one(t1[1], t2[1]),
        ).shuffled()
    }

    // 十、面的大小比較
    private fun area(): List<ExamQuestion> {
        val a = r(6, 20); val b = one(a, r(6, 20)); val c = r(10, 20); val d = r(4, c - 1)
        return listOf(
            cq(
                "甲圖形佔了 $a 個方格，乙圖形佔了 $b 個方格（方格一樣大）", "哪一個圖形比較大？",
                if (a > b) "甲" else if (a < b) "乙" else "一樣大", listOf("甲", "乙", "一樣大"), keep = true,
            ),
            nq("甲圖形佔了 $c 個方格，乙圖形佔了 $d 個方格", "甲比乙多幾個方格？", c - d),
        )
    }

    fun generate(scope: ExamScope, count: Int): List<ExamQuestion> {
        val groups = mutableListOf<List<ExamQuestion>>()
        if (scope != ExamScope.Final) {
            groups.addAll(listOf(numbersTo200(), twoDigit(), centimeters(), addSubRelation(), capacity()))
        }
        if (scope != ExamScope.Mid) {
            groups.addAll(listOf(twoSteps(), times(listOf(2, 5, 4, 8)), time(), times(listOf(3, 6, 7, 9)), area()))
        }
        return drawQuestions(groups, count)
    }
}

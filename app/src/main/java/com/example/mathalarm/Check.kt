package com.example.mathalarm

import kotlin.math.abs

enum class MUnit(val label: String) {
    SIGNED("正負の数"), LITERAL("文字式"), LINEAR("一次方程式"), SIMUL("連立方程式"),
    PROP("比例・反比例"), SQRT("平方根"), EXFAC("展開・因数分解"), QUAD("二次方程式"),
    PYTH("三平方の定理"), CIRCLE("円周角")
}

/** 答えの形式。問題ごとに「どの形で答えるか」が決まっている */
enum class Kind { INT, FRAC, RADICAL, EXPAND, FACTOR, ORDERED, UNORDERED, PM }

enum class Res { OK, WRONG, FORM, ERR }

class Verdict(val res: Res, val msg: String = "")

class Problem(
    val unit: MUnit,
    val applied: Boolean,
    val text: String,
    val kind: Kind,
    val nums: List<Num> = emptyList(),
    val poly: Poly = emptyList(),
    val sol: String = ""
)

fun tagOf(k: Kind): String = when (k) {
    Kind.INT -> "整数で答える"
    Kind.FRAC -> "約分した分数で答える"
    Kind.RADICAL -> "最も簡単な形で答える"
    Kind.EXPAND -> "展開・整理した形で答える"
    Kind.FACTOR -> "因数分解した形で答える"
    Kind.ORDERED -> "カンマ区切りで答える"
    Kind.UNORDERED -> "解をカンマ区切りで答える"
    Kind.PM -> "最も簡単な形で答える(± が使える)"
}

fun answerText(p: Problem): String = when (p.kind) {
    Kind.INT, Kind.FRAC -> p.nums[0].rat.toString()
    Kind.RADICAL -> canon(p.nums[0]).firstOrNull() ?: "?"
    Kind.EXPAND -> pStr(p.poly)
    Kind.FACTOR -> p.sol
    Kind.ORDERED, Kind.UNORDERED -> p.nums.joinToString(", ") { it.rat.toString() }
    Kind.PM -> canonPM(p.nums[0]).firstOrNull() ?: "?"
}

/** 画面表示用: ^2 → ²、- → −、* → × */
fun pretty(s: String): String {
    val sup = mapOf('0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴',
        '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸', '9' to '⁹', '-' to '⁻')
    val sb = StringBuilder()
    var i = 0
    while (i < s.length) {
        val ch = s[i]
        if (ch == '^') {
            i++
            if (i < s.length && s[i] == '(') { sb.append('^'); continue }
            var j = i
            if (j < s.length && s[j] == '-') j++
            while (j < s.length && s[j].isDigit()) j++
            if (j == i) sb.append('^')
            for (k in i until j) sb.append(sup[s[k]] ?: s[k])
            i = j
        } else {
            sb.append(when (ch) { '-' -> '−'; '*' -> '×'; else -> ch })
            i++
        }
    }
    return sb.toString()
}

// ---------- 根号を含む数の「標準的な書き方」 ----------
private class Parts(val a: Long, val beta: Long, val c: Long, val q: Long)

private fun parts(n: Num): Parts? {
    val rad = n.m.keys.filter { it != 1L }
    if (rad.size != 1) return null
    val c = rad[0]
    val r = n.rat
    val b = n.m[c]!!
    val q = lcm(r.d, b.d)
    return Parts(r.n * (q / r.d), b.n * (q / b.d), c, q)
}

private fun body(beta: Long, c: Long): String {
    val ab = abs(beta)
    return (if (ab == 1L) "" else ab.toString()) + "√" + c
}

/** 正解として認める文字列(空白・×を除いた形) */
fun canon(n: Num): Set<String> {
    if (n.m.isEmpty()) return setOf("0")
    if (n.isRational) return setOf(n.rat.toString())
    val p = parts(n) ?: return emptySet()
    val neg = if (p.beta < 0) "-" else ""
    val sgn = if (p.beta < 0) "-" else "+"
    val bd = body(p.beta, p.c)
    val aStr = if (p.a > 0) "+" + p.a else p.a.toString()
    return if (p.q == 1L) {
        if (p.a == 0L) setOf(neg + bd) else setOf("" + p.a + sgn + bd, neg + bd + aStr)
    } else {
        if (p.a == 0L) setOf(neg + bd + "/" + p.q)
        else setOf("(" + p.a + sgn + bd + ")/" + p.q, "(" + neg + bd + aStr + ")/" + p.q)
    }
}

/** a ± b√c の形(plus は + の方の解) */
fun canonPM(plus: Num): Set<String> {
    val p = parts(plus) ?: return emptySet()
    val bd = body(p.beta, p.c)
    return if (p.q == 1L) {
        if (p.a == 0L) setOf("±$bd") else setOf("" + p.a + "±" + bd)
    } else {
        if (p.a == 0L) setOf("±" + bd + "/" + p.q) else setOf("(" + p.a + "±" + bd + ")/" + p.q)
    }
}

// ---------- 判定 ----------
private val INTRE = Regex("-?\\d+")

private fun parse(s: String) = Parser(s).parseAll()
private fun numOf(s: String) = evalNum(parse(s))

fun judge(p: Problem, raw: String): Verdict {
    val s = raw.replace(" ", "").replace("×", "*").replace("÷", "/").replace("−", "-")
    if (s.isEmpty()) return Verdict(Res.ERR, "答えを入力してください。")
    return try {
        when (p.kind) {
            Kind.INT -> chkInt(p, s)
            Kind.FRAC -> chkFrac(p, s)
            Kind.RADICAL -> chkRad(p, s)
            Kind.EXPAND, Kind.FACTOR -> chkPoly(p, s)
            Kind.ORDERED, Kind.UNORDERED -> chkList(p, s)
            Kind.PM -> chkPM(p, s)
        }
    } catch (e: MathErr) {
        Verdict(Res.ERR, e.message ?: "式を読み取れません。")
    } catch (e: Exception) {
        Verdict(Res.ERR, "式を読み取れません。")
    }
}

private fun chkInt(p: Problem, s: String): Verdict {
    if (numOf(s) != p.nums[0]) return Verdict(Res.WRONG)
    if (!INTRE.matches(s)) return Verdict(Res.FORM, "計算した結果を、整数で入力してください。")
    return Verdict(Res.OK)
}

private fun chkFrac(p: Problem, s: String): Verdict {
    if (numOf(s) != p.nums[0]) return Verdict(Res.WRONG)
    if (!Regex("-?\\d+(/\\d+)?").matches(s)) return Verdict(Res.FORM, "分数は 3/4 のような形で入力してください。")
    if (s.contains('/')) {
        val ab = s.split('/')
        if (ab[1].toLong() <= 1L || gcd(ab[0].toLong(), ab[1].toLong()) != 1L)
            return Verdict(Res.FORM, "約分した形で答えてください。")
    }
    return Verdict(Res.OK)
}

private fun chkRad(p: Problem, s: String): Verdict {
    if (numOf(s) != p.nums[0]) return Verdict(Res.WRONG)
    val t = s.replace("*√", "√")
    return if (t in canon(p.nums[0])) Verdict(Res.OK)
    else Verdict(Res.FORM, "根号の中を最小にし、分母に根号を残さず、約分した形で答えてください。")
}

private fun chkPoly(p: Problem, s: String): Verdict {
    val tree = parse(s)
    if (pTrim(evalPoly(tree)) != p.poly) return Verdict(Res.WRONG)
    return if (p.kind == Kind.EXPAND) {
        if (s.replace("*x", "x") == pStr(p.poly)) Verdict(Res.OK)
        else Verdict(Res.FORM, "展開して同類項をまとめ、次数の高い順に並べてください。")
    } else {
        if (factorOk(tree)) Verdict(Res.OK)
        else Verdict(Res.FORM, "これ以上分解できない形(共通因数は前に出し、同じ因数は累乗で)で答えてください。")
    }
}

private fun flatten(n: N, out: MutableList<N>) {
    when (n) {
        is N.Ml -> { flatten(n.a, out); flatten(n.b, out) }
        is N.Ng -> { out.add(N.I(-1L)); flatten(n.a, out) }
        else -> out.add(n)
    }
}

/** 積の形になっていて、各因数が「係数が互いに素で最高次の係数が正の1次式」かどうか */
private fun factorOk(n: N): Boolean {
    val out = ArrayList<N>()
    flatten(n, out)
    val seen = ArrayList<Poly>()
    for (f in out) {
        val base: N
        val e: Int
        if (f is N.Pw) { base = f.a; e = evalInt(f.e) } else { base = f; e = 1 }
        if (e < 1) return false
        if (base is N.I) continue
        val q = evalPoly(base)
        if (q.size != 2) return false
        if (q.any { !it.isInt }) return false
        if (q[1].n <= 0L) return false
        if (gcd(q[0].n, q[1].n) != 1L) return false
        if (seen.any { it == q }) return false
        seen.add(q)
    }
    return true
}

private fun chkList(p: Problem, s: String): Verdict {
    val pm = s.contains('±')
    val got: List<Num>
    if (pm) {
        if (p.kind != Kind.UNORDERED || !Regex("±\\d+").matches(s)) return Verdict(Res.ERR, "± は「±3」の形だけ使えます。")
        val k = s.substring(1)
        got = listOf(numOf(k), numOf("-$k"))
    } else {
        got = s.split(',').map { numOf(it) }
    }
    val ok = if (p.kind == Kind.ORDERED) got == p.nums else got.toSet() == p.nums.toSet()
    if (!ok) return Verdict(Res.WRONG)
    if (!pm && !s.split(',').all { INTRE.matches(it) }) return Verdict(Res.FORM, "各値は計算した整数で入力してください。")
    return Verdict(Res.OK)
}

private fun chkPM(p: Problem, s: String): Verdict {
    val e1 = p.nums[0]
    val e2 = p.nums[1]
    val pm = s.contains('±')
    val got: List<Num>
    if (pm) {
        if (s.count { it == '±' } != 1) return Verdict(Res.ERR, "± は1つだけ使えます。")
        got = listOf(numOf(s.replace('±', '+')), numOf(s.replace('±', '-')))
    } else {
        val parts = s.split(',')
        if (parts.size != 2) return Verdict(Res.ERR, "2つの解を「±」を使って、またはカンマで区切って入力してください。")
        got = parts.map { numOf(it) }
    }
    if (!((got[0] == e1 && got[1] == e2) || (got[0] == e2 && got[1] == e1))) return Verdict(Res.WRONG)
    val t = s.replace("*√", "√")
    val good = if (pm) t in canonPM(e1) else {
        val ps = t.split(',')
        (ps[0] in canon(e1) && ps[1] in canon(e2)) || (ps[0] in canon(e2) && ps[1] in canon(e1))
    }
    return if (good) Verdict(Res.OK) else Verdict(Res.FORM, "根号の中を最小にし、約分した形で答えてください。")
}

package com.example.mathalarm

import kotlin.math.abs
import kotlin.random.Random

/** 問題の自動生成。答えを先に決めてから問題文を作るので、正解は常に確定している */
object Gen {
    private fun ri(a: Int, b: Int) = Random.nextInt(a, b + 1)
    private fun nz(a: Int, b: Int): Int { var v = 0; while (v == 0) v = ri(a, b); return v }
    private fun <T> pick(vararg x: T): T = x[Random.nextInt(x.size)]
    private fun sg(v: Int) = if (v >= 0) "+$v" else "$v"
    private fun op(v: Int) = (if (v >= 0) "+ " else "- ") + abs(v)
    private fun par(v: Int) = if (v < 0) "($v)" else "$v"
    private fun gcdI(a: Int, b: Int) = gcd(a.toLong(), b.toLong()).toInt()
    private fun poly(vararg c: Int): Poly = pTrim(c.map { Rat(it.toLong()) })
    private fun lin(a: Int, b: Int) = pStr(poly(b, a))
    private val sqfree = intArrayOf(2, 3, 5, 6, 7, 10, 11, 13)

    private fun intP(u: MUnit, ap: Boolean, t: String, v: Int) = Problem(u, ap, t, Kind.INT, listOf(Num.of(v.toLong())))
    private fun numP(u: MUnit, ap: Boolean, t: String, n: Num): Problem = when {
        !n.isRational -> Problem(u, ap, t, Kind.RADICAL, listOf(n))
        n.rat.isInt -> Problem(u, ap, t, Kind.INT, listOf(n))
        else -> Problem(u, ap, t, Kind.FRAC, listOf(n))
    }
    private fun expP(u: MUnit, ap: Boolean, t: String, p: Poly) = Problem(u, ap, t, Kind.EXPAND, poly = p)
    private fun ordP(u: MUnit, ap: Boolean, t: String, vararg v: Int) =
        Problem(u, ap, t, Kind.ORDERED, v.map { Num.of(it.toLong()) })
    private fun setP(u: MUnit, ap: Boolean, t: String, vararg v: Int) =
        Problem(u, ap, t, Kind.UNORDERED, v.distinct().map { Num.of(it.toLong()) })
    private fun pmP(u: MUnit, ap: Boolean, t: String, plus: Num, minus: Num) =
        Problem(u, ap, t, Kind.PM, listOf(plus, minus))
    private fun rt(n: Int) = Num.root(Rat(n.toLong()))
    private fun sq(c: Int, s: Int) = Num(mapOf(s.toLong() to Rat(c.toLong())))
    private fun surd(a: Int, s: Int, k: Int) = Num(mapOf(1L to Rat(a.toLong()), s.toLong() to Rat(k.toLong())))

    private fun facP(ap: Boolean, k: Int, fs: List<Poly>,
                     pre: String = "次の式を因数分解せよ。\n", post: String = ""): Problem {
        var p: Poly = pConst(Rat(k.toLong()))
        for (f in fs) p = pMul(p, f)
        val sb = StringBuilder()
        if (k != 1) sb.append(k)
        for ((f, l) in fs.groupBy { it }) {
            sb.append(if (f == poly(0, 1)) "x" else "(" + pStr(f) + ")")
            if (l.size > 1) sb.append("^").append(l.size)
        }
        return Problem(MUnit.EXFAC, ap, pre + pStr(p) + post, Kind.FACTOR, poly = p, sol = sb.toString())
    }

    /** weight: 0=出さない 1=少なめ 2=普通 3=多め */
    fun next(weight: (MUnit) -> Int, appliedPct: Int): Problem {
        val tbl = intArrayOf(0, 1, 3, 6)
        var pool = MUnit.values().map { Pair(it, tbl[weight(it).coerceIn(0, 3)]) }.filter { it.second > 0 }
        if (pool.isEmpty()) pool = MUnit.values().map { Pair(it, 3) }
        var r = Random.nextInt(pool.sumOf { it.second })
        var u = pool[0].first
        for (e in pool) {
            if (r < e.second) { u = e.first; break }
            r -= e.second
        }
        return make(u, Random.nextInt(100) < appliedPct)
    }

    fun make(u: MUnit, ap: Boolean): Problem {
        repeat(40) {
            try { return gen(u, ap) } catch (e: Exception) { }
        }
        return intP(MUnit.SIGNED, false, "次の計算をせよ。\n(-3) + 5", 2)
    }

    private fun gen(u: MUnit, ap: Boolean): Problem = when (u) {
        MUnit.SIGNED -> signed(ap)
        MUnit.LITERAL -> literal(ap)
        MUnit.LINEAR -> linear(ap)
        MUnit.SIMUL -> simul(ap)
        MUnit.PROP -> prop(ap)
        MUnit.SQRT -> sqrtU(ap)
        MUnit.EXFAC -> exfac(ap)
        MUnit.QUAD -> quad(ap)
        MUnit.PYTH -> pyth(ap)
        MUnit.CIRCLE -> circle(ap)
    }

    // ---------- 正負の数 ----------
    private fun signed(ap: Boolean): Problem {
        val u = MUnit.SIGNED
        if (!ap) return when (ri(0, 3)) {
            0 -> { val a = nz(-9, 9); val b = nz(-9, 9); val c = nz(-9, 9)
                intP(u, false, "次の計算をせよ。\n${par(a)} - ${par(b)} + ${par(c)}", a - b + c) }
            1 -> { val c = nz(-6, 6); val k = nz(-6, 6); val b = nz(-7, 7)
                intP(u, false, "次の計算をせよ。\n${par(c * k)} × ${par(b)} ÷ ${par(c)}", k * b) }
            2 -> { val a = ri(2, 5); val c = nz(-5, 5); val d = ri(2, 6)
                intP(u, false, "次の計算をせよ。\n-$a^2 + ${par(c)} × $d", -(a * a) + c * d) }
            else -> { val a = nz(-5, -2); val b = nz(-4, 4); val c = ri(2, 5)
                intP(u, false, "次の計算をせよ。\n($a)^2 - ${par(b)} × $c", a * a - b * c) }
        }
        return when (ri(0, 2)) {
            0 -> { val m = nz(-8, 5); val a = ri(3, 12); val b = ri(3, 15)
                intP(u, true, "ある日の朝の気温は ${m}℃ で、昼は朝より ${a}℃ 高く、夜は昼より ${b}℃ 低くなった。夜の気温は何℃か。", m + a - b) }
            1 -> { val base = ri(60, 75)
                val d = MutableList(4) { ri(-12, 12) }
                var last = ri(-12, 12)
                while ((d.sum() + last) % 5 != 0) last = ri(-12, 12)
                d.add(last)
                intP(u, true, "5人のテストの点数を、基準点 $base 点との差で表すと ${d.joinToString("、") { sg(it) }} 点であった。5人の平均点は何点か。", base + d.sum() / 5) }
            else -> { val s = ri(2, 6); val t = ri(2, 9)
                if (Random.nextBoolean())
                    intP(u, true, "いまの水位を 0 cm とし、上がるときを正の数で表す。水位は 1 時間ごとに $s cm ずつ下がっている。$t 時間後の水位は何 cm か。", -s * t)
                else
                    intP(u, true, "いまの水位を 0 cm とし、上がるときを正の数で表す。水位は 1 時間ごとに $s cm ずつ下がっている。$t 時間前の水位は何 cm か。", s * t) }
        }
    }

    // ---------- 文字式 ----------
    private fun literal(ap: Boolean): Problem {
        val u = MUnit.LITERAL
        if (!ap) return when (ri(0, 2)) {
            0 -> { val a = ri(2, 4); val b = ri(1, 3); val c = nz(-5, 5); val d = ri(2, 3); val e = ri(1, 3); val f = nz(-5, 5)
                check(a * b - d * e != 0)
                expP(u, false, "次の式を計算し、同類項をまとめよ。\n$a(${lin(b, c)}) - $d(${lin(e, f)})", poly(a * c - d * f, a * b - d * e)) }
            1 -> { val x = nz(-4, 4); val y = nz(-4, 4); val p = ri(2, 4); val q = nz(-5, 5); val r = ri(2, 4)
                check(abs(q) >= 2)
                intP(u, false, "x = $x, y = $y のとき、${p}x^2 ${sg(q)}xy + ${r}y^2 の値を求めよ。", p * x * x + q * x * y + r * y * y) }
            else -> { val k = ri(2, 4); val a = ri(2, 5); val b = nz(-6, 6)
                expP(u, false, "次の計算をせよ。\n(${pStr(poly(0, b * k, a * k))}) ÷ $k", poly(0, b, a)) }
        }
        return when (ri(0, 5)) {
            0 -> expP(u, true, "連続する3つの整数のうち、最小の数を x とする。3つの数の和を x の式で表し、整理せよ。", poly(3, 3))
            1 -> expP(u, true, "連続する3つの偶数のうち、最小の数を x とする。最大の数の2倍から最小の数をひいた差を x の式で表し、整理せよ。", poly(8, 1))
            2 -> expP(u, true, "連続する4つの整数のうち、最小の数を x とする。4つの数の和を x の式で表し、整理せよ。", poly(6, 4))
            3 -> { val n1 = ri(2, 4); val n2 = ri(2, 4); val p = ri(1, 5) * 10
                expP(u, true, "1個 x 円のりんごを ${n1} 個と、1個 (x+$p) 円のみかんを ${n2} 個買った。代金の合計を x の式で表し、整理せよ。", poly(n2 * p, n1 + n2)) }
            4 -> { val a = ri(2, 5); val b = ri(1, 6); val c = ri(2, 4)
                expP(u, true, "x の $a 倍から $b をひいた数の $c 倍を、x の式で表し、整理せよ。", poly(-b * c, a * c)) }
            else -> { val a = ri(1, 6)
                expP(u, true, "縦 x cm、横 (x+$a) cm の長方形の周りの長さを x の式で表し、整理せよ。", poly(2 * a, 4)) }
        }
    }

    // ---------- 一次方程式 ----------
    private fun linear(ap: Boolean): Problem {
        val u = MUnit.LINEAR
        if (!ap) return when (ri(0, 2)) {
            0 -> { val x0 = nz(-6, 8); val a = nz(-6, 7); val c = nz(-6, 7); check(a != c)
                val b = nz(-9, 9); val d = (a - c) * x0 + b
                intP(u, false, "次の方程式を解け。\n${lin(a, b)} = ${lin(c, d)}", x0) }
            1 -> { val a = ri(2, 5); val x0 = nz(-6, 6); val b = nz(-6, 6); val c = a * (x0 + b)
                intP(u, false, "次の方程式を解け。\n$a(${lin(1, b)}) = $c", x0) }
            else -> { val m = pick(2, 3, 4, 5, 6); val n = pick(2, 3, 4, 5, 6); check(m != n)
                val l = m / gcdI(m, n) * n; val x0 = l * nz(-3, 3); val plus = Random.nextBoolean()
                val k = if (plus) x0 / m + x0 / n else x0 / m - x0 / n
                intP(u, false, "次の方程式を解け。\nx/$m ${if (plus) "+" else "-"} x/$n = $k", x0) }
        }
        return when (ri(0, 3)) {
            0 -> { val x0 = ri(2, 12); val a = ri(2, 5); val b = ri(1, 4); check(a != b); val p = ri(1, 9)
                val q = (a - b) * x0 + p; check(q > 0)
                intP(u, true, "ある数の $a 倍に $p を加えた数は、その数の $b 倍より $q 大きい。ある数を求めよ。", x0) }
            1 -> { val a = pick(40, 50, 60, 80, 90); val x0 = ri(3, 9); val b = pick(100, 120, 150, 180); val c = ri(2, 4)
                intP(u, true, "1本 $a 円の鉛筆を何本かと、1冊 $b 円のノートを $c 冊買ったところ、代金の合計は ${a * x0 + b * c} 円だった。鉛筆は何本買ったか。", x0) }
            2 -> { val c = pick(2, 3); val b = ri(8, 14); val x0 = ri(2, 12); val a = c * b + (c - 1) * x0; check(a <= 60)
                intP(u, true, "現在、父は $a 歳、子は $b 歳である。父の年齢が子の年齢の $c 倍になるのは何年後か。", x0) }
            else -> { val v1 = pick(40, 50, 60); val d = pick(10, 12); val t0 = pick(4, 5, 6, 8, 10, 12, 15, 20)
                check(v1 * (t0 + d) % t0 == 0)
                val v2 = v1 * (t0 + d) / t0
                intP(u, true, "弟が家を出発してから $d 分後に、兄が自転車で同じ道を追いかけた。弟の速さは分速 $v1 m、兄の速さは分速 $v2 m である。兄が出発してから何分後に弟に追いつくか。", t0) }
        }
    }

    // ---------- 連立方程式 ----------
    private fun lin2(a: Int, b: Int): String {
        val sb = StringBuilder()
        sb.append(when (a) { 1 -> "x"; -1 -> "-x"; else -> "${a}x" })
        sb.append(if (b < 0) "-" else "+")
        if (abs(b) != 1) sb.append(abs(b))
        sb.append("y")
        return sb.toString()
    }

    private fun simul(ap: Boolean): Problem {
        val u = MUnit.SIMUL
        if (!ap) {
            val x0 = nz(-5, 6); val y0 = nz(-5, 6)
            val a = nz(-4, 5); val b = nz(-4, 5); val c = nz(-4, 5); val d = nz(-4, 5)
            check(a * d - b * c != 0)
            return ordP(u, false, "次の連立方程式を解き、x, y の値を「x,y」の順に答えよ。\n${lin2(a, b)} = ${a * x0 + b * y0}\n${lin2(c, d)} = ${c * x0 + d * y0}", x0, y0)
        }
        return if (Random.nextBoolean()) {
            val a = pick(80, 100, 120, 150); val b = pick(60, 90, 110, 130)
            val m1 = ri(1, 5); val n1 = ri(1, 5); val m2 = ri(1, 5); val n2 = ri(1, 5)
            check(m1 * n2 - n1 * m2 != 0)
            ordP(u, true, "ペン $m1 本とノート $n1 冊を買うと ${m1 * a + n1 * b} 円、ペン $m2 本とノート $n2 冊を買うと ${m2 * a + n2 * b} 円であった。ペン1本とノート1冊の値段は、それぞれ何円か。「ペン,ノート」の順に答えよ。", a, b)
        } else {
            val adult = pick(500, 600, 800, 1000); val child = pick(200, 300, 400)
            val x0 = ri(3, 12); val y0 = ri(3, 12)
            ordP(u, true, "入場料は大人1人 $adult 円、子ども1人 $child 円である。大人と子どもあわせて ${x0 + y0} 人が入場し、入場料の合計は ${adult * x0 + child * y0} 円だった。大人と子どもの人数を「大人,子ども」の順に答えよ。", x0, y0)
        }
    }

    // ---------- 比例・反比例 ----------
    private fun prop(ap: Boolean): Problem {
        val u = MUnit.PROP
        if (!ap) return when (ri(0, 3)) {
            0 -> { val k = nz(-6, 6); val a = ri(2, 6); val c = nz(-6, 6); check(c != a)
                intP(u, false, "y は x に比例し、x = $a のとき y = ${k * a} である。x = $c のときの y の値を求めよ。", k * c) }
            1 -> { val a = pick(2, 3, 4, 6); val b = nz(-12, 12); val k = a * b
                val ds = (1..abs(k)).filter { k % it == 0 }
                val c = ds.random() * (if (Random.nextBoolean()) 1 else -1); check(c != a)
                intP(u, false, "y は x に反比例し、x = $a のとき y = $b である。x = $c のときの y の値を求めよ。", k / c) }
            2 -> { val a = ri(2, 7); val b = nz(-9, 9); check(gcd(abs(b).toLong(), a.toLong()) == 1L)
                Problem(u, false, "y は x に比例し、そのグラフが点 ($a, $b) を通る。y = kx と表すとき、比例定数 k を求めよ。", Kind.FRAC, listOf(Num.of(Rat(b.toLong(), a.toLong())))) }
            else -> { val a = nz(-6, 6); val b = nz(-6, 6)
                intP(u, false, "y は x に反比例し、そのグラフが点 ($a, $b) を通る。y = k/x と表すとき、k の値を求めよ。", a * b) }
        }
        return when (ri(0, 2)) {
            0 -> { val k = ri(2, 9); val a = ri(2, 8); val c = ri(2, 15); check(c != a)
                intP(u, true, "水そうに一定の割合で水を入れる。入れた水の量は時間に比例し、$a 分間で ${k * a} L 入った。$c 分間では何 L 入るか。", k * c) }
            1 -> { val total = pick(24, 36, 48, 60, 72)
                val ds = (2..12).filter { total % it == 0 }
                val a = ds.random(); val c = ds.random(); check(a != c)
                intP(u, true, "ある仕事を終えるまでの日数は、働く人数に反比例する。$a 人で働くと ${total / a} 日かかる仕事を、$c 人で働くと何日で終わるか。", total / c) }
            else -> { val v = pick(40, 50, 60, 70, 80); val t = ri(3, 12)
                intP(u, true, "分速 $v m で歩く。歩いた道のり y m は、歩いた時間 x 分に比例する。道のりが ${v * t} m になるのは、歩き始めて何分後か。", t) }
        }
    }

    // ---------- 平方根 ----------
    private fun floorSqrt(m: Int): Int { var r = 0; while ((r + 1) * (r + 1) <= m) r++; return r }

    private fun sqrtU(ap: Boolean): Problem {
        val u = MUnit.SQRT
        if (!ap) return when (ri(0, 4)) {
            0 -> { val s = sqfree.random(); val k = ri(2, 9)
                numP(u, false, "√${k * k * s} を簡単にせよ。", sq(k, s)) }
            1 -> { val a = ri(2, 15); val b = ri(2, 15)
                numP(u, false, "√$a × √$b を計算せよ。", rt(a) * rt(b)) }
            2 -> { val s = sqfree.random(); val k1 = ri(1, 4); val k2 = ri(1, 4); val k3 = ri(1, 4)
                check(k1 + k2 - k3 != 0)
                numP(u, false, "√${k1 * k1 * s} + √${k2 * k2 * s} - √${k3 * k3 * s} を計算せよ。", sq(k1 + k2 - k3, s)) }
            3 -> { val b = pick(2, 3, 5, 6, 7); val a = ri(1, 12)
                numP(u, false, "$a/√$b の分母を有理化せよ。", Num.of(a.toLong()) / rt(b)) }
            else -> { val s = pick(2, 3, 5, 6, 7); val p = nz(-4, 4); val q = nz(-4, 4); val x = rt(s)
                when (ri(0, 2)) {
                    0 -> numP(u, false, "(√$s ${op(p)})(√$s ${op(q)}) を展開して計算せよ。", (x + Num.of(p.toLong())) * (x + Num.of(q.toLong())))
                    1 -> numP(u, false, "(√$s ${op(p)})^2 を計算せよ。", (x + Num.of(p.toLong())) * (x + Num.of(p.toLong())))
                    else -> { val a = ri(2, 9); val b = ri(2, 9); check(a != b)
                        numP(u, false, "(√$a + √$b)(√$a - √$b) を計算せよ。", (rt(a) + rt(b)) * (rt(a) - rt(b))) }
                } }
        }
        return when (ri(0, 3)) {
            0 -> { val s = sqfree.random(); val k = ri(2, 8)
                numP(u, true, "面積が ${k * k * s} cm² の正方形がある。この正方形の1辺の長さを求めよ。", sq(k, s)) }
            1 -> { val a = ri(2, 30); val b = a + ri(15, 60)
                val cnt = (1..20).count { it * it > a && it * it < b }; check(cnt >= 1)
                intP(u, true, "√$a < n < √$b を満たす整数 n は全部で何個あるか。", cnt) }
            2 -> { val m = ri(12, 150); val s = sqf(m.toLong()).second; check(s > 1L)
                intP(u, true, "√(${m}n) が自然数となるような、最小の自然数 n を求めよ。", s.toInt()) }
            else -> { val m = ri(20, 150); val r = floorSqrt(m); check(r * r != m)
                intP(u, true, "√$m の整数部分を求めよ。", r) }
        }
    }

    // ---------- 展開・因数分解 ----------
    private fun exfac(ap: Boolean): Problem {
        val u = MUnit.EXFAC
        if (!ap) return when (ri(0, 8)) {
            0 -> { val a = nz(-7, 7); val b = nz(-7, 7)
                expP(u, false, "次の式を展開せよ。\n(x${sg(a)})(x${sg(b)})", pMul(poly(a, 1), poly(b, 1))) }
            1 -> { val a = nz(-9, 9)
                expP(u, false, "次の式を展開せよ。\n(x${sg(a)})^2", pMul(poly(a, 1), poly(a, 1))) }
            2 -> { val a = ri(2, 9)
                expP(u, false, "次の式を展開せよ。\n(x+$a)(x-$a)", pMul(poly(a, 1), poly(-a, 1))) }
            3 -> { val p = ri(1, 3); val q = nz(-5, 5); val r = ri(1, 3); val s = nz(-5, 5)
                expP(u, false, "次の式を展開せよ。\n(${lin(p, q)})(${lin(r, s)})", pMul(poly(q, p), poly(s, r))) }
            4 -> facP(false, 1, listOf(poly(nz(-8, 8), 1), poly(nz(-8, 8), 1)))
            5 -> { val a = ri(2, 9); facP(false, 1, listOf(poly(a, 1), poly(-a, 1))) }
            6 -> { val k = ri(2, 5); val a = nz(-6, 6); facP(false, k, listOf(poly(0, 1), poly(a, 1))) }
            7 -> { val k = ri(2, 4); facP(false, k, listOf(poly(nz(-5, 5), 1), poly(nz(-5, 5), 1))) }
            else -> { val p = ri(1, 3); val r = ri(1, 3); val q = nz(-5, 5); val s = nz(-5, 5)
                check(p * r > 1 && gcdI(p, q) == 1 && gcdI(r, s) == 1)
                facP(false, 1, listOf(poly(q, p), poly(s, r))) }
        }
        return when (ri(0, 3)) {
            0 -> { val a = ri(51, 99); val b = 100 - a
                intP(u, true, "$a^2 - $b^2 を、因数分解を利用して計算せよ。", (a - b) * 100) }
            1 -> { val n = pick(97, 98, 47, 48, 197)
                val m = if (n in 90..99) 100 - n else if (n in 40..49) 50 - n else 200 - n
                intP(u, true, "$n^2 + ${2 * m} × $n + ${m * m} の値を、因数分解を利用して計算せよ。", (n + m) * (n + m)) }
            2 -> { val a = ri(1, 5); val b = ri(1, 4)
                expP(u, true, "1辺が x m の正方形の土地がある。縦を $a m 長く、横を $b m 短くして長方形にした。この長方形の面積を x の式で表し、展開して整理せよ。", pMul(poly(a, 1), poly(-b, 1))) }
            else -> facP(true, 1, listOf(poly(ri(1, 6), 1), poly(ri(1, 9), 1)),
                "面積が次の式で表される長方形がある。縦と横の長さを x の式で表し、面積を積の形(因数分解した形)で答えよ。\n", " cm²")
        }
    }

    // ---------- 二次方程式 ----------
    private fun quad(ap: Boolean): Problem {
        val u = MUnit.QUAD
        if (!ap) return when (ri(0, 3)) {
            0 -> { val r1 = nz(-8, 8); val r2 = if (ri(0, 9) == 0) r1 else nz(-8, 8)
                val p = pMul(poly(-r1, 1), poly(-r2, 1))
                setP(u, false, "次の二次方程式を解け。(解を「2,-3」のようにカンマ区切りで、順不同)\n${pStr(p)} = 0", r1, r2) }
            1 -> { val s = sqfree.random(); val k = ri(1, 6)
                if (Random.nextBoolean()) { val k2 = ri(2, 12)
                    setP(u, false, "次の二次方程式を解け。(解を「2,-3」のようにカンマ区切りで、順不同)\nx^2 = ${k2 * k2}", k2, -k2) }
                else pmP(u, false, "次の二次方程式を解け。\nx^2 = ${k * k * s}", sq(k, s), sq(-k, s)) }
            2 -> { val p = nz(-6, 6); val s = sqfree.random(); val k = ri(1, 4)
                pmP(u, false, "次の二次方程式を解け。\n(x${sg(p)})^2 = ${k * k * s}", surd(-p, s, k), surd(-p, s, -k)) }
            else -> { val b = nz(-9, 9); val c = nz(-9, 9); val d = b * b - 4 * c
                val ks = sqf(d.toLong()); check(d > 0 && ks.second > 1L)
                val s = ks.second.toInt(); val k = ks.first.toInt()
                val half = Rat(-b.toLong(), 2)
                pmP(u, false, "次の二次方程式を解け。\n${pStr(poly(c, b, 1))} = 0",
                    Num(mapOf(1L to half, s.toLong() to Rat(k.toLong(), 2))),
                    Num(mapOf(1L to half, s.toLong() to Rat(-k.toLong(), 2)))) }
        }
        return when (ri(0, 2)) {
            0 -> { val n = ri(3, 15)
                intP(u, true, "連続する2つの正の整数があり、その積は ${n * (n + 1)} である。2つの整数のうち小さい方を求めよ。", n) }
            1 -> { val w = ri(3, 12); val a = ri(2, 7)
                intP(u, true, "縦が横より $a cm 長い長方形がある。面積は ${w * (w + a)} cm² である。横の長さを求めよ。", w) }
            else -> { val r = ri(4, 10); val r2 = -ri(1, r - 1)
                intP(u, true, "ある正の数 x について、x の2乗は、x の ${r + r2} 倍に ${-r * r2} を加えた数に等しい。x を求めよ。", r) }
        }
    }

    // ---------- 三平方の定理 ----------
    private val triples = listOf(intArrayOf(3, 4, 5), intArrayOf(5, 12, 13), intArrayOf(8, 15, 17), intArrayOf(7, 24, 25),
        intArrayOf(6, 8, 10), intArrayOf(9, 12, 15), intArrayOf(12, 16, 20), intArrayOf(15, 20, 25))

    private fun pyth(ap: Boolean): Problem {
        val u = MUnit.PYTH
        if (!ap) return when (ri(0, 3)) {
            0 -> { val t = triples.random()
                if (Random.nextBoolean())
                    intP(u, false, "直角をはさむ2辺の長さが ${t[0]} cm と ${t[1]} cm の直角三角形の、斜辺の長さを求めよ。", t[2])
                else
                    intP(u, false, "斜辺の長さが ${t[2]} cm、他の1辺の長さが ${t[0]} cm の直角三角形の、残りの1辺の長さを求めよ。", t[1]) }
            1 -> { val a = ri(1, 9); val b = ri(1, 9)
                numP(u, false, "直角をはさむ2辺の長さが $a cm と $b cm の直角三角形の、斜辺の長さを求めよ。", rt(a * a + b * b)) }
            2 -> { if (Random.nextBoolean()) { val a = ri(1, 9)
                    numP(u, false, "等しい2辺の長さが $a cm の直角二等辺三角形の、斜辺の長さを求めよ。", sq(a, 2)) }
                else { val c = ri(2, 12)
                    numP(u, false, "斜辺の長さが $c cm の直角二等辺三角形がある。等しい2辺の長さを求めよ。", Num.of(c.toLong()) / rt(2)) } }
            else -> { val a = ri(1, 9)
                numP(u, false, "3つの角が 30°, 60°, 90° の直角三角形で、最も短い辺の長さが $a cm である。斜辺ではない方の残りの辺の長さを求めよ。", sq(a, 3)) }
        }
        return when (ri(0, 4)) {
            0 -> { val t = triples.filter { it[2] <= 17 }.random()
                intP(u, true, "長さ ${t[2]} m のはしごを、壁から ${t[0]} m はなして地面に立てかけた。はしごの先は地面から何 m の高さにあるか。", t[1]) }
            1 -> { val bx = if (Random.nextBoolean()) listOf(intArrayOf(1, 2, 2), intArrayOf(2, 3, 6), intArrayOf(2, 4, 4), intArrayOf(1, 4, 8)).random()
                else intArrayOf(ri(1, 6), ri(1, 6), ri(1, 6))
                numP(u, true, "縦 ${bx[0]} cm、横 ${bx[1]} cm、高さ ${bx[2]} cm の直方体の、対角線の長さを求めよ。", rt(bx[0] * bx[0] + bx[1] * bx[1] + bx[2] * bx[2])) }
            2 -> { val x1 = ri(-5, 5); val y1 = ri(-5, 5); val x2 = ri(-5, 5); val y2 = ri(-5, 5)
                val dx = x2 - x1; val dy = y2 - y1; check(dx != 0 || dy != 0)
                numP(u, true, "座標平面上の2点 A($x1, $y1), B($x2, $y2) の間の距離を求めよ。", rt(dx * dx + dy * dy)) }
            3 -> { val rh = if (Random.nextBoolean()) pick(intArrayOf(3, 4), intArrayOf(5, 12), intArrayOf(6, 8), intArrayOf(8, 15))
                else intArrayOf(ri(1, 8), ri(1, 8))
                numP(u, true, "底面の半径が ${rh[0]} cm、高さが ${rh[1]} cm の円錐の、母線の長さを求めよ。", rt(rh[0] * rh[0] + rh[1] * rh[1])) }
            else -> { val a = ri(2, 12)
                numP(u, true, "1辺の長さが $a cm の正三角形の、高さを求めよ。", Num(mapOf(3L to Rat(a.toLong(), 2)))) }
        }
    }

    // ---------- 円周角 ----------
    private fun circle(ap: Boolean): Problem {
        val u = MUnit.CIRCLE
        if (!ap) return when (ri(0, 4)) {
            0 -> { val a = ri(10, 85)
                intP(u, false, "円 O の周上に3点 A, B, C がある。弧 AB(点 C を含まない方)に対する中心角 ∠AOB が ${2 * a}° のとき、円周角 ∠ACB は何度か。", a) }
            1 -> { val a = ri(15, 80)
                intP(u, false, "円 O の周上に3点 A, B, C がある。弧 AB(点 C を含まない方)に対する円周角 ∠ACB が ${a}° のとき、中心角 ∠AOB は何度か。", 2 * a) }
            2 -> { val a = ri(20, 70)
                intP(u, false, "線分 AB は円 O の直径で、点 C は円周上の A, B と異なる点である。∠CAB = ${a}° のとき、∠ABC は何度か。", 90 - a) }
            3 -> { val a = ri(50, 130)
                intP(u, false, "円に内接する四角形 ABCD で、∠ABC = ${a}° のとき、∠ADC は何度か。", 180 - a) }
            else -> { val a = ri(20, 80)
                intP(u, false, "円周上に4点 A, B, C, D がこの順に並んでいる。∠ABD = ${a}° のとき、∠ACD は何度か。", a) }
        }
        return when (ri(0, 2)) {
            0 -> { val a = ri(20, 70); val c = ri(20, 70)
                intP(u, true, "円周上に4点 A, B, C, D がこの順に並び、弦 AC と弦 BD が点 P で交わっている。∠ABD = ${a}°、∠BDC = ${c}° のとき、∠APD は何度か。", a + c) }
            1 -> { val a = ri(20, 70)
                intP(u, true, "円 O の周上に3点 A, B, C があり、∠BAC = ${a}° である。∠OBC は何度か。", 90 - a) }
            else -> { val n = pick(5, 6, 9, 10, 12, 15, 18)
                intP(u, true, "円周を $n 等分する点のうち、隣り合う2点を P, Q とする。残りの点の1つを R とするとき、∠PRQ は何度か。", 180 / n) }
        }
    }
}

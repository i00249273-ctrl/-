package com.example.mathalarm

import kotlin.math.abs

class MathErr(msg: String) : Exception(msg)

fun gcd(a: Long, b: Long): Long {
    var x = abs(a)
    var y = abs(b)
    while (y != 0L) { val t = x % y; x = y; y = t }
    return x
}

fun lcm(a: Long, b: Long): Long = a / gcd(a, b) * b

/** 有理数(常に約分済み) */
class Rat(n0: Long, d0: Long = 1L) {
    val n: Long
    val d: Long

    init {
        if (d0 == 0L) throw MathErr("0で割っています")
        var g = gcd(n0, d0)
        if (g == 0L) g = 1L
        val s = if (d0 < 0) -1L else 1L
        n = s * n0 / g
        d = s * d0 / g
    }

    operator fun plus(o: Rat) = Rat(n * o.d + o.n * d, d * o.d)
    operator fun minus(o: Rat) = Rat(n * o.d - o.n * d, d * o.d)
    operator fun times(o: Rat) = Rat(n * o.n, d * o.d)
    operator fun div(o: Rat) = Rat(n * o.d, d * o.n)
    operator fun unaryMinus() = Rat(-n, d)
    val isInt: Boolean get() = d == 1L
    val isZero: Boolean get() = n == 0L

    override fun equals(other: Any?) = other is Rat && n == other.n && d == other.d
    override fun hashCode() = (n * 31 + d).hashCode()
    override fun toString() = if (d == 1L) "$n" else "$n/$d"
}

/** x = c^2 * s (s は平方因子なし) と分けて (c, s) を返す */
fun sqf(x: Long): Pair<Long, Long> {
    var c = 1L
    var s = x
    var i = 2L
    while (i * i <= s) {
        while (s % (i * i) == 0L) { s /= i * i; c *= i }
        i++
    }
    return Pair(c, s)
}

/** 有理数 + 有理数×√(平方因子なしの整数) の和。キーが根号の中身(1は有理数部分) */
class Num(m0: Map<Long, Rat>) {
    val m: Map<Long, Rat> = m0.filterValues { !it.isZero }

    operator fun plus(o: Num): Num {
        val r = HashMap<Long, Rat>(m)
        for ((k, v) in o.m) r[k] = (r[k] ?: Rat(0)) + v
        return Num(r)
    }

    operator fun unaryMinus() = Num(m.mapValues { -it.value })
    operator fun minus(o: Num) = this + (-o)

    operator fun times(o: Num): Num {
        val r = HashMap<Long, Rat>()
        for ((k1, v1) in m) for ((k2, v2) in o.m) {
            val cs = sqf(k1 * k2)
            r[cs.second] = (r[cs.second] ?: Rat(0)) + v1 * v2 * Rat(cs.first)
        }
        return Num(r)
    }

    fun inv(): Num {
        if (m.isEmpty()) throw MathErr("0で割っています")
        if (m.size != 1) throw MathErr("分母が根号の和になる式は扱えません")
        val e = m.entries.first()
        return Num(mapOf(e.key to Rat(1) / (e.value * Rat(e.key))))
    }

    operator fun div(o: Num) = this * o.inv()

    val isRational: Boolean get() = m.keys.all { it == 1L }
    val rat: Rat get() = m[1L] ?: Rat(0)

    override fun equals(other: Any?) = other is Num && m == other.m
    override fun hashCode() = m.hashCode()

    companion object {
        fun of(n: Long) = Num(mapOf(1L to Rat(n)))
        fun of(r: Rat) = Num(mapOf(1L to r))
        fun root(r: Rat): Num {
            if (r.n < 0) throw MathErr("負の数の平方根は扱えません")
            if (r.n == 0L) return Num(emptyMap())
            val cs = sqf(r.n * r.d)
            return Num(mapOf(cs.second to Rat(cs.first, r.d)))
        }
    }
}

fun powNum(b: Num, e: Int): Num {
    if (e < 0) return powNum(b.inv(), -e)
    if (e > 12) throw MathErr("指数が大きすぎます")
    var r = Num.of(1L)
    repeat(e) { r = r * b }
    return r
}

// ---------- 多項式(x の1変数、係数は昇べきの順) ----------
typealias Poly = List<Rat>

fun pTrim(p: Poly): Poly {
    var e = p.size
    while (e > 0 && p[e - 1].isZero) e--
    return p.subList(0, e)
}

fun pConst(r: Rat): Poly = pTrim(listOf(r))

fun pAdd(a: Poly, b: Poly): Poly {
    val n = maxOf(a.size, b.size)
    return pTrim(List(n) { (a.getOrNull(it) ?: Rat(0)) + (b.getOrNull(it) ?: Rat(0)) })
}

fun pNeg(a: Poly): Poly = a.map { -it }

fun pMul(a: Poly, b: Poly): Poly {
    if (a.isEmpty() || b.isEmpty()) return emptyList()
    val r = MutableList(a.size + b.size - 1) { Rat(0) }
    for (i in a.indices) for (j in b.indices) r[i + j] = r[i + j] + a[i] * b[j]
    return pTrim(r)
}

fun pPow(a: Poly, e: Int): Poly {
    if (e < 0) throw MathErr("負の指数は扱えません")
    if (e > 8) throw MathErr("指数が大きすぎます")
    var r = pConst(Rat(1))
    repeat(e) { r = pMul(r, a) }
    return r
}

/** 標準形の文字列(次数の高い順。例: x^2+2x+1)。係数は整数のみ想定 */
fun pStr(p: Poly): String {
    if (p.isEmpty()) return "0"
    val sb = StringBuilder()
    for (i in p.indices.reversed()) {
        val c = p[i]
        if (c.isZero) continue
        val v = c.n
        if (sb.isNotEmpty()) sb.append(if (v > 0) "+" else "-") else if (v < 0) sb.append("-")
        val a = abs(v)
        if (i == 0) sb.append(a) else {
            if (a != 1L) sb.append(a)
            sb.append("x")
            if (i > 1) sb.append("^").append(i)
        }
    }
    return sb.toString()
}

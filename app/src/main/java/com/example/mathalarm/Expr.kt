package com.example.mathalarm

sealed class N {
    class I(val v: Long) : N()
    class V(val c: Char) : N()
    class Ng(val a: N) : N()
    class Ad(val a: N, val b: N) : N()
    class Sb(val a: N, val b: N) : N()
    class Ml(val a: N, val b: N) : N()
    class Dv(val a: N, val b: N) : N()
    class Pw(val a: N, val e: N) : N()
    class Rt(val a: N) : N()
}

/** 数字・x・y・+ - * / ^ ( ) √ を読む。「2x」「3(x+1)」「2√3」のような×の省略に対応 */
class Parser(private val s: String) {
    private var i = 0

    private fun peek(): Char? = if (i < s.length) s[i] else null

    fun parseAll(): N {
        val n = expr()
        if (i < s.length) throw MathErr("式の形がおかしいです")
        return n
    }

    private fun expr(): N {
        var l = term()
        while (true) {
            val c = peek()
            if (c == '+') { i++; l = N.Ad(l, term()) }
            else if (c == '-') { i++; l = N.Sb(l, term()) }
            else return l
        }
    }

    private fun startsAtom(c: Char?) = c != null && (c.isDigit() || c == 'x' || c == 'y' || c == '(' || c == '√')

    private fun term(): N {
        var l = unary()
        while (true) {
            val c = peek()
            if (c == '*') { i++; l = N.Ml(l, unary()) }
            else if (c == '/') { i++; l = N.Dv(l, unary()) }
            else if (startsAtom(c)) { l = N.Ml(l, unary()) }
            else return l
        }
    }

    private fun unary(): N {
        val c = peek()
        if (c == '-') { i++; return N.Ng(unary()) }
        if (c == '+') { i++; return unary() }
        return power()
    }

    private fun power(): N {
        val b = atom()
        if (peek() == '^') {
            i++
            val e = if (peek() == '-') { i++; N.Ng(expAtom()) } else expAtom()
            return N.Pw(b, e)
        }
        return b
    }

    private fun expAtom(): N {
        val c = peek()
        if (c != null && c.isDigit()) return number()
        if (c == '(') { i++; val e = expr(); expect(')'); return e }
        throw MathErr("指数の形がおかしいです")
    }

    private fun number(): N {
        val st = i
        while (i < s.length && s[i].isDigit()) i++
        if (i - st > 9) throw MathErr("数が大きすぎます")
        return N.I(s.substring(st, i).toLong())
    }

    private fun atom(): N {
        val c = peek() ?: throw MathErr("式が途中で終わっています")
        if (c.isDigit()) return number()
        if (c == 'x' || c == 'y') { i++; return N.V(c) }
        if (c == '(') { i++; val e = expr(); expect(')'); return e }
        if (c == '√') { i++; return N.Rt(rootArg()) }
        throw MathErr("「$c」はここでは使えません")
    }

    private fun rootArg(): N {
        val c = peek() ?: throw MathErr("√の中が空です")
        if (c.isDigit()) return number()
        if (c == '(') { i++; val e = expr(); expect(')'); return e }
        if (c == 'x' || c == 'y') { i++; return N.V(c) }
        if (c == '√') { i++; return N.Rt(rootArg()) }
        throw MathErr("√の中が空です")
    }

    private fun expect(ch: Char) {
        if (peek() != ch) throw MathErr("括弧が閉じていません")
        i++
    }
}

fun evalInt(n: N): Int {
    val v = evalNum(n)
    if (!v.isRational || !v.rat.isInt || v.rat.n < -100L || v.rat.n > 100L) throw MathErr("指数は小さな整数にしてください")
    return v.rat.n.toInt()
}

fun evalNum(n: N): Num = when (n) {
    is N.I -> Num.of(n.v)
    is N.V -> throw MathErr("ここでは文字は使えません")
    is N.Ng -> -evalNum(n.a)
    is N.Ad -> evalNum(n.a) + evalNum(n.b)
    is N.Sb -> evalNum(n.a) - evalNum(n.b)
    is N.Ml -> evalNum(n.a) * evalNum(n.b)
    is N.Dv -> evalNum(n.a) / evalNum(n.b)
    is N.Pw -> powNum(evalNum(n.a), evalInt(n.e))
    is N.Rt -> {
        val a = evalNum(n.a)
        if (!a.isRational) throw MathErr("この形の根号は扱えません")
        Num.root(a.rat)
    }
}

fun evalPoly(n: N): Poly = when (n) {
    is N.I -> pConst(Rat(n.v))
    is N.V -> if (n.c == 'x') listOf(Rat(0), Rat(1)) else throw MathErr("文字は x だけ使えます")
    is N.Ng -> pNeg(evalPoly(n.a))
    is N.Ad -> pAdd(evalPoly(n.a), evalPoly(n.b))
    is N.Sb -> pAdd(evalPoly(n.a), pNeg(evalPoly(n.b)))
    is N.Ml -> pMul(evalPoly(n.a), evalPoly(n.b))
    is N.Dv -> {
        val d = evalPoly(n.b)
        if (d.size != 1) throw MathErr("文字では割れません")
        evalPoly(n.a).map { it / d[0] }
    }
    is N.Pw -> pPow(evalPoly(n.a), evalInt(n.e))
    is N.Rt -> throw MathErr("ここでは根号は使えません")
}

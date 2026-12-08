package com.example.mathalarm

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class RingActivity : Activity() {
    private lateinit var tvInfo: TextView
    private lateinit var tvTag: TextView
    private lateinit var tvProb: TextView
    private lateinit var tvAns: TextView
    private lateinit var tvMsg: TextView
    private var prob: Problem? = null
    private val input = StringBuilder()
    private var streak = 0
    private var need = 3
    private var practice = false

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        practice = intent.getBooleanExtra("practice", false)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        need = Prefs.need(this)
        buildUi()
        nextProblem()
    }

    private fun buildUi() {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(12), dp(12), dp(12), dp(12))
        root.setBackgroundColor(Color.WHITE)

        tvInfo = TextView(this); tvInfo.textSize = 14f; tvInfo.setTextColor(Color.DKGRAY)
        tvTag = TextView(this); tvTag.textSize = 13f; tvTag.setTextColor(Color.rgb(0, 90, 160))
        tvProb = TextView(this); tvProb.textSize = 20f; tvProb.setTextColor(Color.BLACK)
        tvProb.setPadding(0, dp(8), 0, dp(8))
        val sv = ScrollView(this)
        sv.addView(tvProb)
        tvAns = TextView(this); tvAns.textSize = 26f; tvAns.setTextColor(Color.BLACK)
        tvAns.setBackgroundColor(Color.rgb(235, 240, 245))
        tvAns.setPadding(dp(10), dp(8), dp(10), dp(8))
        tvMsg = TextView(this); tvMsg.textSize = 14f
        tvMsg.setPadding(0, dp(4), 0, dp(4))

        root.addView(tvInfo)
        root.addView(tvTag)
        root.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(tvAns)
        root.addView(tvMsg)
        root.addView(keyboard())
        setContentView(root)
    }

    private fun keyboard(): LinearLayout {
        val rows = listOf(
            listOf("7", "8", "9", "(", ")", "⌫"),
            listOf("4", "5", "6", "×", "/", "^"),
            listOf("1", "2", "3", "+", "-", "√"),
            listOf("0", "x", "C", ",", "±", "決定")
        )
        val kb = LinearLayout(this)
        kb.orientation = LinearLayout.VERTICAL
        for (r in rows) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            for (k in r) {
                val bt = Button(this)
                bt.text = k
                bt.textSize = 18f
                bt.isAllCaps = false
                bt.setOnClickListener { onKey(k) }
                val lp = LinearLayout.LayoutParams(0, dp(54), 1f)
                lp.setMargins(dp(2), dp(2), dp(2), dp(2))
                row.addView(bt, lp)
            }
            kb.addView(row)
        }
        return kb
    }

    private fun onKey(k: String) {
        when (k) {
            "⌫" -> if (input.isNotEmpty()) input.setLength(input.length - 1)
            "C" -> input.setLength(0)
            "決定" -> { submit(); return }
            "×" -> if (input.length < 60) input.append('*')
            else -> if (input.length < 60) input.append(k)
        }
        refresh()
    }

    private fun refresh() {
        tvAns.text = pretty(input.toString()) + "▏"
    }

    private fun msg(t: String, ok: Boolean) {
        tvMsg.text = t
        tvMsg.setTextColor(if (ok) Color.rgb(0, 130, 60) else Color.rgb(200, 40, 40))
    }

    private fun nextProblem() {
        val p = Gen.next({ Prefs.weight(this, it) }, Prefs.appliedPct(this))
        prob = p
        input.setLength(0)
        tvInfo.text = "連続正解 $streak / $need" + (if (practice) "(練習)" else "")
        tvTag.text = "【${p.unit.label}・${if (p.applied) "応用" else "基本"}】【${tagOf(p.kind)}】"
        tvProb.text = pretty(p.text)
        refresh()
    }

    private fun submit() {
        val p = prob ?: return
        val v = judge(p, input.toString())
        when (v.res) {
            Res.OK -> {
                streak++
                if (streak >= need) { finishAlarm(); return }
                msg("正解! あと ${need - streak} 問", true)
                nextProblem()
            }
            Res.WRONG -> {
                streak = 0
                msg("不正解… 答えは ${pretty(answerText(p))} でした。新しい問題です", false)
                nextProblem()
            }
            Res.FORM -> msg("値は合っています。" + v.msg, false)
            Res.ERR -> msg(v.msg, false)
        }
        refresh()
    }

    private fun finishAlarm() {
        if (!practice) stopService(Intent(this, AlarmService::class.java))
        Toast.makeText(this, if (practice) "練習おわり" else "アラームを止めました", Toast.LENGTH_SHORT).show()
        finish()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (practice) super.onBackPressed() else msg("問題を解くまで戻れません", false)
    }
}

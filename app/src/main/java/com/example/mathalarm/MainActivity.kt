package com.example.mathalarm

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var tvStatus: TextView
    private lateinit var etMin: EditText
    private val h = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() { updateStatus(); h.postDelayed(this, 1000) }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun label(t: String, size: Float = 16f): TextView {
        val tv = TextView(this)
        tv.text = t
        tv.textSize = size
        tv.setPadding(0, dp(10), 0, dp(4))
        return tv
    }

    private fun btn(t: String, f: () -> Unit): Button {
        val b = Button(this)
        b.text = t
        b.setOnClickListener { f() }
        return b
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(16), dp(16), dp(16), dp(24))

        root.addView(label("数学アラーム", 24f))
        root.addView(label("何分後に鳴らす?"))
        etMin = EditText(this)
        etMin.inputType = InputType.TYPE_CLASS_NUMBER
        etMin.setText("10")
        root.addView(etMin)

        val row = LinearLayout(this)
        val lp = { LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
        row.addView(btn("開始") { start() }, lp())
        row.addView(btn("取消") { Alarms.cancel(this); updateStatus() }, lp())
        row.addView(btn("練習") {
            startActivity(Intent(this, RingActivity::class.java).putExtra("practice", true))
        }, lp())
        root.addView(row)

        tvStatus = label("", 15f)
        root.addView(tvStatus)

        root.addView(label("出題する単元"))
        for (u in MUnit.values()) root.addView(unitRow(u))

        root.addView(seekRow({ "応用問題の割合: ${it * 10}%" }, 10, Prefs.appliedPct(this) / 10) {
            Prefs.setAppliedPct(this, it * 10)
        })
        root.addView(seekRow({ "止めるのに必要な連続正解数: ${it + 1}問" }, 9, Prefs.need(this) - 1) {
            Prefs.setNeed(this, it + 1)
        })

        val cb = CheckBox(this)
        cb.text = "最大音量で鳴らす"
        cb.isChecked = Prefs.maxVol(this)
        cb.setOnCheckedChangeListener { _, v -> Prefs.setMaxVol(this, v) }
        root.addView(cb)

        val sv = ScrollView(this)
        sv.addView(root)
        setContentView(sv)
    }

    private fun unitRow(u: MUnit): LinearLayout {
        val row = LinearLayout(this)
        row.gravity = Gravity.CENTER_VERTICAL
        val tv = TextView(this)
        tv.text = u.label
        tv.textSize = 16f
        row.addView(tv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val sp = Spinner(this)
        sp.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item,
            arrayOf("出さない", "少なめ", "普通", "多め"))
        sp.setSelection(Prefs.weight(this, u))
        sp.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                Prefs.setWeight(this@MainActivity, u, pos)
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        row.addView(sp)
        return row
    }

    private fun seekRow(title: (Int) -> String, mx: Int, ini: Int, save: (Int) -> Unit): LinearLayout {
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        val tv = label(title(ini))
        val sb = SeekBar(this)
        sb.max = mx
        sb.progress = ini
        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                tv.text = title(p)
                save(p)
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        col.addView(tv)
        col.addView(sb)
        return col
    }

    private fun start() {
        val m = etMin.text.toString().toIntOrNull()
        if (m == null || m < 1 || m > 1440) {
            Toast.makeText(this, "1〜1440 の分数を入れてください", Toast.LENGTH_SHORT).show()
            return
        }
        if (Build.VERSION.SDK_INT >= 34) {
            val nm = getSystemService(NotificationManager::class.java)
            if (!nm.canUseFullScreenIntent()) {
                Toast.makeText(this, "「全画面通知」を許可してください", Toast.LENGTH_LONG).show()
                try {
                    startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                        Uri.parse("package:$packageName")))
                } catch (e: Exception) { }
            }
        }
        Alarms.schedule(this, System.currentTimeMillis() + m * 60_000L)
        updateStatus()
    }

    private fun updateStatus() {
        val t = Prefs.target(this)
        val now = System.currentTimeMillis()
        if (t > now) {
            val s = (t - now) / 1000
            val at = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(t))
            tvStatus.text = "残り %d:%02d(%s に鳴ります)".format(s / 60, s % 60, at)
        } else {
            tvStatus.text = "タイマーは動いていません"
        }
    }

    override fun onResume() { super.onResume(); h.post(tick) }
    override fun onPause() { super.onPause(); h.removeCallbacks(tick) }
}

package com.example.mathalarm

import android.content.Context

object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("math_alarm", Context.MODE_PRIVATE)

    /** 0=出さない 1=少なめ 2=普通 3=多め */
    fun weight(c: Context, u: MUnit): Int = sp(c).getInt("w_" + u.name, 2)
    fun setWeight(c: Context, u: MUnit, v: Int) { sp(c).edit().putInt("w_" + u.name, v).apply() }

    fun appliedPct(c: Context): Int = sp(c).getInt("applied", 30)
    fun setAppliedPct(c: Context, v: Int) { sp(c).edit().putInt("applied", v).apply() }

    fun need(c: Context): Int = sp(c).getInt("need", 3)
    fun setNeed(c: Context, v: Int) { sp(c).edit().putInt("need", v).apply() }

    fun maxVol(c: Context): Boolean = sp(c).getBoolean("maxvol", true)
    fun setMaxVol(c: Context, v: Boolean) { sp(c).edit().putBoolean("maxvol", v).apply() }

    fun target(c: Context): Long = sp(c).getLong("target", 0L)
    fun setTarget(c: Context, v: Long) { sp(c).edit().putLong("target", v).apply() }
}

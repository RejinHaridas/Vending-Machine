package com.example.myapplication

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

object SlotHealth {
    private var prefs: SharedPreferences? = null
    private var faulty by mutableStateOf<Set<String>>(emptySet())   // Compose observes this

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences("slot_health", Context.MODE_PRIVATE)
        prefs = p
        faulty = p.getStringSet("faulty", emptySet())?.toSet() ?: emptySet()
    }

    private fun key(motor: Int, slot: Int) = String.format(Locale.US, "M%02dS%02d", motor, slot)

    fun isFaulty(motor: Int, slot: Int) = key(motor, slot) in faulty
    fun markFaulty(motor: Int, slot: Int) = update(faulty + key(motor, slot))   // under maintenance
    fun clear(motor: Int, slot: Int) = update(faulty - key(motor, slot))        // operator, after checking
    fun clearAll() = update(emptySet())

    private fun update(s: Set<String>) {
        prefs?.edit()?.putStringSet("faulty", s.toSet())?.apply()
        faulty = s
    }
}
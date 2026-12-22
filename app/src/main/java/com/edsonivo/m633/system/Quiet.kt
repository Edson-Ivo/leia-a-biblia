package com.edsonivo.m633.system

import android.app.NotificationManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.edsonivo.m633.app
import com.edsonivo.m633.core.QuietRules
import java.time.LocalDate

/**
 * Não perturbe durante a leitura do dia.
 * Guarda o modo de interrupção de antes e devolve esse modo na confirmação ou à meia-noite.
 */
object Quiet {
    private const val PREFS = "m633-dnd"

    fun hasAccess(context: Context): Boolean =
        manager(context).isNotificationPolicyAccessGranted

    /** Abre o app da Bíblia e, se o dia ainda não foi confirmado, liga o Não perturbe. */
    fun openBible(context: Context, pkg: String): Boolean {
        if (!Apps.open(context, pkg)) return false
        beginForReading(context)
        return true
    }

    fun beginForReading(context: Context) {
        reconcile(context)
        val store = context.app.store
        val today = store.today()
        val confirmed = store.state.value.lastCompleted == today
        if (!QuietRules.shouldStart(confirmed)) return
        if (!hasAccess(context)) {
            prefs(context).edit().putBoolean("missed", true).commit()
            toast(context, "O Não perturbe não pôde ser ligado. Falta o acesso à política de notificação.")
            return
        }
        val prefs = prefs(context)
        val already = prefs.getBoolean("active", false) && prefs.getString("day", null) == today.toString()
        if (!already) {
            val current = manager(context).currentInterruptionFilter
            val previous = if (current == NotificationManager.INTERRUPTION_FILTER_UNKNOWN) {
                NotificationManager.INTERRUPTION_FILTER_ALL
            } else {
                current
            }
            prefs.edit()
                .putBoolean("active", true)
                .putString("day", today.toString())
                .putInt("previous", previous)
                .putBoolean("missed", false)
                .commit()
        }
        if (!applyNone(context)) {
            prefs.edit().putBoolean("active", false).putBoolean("missed", true).commit()
            toast(context, "O Não perturbe não pôde ser ligado.")
        }
    }

    /** Confere a sessão. Mantém o Não perturbe se a leitura de hoje ainda não foi confirmada. */
    fun reconcile(context: Context) {
        val prefs = prefs(context)
        if (!prefs.getBoolean("active", false)) return
        val store = context.app.store
        val today = store.today()
        val day = prefs.getString("day", null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val confirmed = store.state.value.lastCompleted == today
        if (QuietRules.holding(day, confirmed, today)) {
            if (hasAccess(context)) applyNone(context)
            return
        }
        restore(context)
    }

    fun holding(context: Context): Boolean {
        val prefs = prefs(context)
        if (!prefs.getBoolean("active", false)) return false
        val store = context.app.store
        val today = store.today()
        val day = prefs.getString("day", null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        return QuietRules.holding(day, store.state.value.lastCompleted == today, today)
    }

    fun missed(context: Context): Boolean =
        prefs(context).getBoolean("missed", false) && context.app.store.state.value.lastCompleted != context.app.store.today()

    private fun restore(context: Context) {
        val prefs = prefs(context)
        if (!hasAccess(context)) return
        val previous = prefs.getInt("previous", NotificationManager.INTERRUPTION_FILTER_ALL)
        val restored = runCatching {
            manager(context).setInterruptionFilter(previous)
            true
        }.getOrDefault(false)
        if (restored) prefs.edit().clear().commit()
    }

    private fun applyNone(context: Context): Boolean = runCatching {
        manager(context).setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_NONE)
        true
    }.getOrDefault(false)

    private fun manager(context: Context) =
        context.getSystemService(NotificationManager::class.java)

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun toast(context: Context, text: String) {
        val app = context.applicationContext
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(app, text, Toast.LENGTH_LONG).show()
        }
    }
}

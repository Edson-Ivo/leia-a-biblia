package com.edsonivo.m633.core

import java.time.LocalDate

/** Quando a sessão de leitura ainda segura o Não perturbe. Sem dependência de Android. */
object QuietRules {
    fun shouldStart(confirmedToday: Boolean): Boolean = !confirmedToday

    /** A sessão vale só no dia em que começou, e só enquanto a leitura não foi confirmada. */
    fun holding(sessionDay: LocalDate?, confirmedToday: Boolean, today: LocalDate): Boolean =
        sessionDay == today && !confirmedToday
}

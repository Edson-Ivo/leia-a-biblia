package com.edsonivo.m633.core

import android.app.backup.BackupManager
import android.content.Context
import android.content.SharedPreferences
import com.edsonivo.m633.system.Permissions
import com.edsonivo.m633.system.Usage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Preferências neste aparelho. A meta, a sequência e o tempo na Bíblia também entram no backup do Android. */
class Store(private val context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("m633", Context.MODE_PRIVATE)

    /** Só a meta, a sequência e o tempo na Bíblia. É o arquivo que o backup do Android leva. */
    private val progress: SharedPreferences =
        context.getSharedPreferences("m633-progress", Context.MODE_PRIVATE)

    private var lastBibleNote = 0L

    private val _state = MutableStateFlow(read())
    val state: StateFlow<AppState> = _state.asStateFlow()

    fun zone(): ZoneId = ZoneId.systemDefault()
    fun now(): Instant = Instant.now()
    fun today(): LocalDate = LocalDate.ofInstant(now(), zone())

    /** Lê de novo a data local e aplica as regras do dia antes de devolver. */
    @Synchronized
    fun fresh(): AppState {
        val next = absorb(DayRules.reconcile(_state.value, today()))
        if (next != _state.value) write(next)
        return _state.value
    }

    fun status(): DayStatus = DayRules.status(fresh(), today(), now().toEpochMilli())

    @Synchronized
    fun update(block: (AppState) -> AppState) {
        val base = absorb(DayRules.reconcile(_state.value, today()))
        write(block(base))
    }

    private fun write(s: AppState) {
        prefs.edit()
            .putBoolean("onboarded", s.onboarded)
            .putString("biblePackage", s.biblePackage)
            .putString("bibleLabel", s.bibleLabel)
            .putStringSet("blocked", s.blocked)
            .putString("theme", s.theme.name)
            .putInt("minReadMinutes", s.minReadMinutes)
            .putString("lastCompleted", s.lastCompleted?.toString())
            .putInt("streak", s.streak)
            .putInt("best", s.best)
            .putLong("silenceUntil", s.silenceUntil ?: -1L)
            .putString("silenceDate", s.silenceDate?.toString())
            .putInt("lastCustomMinutes", s.lastCustomMinutes ?: -1)
            .putInt("lastSeenStage", s.lastSeenStage)
            .putInt("talkIndex", s.talkIndex)
            .putInt("pendingCelebration", s.pendingCelebration)
            .putString("sheepDay", s.sheepDay?.toString())
            .putInt("sheepPick", s.sheepPick)
            .putFloat("sheepX", s.sheepX)
            .putFloat("sheepY", s.sheepY)
            .putLong("bibleMinutes", s.bibleMinutes)
            .putString("bibleMinutesDay", s.bibleMinutesDay?.toString())
            .putInt("bibleMinutesToday", s.bibleMinutesToday)
            .commit()
        val before = readProgress(progress)
        writeProgress(s)
        _state.value = s
        if (progressChanged(before, s)) runCatching { BackupManager(context).dataChanged() }
    }

    /** Soma o tempo no app da Bíblia, inclusive dias recentes em que o M 6:33 não foi aberto. */
    private fun absorb(state: AppState): AppState {
        val pkg = state.biblePackage ?: return state
        if (!Permissions.hasUsage(context)) return state
        val today = today()
        val nowMs = System.currentTimeMillis()
        if (nowMs - lastBibleNote < 60_000L && state.bibleMinutesDay == today) return state
        lastBibleNote = nowMs
        val from = state.bibleMinutesDay?.let { start ->
            if (ChronoUnit.DAYS.between(start, today) > 14) today else start
        } ?: today.minusDays(14)
        var next = state
        var day = from
        while (!day.isAfter(today)) {
            val ms = Usage.foregroundOnDay(context, pkg, day, zone())
            if (ms == null) {
                if (day == today) return state
            } else {
                next = DayRules.foldBibleMinutes(next, day, (ms / 60_000L).toInt())
            }
            day = day.plusDays(1)
        }
        lastBibleNote = nowMs
        return next
    }

    private fun progressChanged(before: AppState, now: AppState): Boolean =
        before.streak != now.streak || before.best != now.best || before.lastCompleted != now.lastCompleted ||
            before.bibleMinutes != now.bibleMinutes || before.bibleMinutesDay != now.bibleMinutesDay ||
            before.bibleMinutesToday != now.bibleMinutesToday

    private fun writeProgress(s: AppState) {
        progress.edit()
            .putInt("streak", s.streak)
            .putInt("best", s.best)
            .putString("lastCompleted", s.lastCompleted?.toString())
            .putLong("bibleMinutes", s.bibleMinutes)
            .putString("bibleMinutesDay", s.bibleMinutesDay?.toString())
            .putInt("bibleMinutesToday", s.bibleMinutesToday)
            .commit()
    }

    private fun read(): AppState = AppState(
        onboarded = prefs.getBoolean("onboarded", false),
        biblePackage = prefs.getString("biblePackage", null),
        bibleLabel = prefs.getString("bibleLabel", null),
        blocked = prefs.getStringSet("blocked", emptySet())!!.toSet(),
        theme = runCatching { ThemeMode.valueOf(prefs.getString("theme", "SYSTEM")!!) }
            .getOrDefault(ThemeMode.SYSTEM),
        minReadMinutes = prefs.getInt("minReadMinutes", 5),
        lastCompleted = prefs.getString("lastCompleted", null)?.let(LocalDate::parse),
        streak = prefs.getInt("streak", 0),
        best = prefs.getInt("best", 0),
        silenceUntil = prefs.getLong("silenceUntil", -1L).takeIf { it > 0 },
        silenceDate = prefs.getString("silenceDate", null)?.let(LocalDate::parse),
        lastCustomMinutes = prefs.getInt("lastCustomMinutes", -1).takeIf { it > 0 },
        lastSeenStage = prefs.getInt("lastSeenStage", 0),
        talkIndex = prefs.getInt("talkIndex", 0),
        pendingCelebration = prefs.getInt("pendingCelebration", 0),
        sheepDay = prefs.getString("sheepDay", null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        sheepPick = prefs.getInt("sheepPick", 0),
        sheepX = prefs.getFloat("sheepX", 0f).coerceIn(0f, 1f),
        sheepY = prefs.getFloat("sheepY", 1f).coerceIn(0f, 1f),
        bibleMinutes = prefs.getLong("bibleMinutes", 0),
        bibleMinutesDay = prefs.getString("bibleMinutesDay", null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        bibleMinutesToday = prefs.getInt("bibleMinutesToday", 0),
    ).let { DayRules.keepProgress(it, readProgress(progress)) }

    private fun readProgress(source: SharedPreferences): AppState = AppState(
        streak = source.getInt("streak", 0),
        best = source.getInt("best", 0),
        lastCompleted = source.getString("lastCompleted", null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        bibleMinutes = source.getLong("bibleMinutes", 0),
        bibleMinutesDay = source.getString("bibleMinutesDay", null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        bibleMinutesToday = source.getInt("bibleMinutesToday", 0),
    )
}

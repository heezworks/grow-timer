package app.sn62kr.grow.core.stats

import app.sn62kr.grow.core.model.Session
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

enum class Span { WEEK, MONTH }

/**
 * 한 주·한 달 돌아보기(재설계 보고서 "보상" ③, D60 ⑤를 되살림).
 * 내려가는 숫자는 담지 않는다 — 지난번과 견주지 않고, 이번에 쌓인 것만 보여 준다.
 */
data class Recap(
    val span: Span,
    val from: LocalDate,
    val to: LocalDate,
    val totalSec: Long,
    val days: Int,
    val sessions: Int,
    /** 활동 id → 그 기간의 합(초), 많은 순. */
    val perActivity: List<Pair<String, Long>>,
    /** 가장 많이 보낸 날과 그날 합(초). 없으면 null. */
    val bestDay: Pair<LocalDate, Long>?,
    val longestSec: Int,
    /** 그 기간에 넘은 이정표: 활동 id → 시간. */
    val milestones: List<Pair<String, Int>>,
) {
    val isEmpty get() = totalSec == 0L

    companion object {
        /** [anchor]가 든 주(주의 시작 요일 기준) 또는 달. [offset]만큼 앞으로(1 = 지난주·지난달). */
        fun range(span: Span, anchor: LocalDate, weekStart: DayOfWeek, offset: Int = 0): Pair<LocalDate, LocalDate> = when (span) {
            Span.WEEK -> {
                val start = anchor.with(TemporalAdjusters.previousOrSame(weekStart)).minusWeeks(offset.toLong())
                start to start.plusDays(6)
            }
            Span.MONTH -> {
                val start = anchor.withDayOfMonth(1).minusMonths(offset.toLong())
                start to start.with(TemporalAdjusters.lastDayOfMonth())
            }
        }

        /** [all]은 모든 기록(이정표를 세려면 기간 앞의 누적이 필요하다). */
        fun of(span: Span, from: LocalDate, to: LocalDate, all: List<Session>): Recap {
            val inRange = all.filter { LocalDate.parse(it.localDate).let { d -> !d.isBefore(from) && !d.isAfter(to) } }
            val before = all.filter { LocalDate.parse(it.localDate).isBefore(from) }
                .groupBy { it.activityId }.mapValues { (_, l) -> l.sumOf { it.durationSec.toLong() } }
            val per = inRange.groupBy { it.activityId }.mapValues { (_, l) -> l.sumOf { it.durationSec.toLong() } }
            val byDay = inRange.groupBy { LocalDate.parse(it.localDate) }.mapValues { (_, l) -> l.sumOf { it.durationSec.toLong() } }
            val marks = per.flatMap { (id, sec) -> val b = before[id] ?: 0L; Milestones.between(b, b + sec).map { id to it } }
            return Recap(
                span, from, to,
                totalSec = per.values.sum(),
                days = byDay.count { it.value > 0 },
                sessions = inRange.size,
                perActivity = per.entries.sortedByDescending { it.value }.map { it.key to it.value },
                bestDay = byDay.maxByOrNull { it.value }?.toPair(),
                longestSec = inRange.maxOfOrNull { it.durationSec } ?: 0,
                milestones = marks.sortedByDescending { it.second },
            )
        }
    }
}

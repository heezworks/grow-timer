package app.sn62kr.grow.core.stats

/**
 * 활동마다 쌓인 시간의 이정표(재설계 보고서 "보상": 걸어 놓는 상이 아니라 쌓인 뒤에 알려 주는 인정).
 * 초반을 촘촘히 둔다 — 2일→3일은 50% 증가지만 200일→201일은 0.5%라서(Duolingo 2022 발표).
 */
object Milestones {
    val HOURS = intArrayOf(1, 5, 10, 25, 50, 100, 250, 500, 1000)

    private fun sec(h: Int) = h * 3600L

    /** before → after 사이에 넘은 이정표 가운데 가장 큰 것(시간). 없으면 null. */
    fun crossed(beforeSec: Long, afterSec: Long): Int? = between(beforeSec, afterSec).lastOrNull()

    /** before → after 사이에 넘은 이정표 전부(작은 것부터). 돌아보기가 쓴다. */
    fun between(beforeSec: Long, afterSec: Long): List<Int> = HOURS.filter { beforeSec < sec(it) && afterSec >= sec(it) }

    data class Next(val hours: Int, val leftSec: Long)

    /** 다음 이정표와 남은 시간. 1,000시간을 넘었으면 null. */
    fun next(totalSec: Long): Next? = HOURS.firstOrNull { sec(it) > totalSec }?.let { Next(it, sec(it) - totalSec) }

    /** 이미 닿은 이정표들. */
    fun reached(totalSec: Long): List<Int> = HOURS.filter { sec(it) <= totalSec }
}

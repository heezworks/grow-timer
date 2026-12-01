package pixel

import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** 올리브 화분. 단계 0(싹)~5(다 자람). 화분은 글자 격자, 나무는 씨앗으로 자라는 규칙(D23: 씨앗마다 다른 식물). */
object Olive {
    private const val POT = """
TTTTTTTTTTTTD
HTTTTTTTTTTDD
.THTTTTTTTDD.
.THTTTTTTTDD.
.THTTTTTTTDD.
..THTTTTTDD..
..THTTTTTDD..
..TTTTTTTDD..
...TTTTTDD...
"""
    const val POT_W = 13; const val POT_H = 9

    // 단계별: 줄기 높이, 줄기 굵기, 잎 수, 수관 반지름(가로, 세로), 가지 수
    private val HEIGHT = intArrayOf(2, 6, 11, 16, 21, 26)
    private val LEAVES = intArrayOf(2, 6, 14, 30, 54, 84)
    private val RX = floatArrayOf(1.5f, 3f, 5f, 8f, 11f, 14f)
    private val RY = floatArrayOf(1f, 2.5f, 4f, 6f, 8f, 10f)
    private val BRANCH = intArrayOf(0, 0, 2, 3, 4, 5)

    /** (bx, by) = 화분 바닥 가운데. */
    fun draw(p: Pix, bx: Int, by: Int, stage: Int, seed: Long, c: Palette) {
        val s = stage.coerceIn(0, 5)
        val r = Rng(seed)
        val pot = sprite(POT, mapOf('T' to c.terra, 'D' to c.terraLo, 'H' to c.skin))
        val potTop = by - POT_H
        p.blit(pot, bx - POT_W / 2, potTop + 1)
        p.hline(bx - 4, bx + 3, potTop + 1, c.soil) // 흙이 살짝 보인다

        // 줄기: 살짝 휜다. 씨앗이 휘는 쪽과 정도를 정한다
        val h = HEIGHT[s]
        val sway = (if (r.f() < 0.5f) -1 else 1) * (1f + r.f() * 2f) * (s / 5f)
        fun tx(t: Int) = bx + (sway * sin(t.toFloat() / h * PI.toFloat() * 1.1f)).roundToInt()
        for (t in 0..h) {
            val x = tx(t); val y = potTop - t
            p.set(x, y, c.wood)
            if (s >= 3 && t < h * 0.8f) p.set(x + 1, y, c.woodLo)
            if (s >= 4 && t < h * 0.45f) p.set(x - 1, y, c.wood)
        }
        val topX = tx(h); val topY = potTop - h
        val cx = topX; val cy = topY - (RY[s] * 0.45f).roundToInt()
        val rx = RX[s]; val ry = RY[s]

        // 가지 끝마다 잎 덩어리 하나. 덩어리가 모여 수관이 된다(올리브는 성기고 은빛이다)
        val tips = ArrayList<Pair<Int, Int>>()
        tips += cx to cy
        repeat(BRANCH[s]) { k ->
            val t = (h * (0.5f + 0.09f * k)).toInt().coerceAtMost(h)
            val ang = (-1f + 2f * (k + 0.2f + r.f() * 0.6f) / BRANCH[s]) * PI.toFloat() / 2 * 0.95f
            val ex = cx + (sin(ang) * rx * 0.72f).roundToInt()
            val ey = cy - (kotlin.math.cos(ang) * ry * 0.35f).roundToInt() + (kotlin.math.abs(sin(ang)) * ry * 0.35f).roundToInt()
            p.line(tx(t), potTop - t, ex, ey, c.wood)
            tips += ex to ey
        }
        val clump = if (s >= 3) 0.52f else 1f
        if (s >= 3) for ((x, y) in tips) p.ellipse(x, y, rx * clump * 0.8f, ry * clump * 0.8f, c.leafLo)
        repeat(LEAVES[s]) { n ->
            val (ox, oy) = tips[n % tips.size]
            var u: Float; var v: Float
            do { u = r.f() * 2 - 1; v = r.f() * 2 - 1 } while (u * u + v * v > 1f)
            val x = ox + (u * rx * clump).roundToInt(); val y = oy + (v * ry * clump).roundToInt()
            // 빛은 오른쪽 위에서: 오른쪽 위 잎은 은빛, 왼쪽 아래 잎은 어둡다
            val light = (u - v) * 0.5f + (ox - cx) / (rx * 3f) + (r.f() - 0.5f) * 0.8f
            val col = when { light > 0.3f -> c.leafHi; light < -0.35f -> c.leafLo; else -> c.leaf }
            when (r.i(4)) { // 올리브 잎은 좁고 길다: 2~3칸짜리 짧은 선
                0 -> { p.set(x, y, col); p.set(x + 1, y, col); p.set(x + 2, y, col) }
                1 -> { p.set(x, y, col); p.set(x + 1, y - 1, col) }
                2 -> { p.set(x, y, col); p.set(x + 1, y + 1, col) }
                else -> { p.set(x, y, col); p.set(x, y - 1, col) }
            }
        }
        if (s == 5) repeat(6) { // 다 자라면 열매
            var u: Float; var v: Float
            do { u = r.f() * 2 - 1; v = r.f() } while (u * u + v * v > 0.8f)
            p.set(cx + (u * rx).roundToInt(), cy + (v * ry).roundToInt(), c.navy)
        }
    }
}

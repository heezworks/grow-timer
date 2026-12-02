package app.sn62kr.grow.core.pixel

/**
 * 아트픽셀 캔버스(D73: 3/4 탑다운 픽셀 테라스). 앱은 이것을 정수배·최근접으로 키워 보여 준다.
 * 색은 ARGB, 0은 빈 칸. 안티에일리어싱이 없다 — 한 칸은 한 색이다. */
class Pix(val w: Int, val h: Int) {
    val d = IntArray(w * h)

    fun set(x: Int, y: Int, c: Int) { if (x in 0 until w && y in 0 until h && c != 0) d[y * w + x] = c }
    fun get(x: Int, y: Int): Int = if (x in 0 until w && y in 0 until h) d[y * w + x] else 0

    fun rect(x: Int, y: Int, rw: Int, rh: Int, c: Int) { for (j in y until y + rh) for (i in x until x + rw) set(i, j, c) }
    fun hline(x0: Int, x1: Int, y: Int, c: Int) { for (i in minOf(x0, x1)..maxOf(x0, x1)) set(i, y, c) }
    fun vline(x: Int, y0: Int, y1: Int, c: Int) { for (j in minOf(y0, y1)..maxOf(y0, y1)) set(x, j, c) }

    /** 1픽셀 선(브레젠험). */
    fun line(x0: Int, y0: Int, x1: Int, y1: Int, c: Int) = walk(x0, y0, x1, y1) { x, y -> set(x, y, c) }

    /** 굵은 선: 선을 따라 원을 찍는다. 팔다리·줄기에 쓴다. */
    fun limb(x0: Int, y0: Int, x1: Int, y1: Int, r: Float, c: Int) = walk(x0, y0, x1, y1) { x, y -> disc(x, y, r, c) }

    fun disc(cx: Int, cy: Int, r: Float, c: Int) {
        val n = r.toInt() + 1
        for (j in -n..n) for (i in -n..n) if (i * i + j * j <= r * r) set(cx + i, cy + j, c)
    }

    fun ellipse(cx: Int, cy: Int, rx: Float, ry: Float, c: Int) {
        val nx = rx.toInt() + 1; val ny = ry.toInt() + 1
        for (j in -ny..ny) for (i in -nx..nx) if ((i * i) / (rx * rx) + (j * j) / (ry * ry) <= 1f) set(cx + i, cy + j, c)
    }

    fun blit(s: Pix, x: Int, y: Int, flip: Boolean = false) {
        for (j in 0 until s.h) for (i in 0 until s.w) set(x + i, y + j, s.get(if (flip) s.w - 1 - i else i, j))
    }

    private inline fun walk(x0: Int, y0: Int, x1: Int, y1: Int, f: (Int, Int) -> Unit) {
        var x = x0; var y = y0
        val dx = kotlin.math.abs(x1 - x0); val dy = -kotlin.math.abs(y1 - y0)
        val sx = if (x0 < x1) 1 else -1; val sy = if (y0 < y1) 1 else -1
        var e = dx + dy
        while (true) {
            f(x, y)
            if (x == x1 && y == y1) break
            val e2 = 2 * e
            if (e2 >= dy) { e += dy; x += sx }
            if (e2 <= dx) { e += dx; y += sy }
        }
    }
}

/** 글자 격자로 쓴 스프라이트. '.'은 빈 칸. */
fun sprite(rows: String, legend: Map<Char, Int>): Pix {
    val lines = rows.trim('\n').lines()
    val p = Pix(lines.maxOf { it.length }, lines.size)
    lines.forEachIndexed { y, l -> l.forEachIndexed { x, ch -> if (ch != '.' && ch != ' ') p.set(x, y, legend[ch] ?: error("legend에 없는 글자 '$ch'")) } }
    return p
}

/** 씨앗 값으로 되풀이되는 난수(같은 씨앗이면 같은 그림). */

// 같은 씨앗이면 어느 기기에서나 같은 그림: StrictMath만 쓴다(design.md 4절)
internal fun sin(a: Float) = StrictMath.sin(a.toDouble()).toFloat()
internal fun cos(a: Float) = StrictMath.cos(a.toDouble()).toFloat()
internal fun sin(a: Double) = StrictMath.sin(a)
internal fun cos(a: Double) = StrictMath.cos(a)
internal fun sqrt(a: Float) = StrictMath.sqrt(a.toDouble()).toFloat()
internal fun asin(a: Float) = StrictMath.asin(a.toDouble()).toFloat()
internal fun atan2(y: Float, x: Float) = StrictMath.atan2(y.toDouble(), x.toDouble()).toFloat()
internal const val PI = Math.PI

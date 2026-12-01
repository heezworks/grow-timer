package pixel

import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.roundToInt

data class SceneInput(val seed: Long, val stage: Int, val objects: Int, val dusk: Boolean = false)

/** 정물 셋: 레모네이드 잔, 책 두 권, 카메라. 글자 격자로 쓴다. */
object Things {
    fun glass(c: Palette) = sprite("""
....r.
...r..
g..r.g
gLLrLg
gLLLLg
glLLLg
gLLLLg
.gggg.
""", mapOf('g' to c.seaHi, 'L' to c.lemon, 'l' to c.lemonLo, 'r' to c.pink))

    fun books(c: Palette) = sprite("""
.TTTTTTTT.
.wwwwwwwt.
BBBBBBBBBB
bwwwwwwwwB
BBBBBBBBBB
""", mapOf('T' to c.terra, 't' to c.terraLo, 'w' to c.white, 'B' to c.blue, 'b' to c.seaLo))

    fun camera(c: Palette) = sprite("""
..nn....
nnnnnnnn
nnnggnln
nngwwgnn
nnnggnnn
nnnnnnnn
""", mapOf('n' to c.navy, 'g' to c.seaHi, 'w' to c.white, 'l' to c.lemon))
}

/** 테라스 장면 180×120 아트픽셀. 옆에서 본 구도는 지금 그림과 같다(D57). */
object SceneArt {
    const val W = 180; const val H = 120
    private const val HORIZON = 44; private const val WALL = 60; private const val FLOOR = 74

    fun build(inp: SceneInput): Pix {
        val c = if (inp.dusk) Palette.DUSK else Palette.DAY
        val p = Pix(W, H); val r = Rng(inp.seed)

        // 하늘: 세 띠, 경계는 한 줄 체크무늬
        for (y in 0 until HORIZON) for (x in 0 until W) {
            val col = when {
                y < 14 -> c.sky0
                y <= 16 -> if (dither(x, y, y - 14)) c.sky1 else c.sky0
                y < 28 -> c.sky1
                y <= 30 -> if (dither(x, y, y - 28)) c.sky2 else c.sky1
                else -> c.sky2
            }
            p.set(x, y, col)
        }
        if (inp.dusk) p.disc(142, 38, 8f, c.sun) else p.disc(142, 15, 7f, c.sun)
        cloud(p, 14, 9, 17, c); cloud(p, 92, 21, 11, c)

        // 바다
        p.rect(0, HORIZON, W, WALL - HORIZON, c.sea)
        p.hline(0, W - 1, HORIZON, c.seaHi)
        repeat(12) { val x = r.i(W); val y = HORIZON + 3 + r.i(WALL - HORIZON - 4); p.hline(x, x + 2 + r.i(5), y, c.seaHi) }
        repeat(6) { val x = r.i(W); val y = WALL - 5 + r.i(4); p.hline(x, x + 4 + r.i(6), y, c.seaLo) }
        val bx = 108 + r.i(30) // 돛단배
        for (k in 0..4) p.hline(bx - k, bx, HORIZON - 5 + k, c.white)
        p.hline(bx - 5, bx + 2, HORIZON, c.white)

        // 회벽
        p.rect(0, WALL, W, FLOOR - WALL, c.white)
        p.rect(0, FLOOR - 2, W, 2, c.wallLo)

        // 바닥 타일: 멀수록 낮고 좁다
        p.rect(0, FLOOR, W, H - FLOOR, c.floor)
        p.hline(0, W - 1, FLOOR, c.shadow)
        val rows = intArrayOf(FLOOR, 80, 88, 99, 113, H); val gap = intArrayOf(16, 20, 26, 34, 44)
        for (k in 0 until rows.size - 1) {
            if (k > 0) p.hline(0, W - 1, rows[k], c.floorLine)
            var x = if (k % 2 == 0) gap[k] / 2 else 0
            while (x < W) { p.vline(x, rows[k] + 1, rows[k + 1] - 1, c.floorLine); x += gap[k] }
        }

        // 부겐빌레아: 왼쪽 벽 위에 쏟아진다
        val blooms = listOf(Triple(2, 60, 5f), Triple(9, 57, 4f), Triple(16, 61, 4f), Triple(5, 67, 4f), Triple(23, 59, 3f), Triple(13, 68, 3f), Triple(29, 62, 2.5f), Triple(1, 73, 3f), Triple(34, 60, 2f))
        for ((x, y, rad) in blooms) p.disc(x, y, rad, c.leafLo)                 // 잎 덩어리
        for ((x, y, rad) in blooms) repeat((rad * rad * 1.6f).toInt()) {         // 꽃
            val a = r.f() * 6.283f; val d = r.f() * rad
            val fx = x + (cos(a) * d).roundToInt(); val fy = y + (kotlin.math.sin(a) * d).roundToInt()
            val col = when (r.i(7)) { 0 -> c.leaf; 1, 2 -> c.pinkLo; else -> c.pink }
            p.set(fx, fy, col); if (col != c.leaf && r.f() < 0.5f) p.set(fx + 1, fy, col)
        }

        // 그림자(먼저 깐다)
        p.ellipse(80, 108, 38f, 2.4f, c.shadow)
        p.ellipse(132, 109, 8f, 1.5f, c.shadow)
        p.ellipse(160, 111, 10f, 2.4f, c.shadow)

        parasol(p, 70, 10, c)
        sunbedAndMe(p, c)

        // 탁자와 정물
        p.vline(131, 95, 108, c.wood); p.vline(132, 95, 108, c.woodLo)
        p.hline(126, 137, 108, c.woodLo)
        p.ellipse(132, 93, 12f, 1.6f, c.white); p.hline(122, 142, 95, c.wallLo)
        if (inp.objects >= 1) p.blit(Things.glass(c), 123, 84)
        if (inp.objects >= 2) p.blit(Things.books(c), 132, 87)
        if (inp.objects >= 3) p.blit(Things.camera(c), 133, 81)

        Olive.draw(p, 160, 110, inp.stage, inp.seed, c)
        return p
    }

    /** 띠 사이 세 줄: 성기게 → 체크 → 촘촘하게. */
    private fun dither(x: Int, y: Int, step: Int) = when (step) {
        0 -> x % 4 == 0 && y % 2 == 0 || x % 4 == 2 && y % 2 == 1
        1 -> (x + y) % 2 == 0
        else -> !(x % 4 == 1 && y % 2 == 0 || x % 4 == 3 && y % 2 == 1)
    }

    private fun cloud(p: Pix, x: Int, y: Int, w: Int, c: Palette) {
        p.hline(x + 3, x + w - 4, y, c.white); p.hline(x, x + w, y + 1, c.white); p.hline(x + 2, x + w - 2, y + 2, c.white)
    }

    /** 파라솔: 꼭대기에서 퍼지는 여덟 폭, 파랑과 흰색. 폭의 경계는 꼭대기로 모인다. */
    private fun parasol(p: Pix, ax: Int, ay: Int, c: Palette) {
        val R = 37f; val hc = 17; val bottom = ay + hc
        p.vline(ax, bottom, 99, c.wood); p.vline(ax + 1, bottom, 99, c.woodLo)
        fun panelAt(u: Float) = ((asin(u.coerceIn(-1f, 1f)) / PI.toFloat() + 0.5f) * 8f).toInt().coerceIn(0, 7)
        for (y in ay..bottom) {
            val f = (bottom - y).toFloat() / hc
            val wRow = R * kotlin.math.sqrt((1f - f * f).coerceAtLeast(0f)) * 0.98f + 1f // 반타원 지붕
            val n = wRow.toInt()
            for (dx in -n..n) {
                val blue = panelAt(dx / wRow) % 2 == 0
                val under = y == bottom
                p.set(ax + dx, y, if (blue) (if (under) c.seaLo else c.blue) else (if (under) c.wallLo else c.white))
            }
        }
        // 끝단: 폭마다 둥근 자락 하나
        val edge = (0..8).map { k -> ax + (kotlin.math.sin((-90 + 22.5 * k) * PI / 180) * R).roundToInt() }
        for (k in 0 until 8) {
            val xa = edge[k]; val xb = edge[k + 1]; val col = if (k % 2 == 0) c.blue else c.white
            if (xb - xa >= 3) p.hline(xa + 1, xb - 1, bottom + 1, col)
            if (xb - xa >= 6) p.hline(xa + 2, xb - 2, bottom + 2, col)
        }
        p.set(ax, ay - 1, c.wood); p.set(ax, ay - 2, c.wood)
    }

    private const val HEAD = """
....LLLLLL......
...LLLLLLLL.....
...BBBBBBBB.....
LLLLLLLLLLLLLLL.
.llllllllllllll.
....SSSSSSs.....
....SSSSSSs.....
....SSSSSs......
.....SSSs.......
"""

    /** 선베드와 책 읽는 "나". 얼굴은 그리지 않는다(D57). */
    private fun sunbedAndMe(p: Pix, c: Palette) {
        // 선베드: 다리, 등받이, 매트
        p.vline(52, 102, 107, c.wood); p.vline(108, 102, 107, c.wood); p.line(37, 86, 45, 102, c.wood)
        p.limb(47, 99, 32, 79, 1.5f, c.white); p.line(44, 100, 29, 80, c.blue)
        p.rect(46, 98, 68, 3, c.white); p.hline(46, 113, 101, c.blue); p.hline(46, 113, 102, c.woodLo)

        // 다리
        p.limb(57, 94, 77, 84, 3f, c.skin); p.limb(77, 84, 93, 96, 2.5f, c.skin); p.limb(93, 96, 97, 95, 2f, c.skin)
        p.limb(61, 96, 75, 89, 1f, c.skinLo) // 허벅지 아래 그늘
        p.limb(57, 94, 66, 90, 3.6f, c.navy) // 반바지
        // 몸통: 흰 셔츠에 파란 줄(몸의 축을 따라 4칸마다)
        val body = Pix(W, H); body.limb(55, 93, 44, 81, 4f, c.white)
        for (y in 0 until H) for (x in 0 until W) if (body.get(x, y) != 0) {
            val along = ((x - 55) * -11 + (y - 93) * -12) / 16.3f
            p.set(x, y, if (Math.floorMod(along.roundToInt(), 4) == 0) c.blue else c.white)
        }
        // 머리와 모자
        p.blit(sprite(HEAD, mapOf('L' to c.lemon, 'l' to c.lemonLo, 'B' to c.blue, 'S' to c.skin, 's' to c.skinLo)), 33, 67)
        // 팔과 책
        p.limb(47, 84, 55, 89, 2f, c.skin); p.limb(55, 89, 62, 84, 2f, c.skin)
        p.rect(61, 75, 7, 9, c.terra); p.vline(61, 75, 83, c.terraLo); p.vline(67, 76, 82, c.white)
    }

    /** 폴라로이드: 장면 전체 + 흰 틀(가로형). 글자는 앱이 시스템 글꼴로 얹는다. 정사각형으로 하려면 하늘을 더 그린 장면이 따로 필요하다. */
    fun polaroid(inp: SceneInput): Pix {
        val s = build(inp); val c = if (inp.dusk) Palette.DUSK else Palette.DAY
        val m = 7; val foot = 24
        val out = Pix(W + 2 * m, H + m + foot)
        out.rect(0, 0, out.w, out.h, c.white)
        out.hline(0, out.w - 1, out.h - 1, c.wallLo); out.vline(out.w - 1, 0, out.h - 1, c.wallLo)
        out.blit(s, m, m)
        return out
    }
}

/** 연간 격자: 53주 × 7일. 한 칸 = 아트픽셀 3×3, 사이 1. */
object GridArt {
    fun build(minutes: IntArray, dusk: Boolean = false): Pix {
        val c = if (dusk) Palette.DUSK else Palette.DAY
        val ramp = intArrayOf(c.wallLo, c.leafHi, c.leaf, c.leafLo, c.navy)
        val p = Pix(53 * 4 - 1, 7 * 4 - 1)
        for (w in 0 until 53) for (d in 0 until 7) {
            val i = w * 7 + d; if (i >= minutes.size || minutes[i] < 0) continue
            val m = minutes[i]; val lv = when { m <= 0 -> 0; m < 15 -> 1; m < 45 -> 2; m < 120 -> 3; else -> 4 }
            p.rect(w * 4, d * 4, 3, 3, ramp[lv])
        }
        return p
    }
}

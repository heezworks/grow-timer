package app.sn62kr.grow.core.pixel

import app.sn62kr.grow.core.draw.Rng
import app.sn62kr.grow.core.garden.Species
import kotlin.math.roundToInt

/**
 * 화분 식물 넷의 픽셀 그림(D73). [growth]는 Garden.visual의 0~1 — 단계 경계마다 0.2씩이라 처음이 빨리 자란다.
 * [big] = 지금 키우는 큰 화분(테라스 오른쪽), 아니면 다 자란 식물의 작은 화분(난간 위).
 * 씨앗이 줄기 휨·잎 자리·열매 자리를 바꾼다 — 같은 종이라도 화분마다 조금씩 다르다(D23).
 * (bx, by) = 화분 바닥 가운데. 외곽선은 부르는 쪽이 겹 전체에 두른다.
 */
object PlantPx {
    fun draw(l: Pix, bx: Int, by: Int, species: Species, growth: Float, seed: Long, big: Boolean) {
        val g = growth.coerceIn(0f, 1f)
        val k = if (big) 1f else 0.6f
        val pot = if (big) Stuff.bigPot else Stuff.pot
        l.blit(pot, bx - pot.w / 2, by - pot.h + 1)
        val base = by - pot.h + 2 // 흙 높이
        val r = Rng(seed)
        when (species) {
            Species.OLIVE -> olive(l, bx, base, g, k, r)
            Species.LEMON -> lemon(l, bx, base, g, k, r)
            Species.LAVENDER -> lavender(l, bx, base, g, k, r)
            Species.GERANIUM -> geranium(l, bx, base, g, k, r)
        }
    }

    /** 싹: 흙 위에 잎 두 장. 넷 모두 첫 모습은 같다(무엇이 나올지 궁금하게). */
    private fun sprout(l: Pix, bx: Int, base: Int) {
        l.vline(bx, base - 3, base - 1, Px.leafLo)
        l.set(bx - 1, base - 3, Px.leaf); l.set(bx - 2, base - 4, Px.leaf); l.set(bx + 1, base - 3, Px.leafHi); l.set(bx + 2, base - 4, Px.leafHi)
    }

    private fun trunk(l: Pix, bx: Int, base: Int, h: Int, thick: Boolean, sway: Float) {
        for (t in 0..h) {
            val x = bx + (sin(t.toFloat() / maxOf(h, 1) * 2.6f) * sway).roundToInt()
            l.set(x, base - t, Px.wood)
            if (thick) l.set(x + 1, base - t, Px.woodLo)
        }
    }

    /** 올리브: 굽은 줄기가 둘로 갈라지고, 납작한 은빛 잎 뭉치가 층층이. 다 자라면 검은 열매. */
    private fun olive(l: Pix, bx: Int, base: Int, g: Float, k: Float, r: Rng) {
        if (g < 0.08f) return sprout(l, bx, base)
        val h = ((3 + g * 13) * k).roundToInt()
        val sway = (if (r.f() < 0.5f) -1 else 1) * (1f + r.f()) * g
        trunk(l, bx, base, h, g >= 0.45f, sway)
        val top = base - h
        val s = (0.35f + 0.65f * g) * k
        if (g >= 0.35f) { l.line(bx, top + 2, bx - (7 * s).roundToInt(), top - (6 * s).roundToInt(), Px.wood); l.line(bx + 1, top + 3, bx + (8 * s).roundToInt(), top - (5 * s).roundToInt(), Px.woodLo) }
        val all = listOf(Triple(-9f, -9f, 8f to 4.5f), Triple(10f, -7f, 8f to 4.5f), Triple(1f, -15f, 9f to 5f), Triple(-3f, -4f, 6f to 3.5f), Triple(5f, -11f, 6f to 3.5f))
        val n = when { g < 0.3f -> 1; g < 0.6f -> 3; else -> 5 }
        val clumps = (if (n == 1) listOf(Triple(0f, -2f, 5f to 3f)) else all.take(n)).map { (dx, dy, rr) ->
            Triple(bx + (dx * s).roundToInt() + r.i(3) - 1, top + (dy * s).roundToInt(), (rr.first * s).coerceAtLeast(2f) to (rr.second * s).coerceAtLeast(1.5f))
        }
        for ((x, y, rr) in clumps) l.ellipse(x, y + 1, rr.first, rr.second, Px.oliveLo)
        for ((x, y, rr) in clumps) l.ellipse(x + 1, y - 1, (rr.first - 1.5f).coerceAtLeast(1f), (rr.second - 1.2f).coerceAtLeast(1f), Px.olive)
        for ((x, y, rr) in clumps) repeat((rr.first * 1.6f).toInt()) { // 은빛 잎: 오른쪽 위에 짧은 사선
            val u = r.f() * 1.4f - 0.4f; val v = -r.f() * 0.9f + 0.2f
            val px = x + 1 + (u * rr.first * 0.7f).roundToInt(); val py = y - 1 + (v * rr.second * 0.8f).roundToInt()
            if (l.get(px, py) == Px.olive) { l.set(px, py, Px.leafHi); if (l.get(px + 1, py - 1) == Px.olive) l.set(px + 1, py - 1, Px.leafHi) }
        }
        if (g >= 0.95f) repeat(6) { val (x, y, rr) = clumps[r.i(clumps.size)]; l.set(x + r.i(rr.first.toInt().coerceAtLeast(1)) - 2, y + 1 + r.i(rr.second.toInt().coerceAtLeast(1)), Px.dark) }
    }

    /** 레몬: 곧은 줄기, 둥근 수관. 꽃이 피었다가(흰 점) 다 자라면 노란 열매. */
    private fun lemon(l: Pix, bx: Int, base: Int, g: Float, k: Float, r: Rng) {
        if (g < 0.08f) return sprout(l, bx, base)
        val h = ((3 + g * 12) * k).roundToInt()
        trunk(l, bx, base, h, g >= 0.45f, 0f)
        val rad = (2f + g * 9.5f) * k
        val cx = bx + 1; val cy = base - h - (rad * 0.6f).roundToInt()
        l.disc(cx, cy + 1, rad, Px.leafLo); l.disc(cx + 1, cy - 1, (rad - 1.4f).coerceAtLeast(1f), Px.leaf)
        repeat((rad * 2.4f).toInt()) {
            val a = r.f() * 6.283f; val d = r.f() * rad * 0.8f
            val x = cx + 2 + (cos(a) * d).roundToInt(); val y = cy - 2 + (sin(a) * d * 0.8f).roundToInt()
            if (l.get(x, y) == Px.leaf) { l.set(x, y, Px.leafHi); if (l.get(x + 1, y) == Px.leaf) l.set(x + 1, y, Px.leafHi) }
        }
        if (g in 0.6f..0.94f) repeat((g * 8).toInt()) { val a = r.f() * 6.283f; val d = r.f() * rad * 0.85f; l.set(cx + (cos(a) * d).roundToInt(), cy + (sin(a) * d).roundToInt(), Px.white) }
        if (g >= 0.95f) repeat(if (k < 1f) 4 else 8) {
            val a = r.f() * 6.283f; val d = 2f + r.f() * (rad - 3f).coerceAtLeast(1f); val x = cx + (cos(a) * d).roundToInt(); val y = cy + (sin(a) * d * 0.85f).roundToInt()
            l.rect(x, y, if (k < 1f) 2 else 3, 2, Px.lemon); l.set(x + (if (k < 1f) 1 else 2), y + 1, Px.lemonLo)
        }
    }

    /** 라벤더: 덤불에서 가는 줄기가 올라오고, 자랄수록 끝이 보랏빛 이삭이 된다. */
    private fun lavender(l: Pix, bx: Int, base: Int, g: Float, k: Float, r: Rng) {
        if (g < 0.08f) return sprout(l, bx, base)
        val wide = ((2 + g * 4) * k).coerceAtLeast(2f)
        l.ellipse(bx, base - 1, wide + 1, 2f * k + 0.6f, Px.leafLo); l.ellipse(bx, base - 2, wide, 1.4f * k + 0.4f, Px.leaf)
        val n = 2 + (g * 8 * k).toInt()
        val tall = (2 + g * 12) * k
        for (i in 0 until n) {
            val x = bx - (n - 1) + i * 2 - (if (n > 5) 1 else 0) + r.i(2)
            val h = (tall * (0.75f + r.f() * 0.25f)).roundToInt().coerceAtLeast(2)
            l.vline(x, base - 2 - h, base - 2, Px.leafLo)
            if (g >= 0.4f) {
                val tip = (1 + (g - 0.4f) * 6 * k).roundToInt().coerceIn(1, 5)
                l.vline(x, base - 2 - h, base - 2 - h + tip, if (i % 2 == 0) Px.purple else Px.purpleLo)
                if (tip >= 3) l.set(x + 1, base - 1 - h, Px.purple)
            } else l.set(x, base - 2 - h, Px.leafHi)
        }
    }

    /** 제라늄: 둥근 잎 덤불이 커지고, 반쯤 자라면 빨간 꽃 송이가 올라온다. */
    private fun geranium(l: Pix, bx: Int, base: Int, g: Float, k: Float, r: Rng) {
        if (g < 0.08f) return sprout(l, bx, base)
        val rad = (2f + g * 7f) * k
        val cy = base - (rad * 0.8f).roundToInt()
        l.disc(bx, cy, rad, Px.leafLo); l.disc(bx + 1, cy - 1, (rad - 1.2f).coerceAtLeast(1f), Px.leaf)
        repeat((rad * 2).toInt()) { val a = r.f() * 6.283f; val d = r.f() * rad * 0.8f; val x = bx + 1 + (cos(a) * d).roundToInt(); val y = cy - 1 + (sin(a) * d).roundToInt(); if (l.get(x, y) == Px.leaf) l.set(x, y, Px.leafHi) }
        if (g >= 0.5f) repeat(((g - 0.4f) * 12 * k).toInt().coerceAtLeast(2)) {
            val a = r.f() * 6.283f; val d = r.f() * rad * 0.8f
            val x = bx + (cos(a) * d).roundToInt(); val y = cy - 1 + (sin(a) * d * 0.7f).roundToInt()
            l.set(x, y, Px.red); l.set(x + 1, y, Px.red); l.set(x, y - 1, Px.pink); if (k >= 1f) l.set(x + 1, y - 1, Px.red)
        }
    }
}

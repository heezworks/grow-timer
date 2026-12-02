package app.sn62kr.grow.core.pixel

import app.sn62kr.grow.core.draw.PlantSpot
import app.sn62kr.grow.core.draw.Pose
import app.sn62kr.grow.core.draw.Rng
import kotlin.math.roundToInt

/**
 * 테라스 장면의 입력(D73). 그림은 저장하지 않고 이 값으로 매번 다시 그린다(D43).
 * [current] = 지금 키우는 식물(큰 화분), [grown] = 다 자란 식물(최근 것부터, 난간 위에 셋까지).
 * [things] = 놓인 정물 수(Garden.stillLife). [slots]면 다음에 놓일 자리가 점선으로 보인다(D73 ④).
 * [frame] = 0·1: 두 장으로 숨쉬기와 물결(재설계 보고서 — 2프레임이면 된다). 1이면 물결이 한 칸 흐르고 머리가 한 칸 내려온다.
 */
data class TerraceInput(
    val seed: Long,
    val current: PlantSpot,
    val grown: List<PlantSpot> = emptyList(),
    val things: Int = 0,
    val look: Look = Chibi.ME,
    val pose: Pose = Pose.REST,
    val dusk: Boolean = false,
    val slots: Boolean = true,
    val frame: Int = 0,
)

/**
 * 3/4 탑다운 픽셀 테라스 180×180(D73). 바닥은 위에서, 사람·물건은 정면(윗면이 조금 보인다). 빛은 오른쪽 위.
 * 크기의 기준: 바닥 타일 한 칸 16×12 = 캐릭터 한 명 너비. 참고: 포니타운(캐릭터)·필즈 오브 미스트리아(색·시점)·언패킹(물건) —
 * 문법만 따르고 그림은 우리가 찍었다.
 */
object Terrace {
    const val W = 180; const val H = 180
    private const val HORIZON = 22; private const val WALL = 54; private const val FLOOR = 71
    private const val TILE_W = 16; private const val TILE_H = 12

    /** 정물이 놓이는 차례와 자리(Garden.stillLife의 1번째, 2번째…). (그림, 자리, 바닥 그늘) */
    private val SPOTS: List<Triple<Pix, Pair<Int, Int>, Boolean>> by lazy {
        listOf(
            Triple(Stuff.pitcher, 93 to 107, false), Triple(Stuff.glass, 102 to 110, false), Triple(Stuff.books, 124 to 132, true),
            Triple(Stuff.hat, 74 to 143, true), Triple(Stuff.guitar, 166 to FLOOR - 12, false), Triple(Stuff.basket, 34 to 133, true),
            Triple(Stuff.lantern, 140 to 140, true), Triple(Stuff.camera, 56 to 143, true), Triple(Stuff.sandals, 74 to 124, true),
            Triple(Stuff.radio, 122 to 150, true), Triple(Stuff.can, 160 to 142, true), Triple(Stuff.fan, 108 to 146, true),
            Triple(Stuff.shell, 38 to 110, true), Triple(Stuff.sunscreen, 46 to 116, true), Triple(Stuff.bucket, 114 to 110, true),
            Triple(Stuff.succulent, 166 to 120, true), Triple(Stuff.record, 60 to 131, true), Triple(Stuff.cat, 140 to 152, true),
        )
    }
    /** 정물 가짓수(Garden.STILL_LIFE_KINDS와 같다). */
    const val THINGS = 18

    /** i번째 정물의 그림(도감). */
    fun thing(i: Int): Pix = SPOTS[i].first

    fun build(inp: TerraceInput): Pix = raw(inp).let { if (inp.dusk) it.dusk() else it }

    /** 화분 하나만(식물 화면): 바닥 한 조각 위의 큰 화분. */
    fun plantAlone(spot: PlantSpot, dusk: Boolean = false): Pix {
        val p = Pix(48, 60)
        for (y in 48 until 60) for (x in 0 until 48) p.set(x, y, if ((x / 16 + (y - 48) / 12) % 2 == 0) Px.floorA else Px.floorB)
        p.shade(24, 56, 11f, 2.6f)
        val l = Pix(48, 60); PlantPx.draw(l, 24, 56, spot.species, spot.growth, spot.seed, big = true)
        p.blit(l.outlined(), 0, 0)
        return if (dusk) p.dusk() else p
    }

    private fun raw(inp: TerraceInput): Pix {
        val p = Pix(W, H); val r = Rng(inp.seed)
        // 하늘과 구름
        p.rect(0, 0, W, HORIZON, Px.sky0); p.rect(0, 13, W, HORIZON - 13, Px.sky1)
        for (x in 0 until W) if (x % 2 == 0) p.set(x, 12, Px.sky1)
        cloud(p, 12, 5, 22); cloud(p, 120, 9, 16); cloud(p, 72, 2, 10)
        // 먼 섬과 바다: 멀수록 밝고 가까울수록 짙다. 물결은 짧은 활 모양
        p.ellipse(150, HORIZON, 22f, 4f, Px.isle); p.ellipse(146, HORIZON, 12f, 2.4f, Px.leaf)
        p.rect(0, HORIZON, W, WALL - HORIZON, Px.sea)
        p.rect(0, HORIZON, W, 2, Px.seaHi)
        p.rect(0, WALL - 16, W, 16, Px.seaLo); p.rect(0, WALL - 6, W, 6, Px.seaDeep)
        for (x in 0 until W) { if ((x / 3) % 2 == 0) p.set(x, WALL - 17, Px.seaLo); if ((x / 2) % 3 == 0) p.set(x, WALL - 7, Px.seaDeep) }
        repeat(22) {
            val x = r.i(W) + inp.frame; val y = HORIZON + 4 + r.i(WALL - HORIZON - 7); val len = 2 + r.i(4)
            val col = if (y > WALL - 16) Px.sea else Px.seaHi
            p.hline(x, x + len, y, col); p.set(x - 1, y + 1, col); p.set(x + len + 1, y + 1, col)
        }
        val bx = 104 + r.i(16); val boat = layer()
        for (k in 0..5) boat.hline(bx - k, bx, HORIZON + 1 + k, Px.white)
        boat.hline(bx - 6, bx + 3, HORIZON + 7, Px.terra)
        p.blit(boat.outlined(), 0, 0)
        p.hline(bx - 8, bx + 5, HORIZON + 9, Px.seaHi)

        // 바닥: 결이 있는 타일. 타일마다 왼쪽 위 모서리는 밝고 오른쪽 아래는 어둡다, 군데군데 점
        for (y in FLOOR until H) for (x in 0 until W) {
            val tx = x / TILE_W; val ty = (y - FLOOR) / TILE_H; val ix = x % TILE_W; val iy = (y - FLOOR) % TILE_H
            val base = if ((tx + ty) % 2 == 0) Px.floorA else Px.floorB
            p.set(x, y, when {
                ix == 0 || iy == 0 -> Px.grout
                ix == 1 || iy == 1 -> Px.floorHi
                ix == TILE_W - 1 || iy == TILE_H - 1 -> Px.floorLo
                else -> base
            })
        }
        // 몇 장은 조금 짙고, 한두 장은 금이 가 있다
        val vary = Rng(inp.seed * 17 + 3)
        for (ty in 0..(H - FLOOR) / TILE_H) for (tx in 0 until W / TILE_W + 1) if (vary.f() < 0.16f) {
            for (y in FLOOR + ty * TILE_H + 2 until minOf(H, FLOOR + (ty + 1) * TILE_H - 1)) for (x in tx * TILE_W + 2 until minOf(W, (tx + 1) * TILE_W - 1)) p.set(x, y, Px.floorLo)
            if (vary.f() < 0.4f) { val cx = tx * TILE_W + 4 + vary.i(6); val cy = FLOOR + ty * TILE_H + 3; p.line(cx, cy, cx + 3, cy + 3, Px.grout); p.line(cx + 3, cy + 3, cx + 2, cy + 6, Px.grout) }
        }
        val speck = Rng(inp.seed * 31 + 5)
        repeat(170) { val x = speck.i(W); val y = FLOOR + speck.i(H - FLOOR); if (p.get(x, y) == Px.floorA || p.get(x, y) == Px.floorB) p.set(x, y, if (speck.f() < 0.6f) Px.floorLo else Px.floorHi) }
        // 난간(회벽): 윗면(덮개돌)과 앞면. 앞면에는 돌 이음매와 거친 점
        p.rect(0, WALL, W, 6, Px.wall); p.rect(0, WALL + 6, W, FLOOR - WALL - 6, Px.wallLo)
        p.hline(0, W - 1, WALL - 1, edgeOf(Px.wall)); p.hline(0, W - 1, WALL + 5, Px.wallLo); p.hline(0, W - 1, WALL + 6, Px.wallSh); p.hline(0, W - 1, FLOOR, edgeOf(Px.wallLo))
        var jx = 14; while (jx < W) { p.vline(jx, WALL, WALL + 4, Px.wallLo); jx += 30 }
        jx = 28; while (jx < W) { p.vline(jx, WALL + 8, FLOOR - 1, Px.wallDot); jx += 30 }
        repeat(60) { val x = speck.i(W); val y = WALL + 8 + speck.i(FLOOR - WALL - 9); p.set(x, y, Px.wallDot) }
        for (x in 0 until W) for (y in FLOOR + 1..FLOOR + 3) p.shade(x, y, 0.6f, 0.6f)

        rug(p, 28, 128, 68, 26)
        // 그늘 먼저: 파라솔, 탁자, 큰 화분
        p.shade(62, 114, 26f, 13f); p.shade(100, 129, 10f, 2.4f); p.shade(152, 126, 11f, 3f)

        // 난간 위: 다 자란 식물이 최근 것부터 셋까지 줄지어 선다
        val back = layer()
        inp.grown.take(3).forEachIndexed { i, g -> PlantPx.draw(back, 112 + i * 22, WALL + 5, g.species, 1f, g.seed, big = false) }
        p.blit(back.outlined(), 0, 0)
        bougainvillea(p, r)
        repeat(14) { val x = r.i(44); val y = FLOOR + 3 + r.i(22 - x / 3); p.set(x, y, if (r.f() < 0.5f) Px.pink else Px.pinkLo) } // 떨어진 꽃잎
        planter(p, 84, FLOOR - 3, r)
        slot(p, inp, 4) // 기타는 난간에 기대어 있다(파라솔보다 뒤)

        parasolPole(p, 62)
        lounger(p, inp.look, inp.pose, inp.frame)
        parasol(p, 62, 55)

        // 탁자: 둥근 윗면이 보인다
        val tb = layer()
        tb.rect(99, 120, 3, 9, Px.wood); tb.vline(101, 120, 128, Px.woodLo); tb.ellipse(100, 129, 5f, 1.6f, Px.woodLo)
        tb.ellipse(100, 118, 9.5f, 4.5f, Px.whiteLo); tb.ellipse(100, 116, 9.5f, 4.5f, Px.white)
        p.blit(tb.outlined(), 0, 0)

        // 큰 화분: 지금 키우는 식물
        val tree = layer(); PlantPx.draw(tree, 152, 126, inp.current.species, inp.current.growth, inp.current.seed, big = true); p.blit(tree.outlined(), 0, 0)

        // 정물: 차례대로 저절로 놓인다. 다음 자리는 점선
        for (i in SPOTS.indices) if (i != 4) slot(p, inp, i)

        // 앞쪽: 낮은 화단이 화면 아래를 감싸고, 왼쪽 구석에 레몬 나무(앱 이름의 나무)
        hedge(p, r)
        val lt = layer(); lemonTree(lt, 20, 178, r); p.blit(lt.outlined(), 0, 0)
        return p
    }

    private fun slot(p: Pix, inp: TerraceInput, i: Int) {
        val (s, at, shadow) = SPOTS[i]; val (x, y) = at
        if (inp.things > i) { if (shadow) p.shade(x + s.w / 2, y + s.h, s.w / 2f + 1, 1.8f); p.blit(s, x, y) }
        else if (inp.slots && inp.things == i) p.blit(Stuff.ghost(s), x, y)
    }

    private fun cloud(p: Pix, x: Int, y: Int, w: Int) {
        p.hline(x + 4, x + w - 5, y, Px.cloud); p.hline(x + 1, x + w - 1, y + 1, Px.cloud); p.hline(x, x + w, y + 2, Px.cloud)
        p.hline(x + 2, x + w - 2, y + 3, Px.cloudLo)
    }

    private fun parasolPole(p: Pix, ax: Int) {
        val l = layer(); l.vline(ax, 66, 100, Px.wood); l.vline(ax + 1, 66, 100, Px.woodLo); p.blit(l.outlined(), 0, 0)
    }

    /** 파라솔: 위에서 비스듬히 보면 지붕 윗면이 넓게 보인다. 꼭지에서 여덟 폭이 퍼지고 가장자리는 물결. */
    private fun parasol(p: Pix, cx: Int, cy: Int) {
        val l = layer(); val rx = 33f; val ry = 17f; val ax = cx; val ay = cy - 5
        fun panel(x: Int, y: Int): Int {
            val a = atan2((y - ay) * (rx / ry), (x - ax).toFloat()) + PI.toFloat()
            return (((a / (2 * PI.toFloat())) * 8f + 0.5f).toInt()) % 8
        }
        // 물결 끝단: 폭의 가운데마다 작은 둥근 자락
        for (k in 0 until 8) {
            val a = (k / 8f) * 2 * PI.toFloat() - PI.toFloat()
            val ex = ax + (cos(a) * rx * 0.97f).roundToInt(); val ey = cy + (sin(a) * ry * 0.97f).roundToInt() + (if (sin(a) > 0) 1 else 0)
            if (sin(a) > 0.2f) l.ellipse(ex, ey, 5f, 2.2f, if (k % 2 == 0) Px.blueLo else Px.whiteLo)
        }
        for (y in (cy - ry.toInt() - 1)..(cy + ry.toInt() + 1)) for (x in (cx - rx.toInt() - 1)..(cx + rx.toInt() + 1)) {
            val u = (x - cx) / rx; val v = (y - cy) / ry
            if (u * u + v * v > 1f) continue
            val blue = panel(x, y) % 2 == 0
            val low = v > 0.62f - u * 0.12f       // 아래쪽 가장자리는 그늘(지붕이 둥글다)
            l.set(x, y, if (blue) (if (low) Px.blueLo else Px.blue) else (if (low) Px.whiteLo else Px.white))
        }
        l.rect(ax, ay - 1, 2, 2, Px.lemon)
        p.blit(l.outlined(), 0, 0)
    }

    /** 선베드: 나무 틀 안에 줄무늬 매트. 등받이는 세워져 앞면이 보인다. 그 위에 "나". */
    private fun lounger(p: Pix, look: Look, pose: Pose, frame: Int) {
        val l = layer(); val x0 = 53; val x1 = 70
        l.rect(x0, 124, 2, 4, Px.woodLo); l.rect(x1 - 1, 124, 2, 4, Px.woodLo)        // 다리
        l.rect(x0, 88, x1 - x0 + 1, 36, Px.wood)                                      // 나무 틀
        l.vline(x0, 88, 123, Px.woodHi); l.vline(x1, 88, 123, Px.woodLo); l.hline(x0, x1, 88, Px.woodHi)
        l.rect(x0 + 1, 90, x1 - x0 - 1, 12, Px.white)                                 // 등받이 앞면
        l.rect(x0 + 1, 103, x1 - x0 - 1, 18, Px.white)                                // 매트 윗면
        for (y in 90..120) if ((y - 90) % 5 >= 3 && y != 102) l.hline(x0 + 1, x1 - 1, y, Px.blue)
        l.hline(x0 + 1, x1 - 1, 102, Px.whiteLo); l.vline(x0 + 1, 90, 120, Px.whiteLo) // 꺾이는 곳, 왼쪽 그늘
        l.rect(x0, 121, x1 - x0 + 1, 3, Px.wood); l.hline(x0, x1, 123, Px.woodLo)      // 앞 테두리
        p.blit(l.outlined(), 0, 0)
        p.blit(breathe(Chibi.draw(look, pose), frame), 62 - Chibi.W / 2, 82 - Chibi.PAD)
    }

    /**
     * 숨쉬기: 둘째 장에서 머리(위쪽 40%)가 한 칸 내려온다. 잘린 줄은 겹쳐서 틈이 생기지 않는다.
     * 몸 전체가 뛰지 않고 어깨 위만 움직여야 쉬는 사람처럼 보인다.
     */
    private fun breathe(c: Pix, frame: Int): Pix {
        if (frame == 0) return c
        val rows = (0 until c.h).filter { y -> (0 until c.w).any { c.get(it, y) != 0 } }
        if (rows.isEmpty()) return c
        val cut = rows.first() + (rows.last() - rows.first()) * 2 / 5
        val o = Pix(c.w, c.h)
        for (y in 0 until c.h) for (x in 0 until c.w) {
            val src = if (y in 1..cut) y - 1 else y
            o.set(x, y, c.get(x, src))
        }
        return o
    }

    /** 러그: 테라코타 바탕에 레몬색 줄, 양 끝에 술. 위에서 비스듬히 보니 납작하다. */
    private fun rug(p: Pix, x: Int, y: Int, w: Int, h: Int) {
        val l = layer()
        l.rect(x, y, w, h, Px.terra)
        l.rect(x + 2, y + 2, w - 4, h - 4, Px.terraHi)
        l.rect(x + 4, y + 4, w - 8, h - 8, Px.terra)
        for (k in 0..2) l.hline(x + 6, x + w - 7, y + 7 + k * 6, Px.lemon)
        for (k in 0..2) for (i in x + 6 until x + w - 6) if ((i - x) % 4 == 0) l.set(i, y + 8 + k * 6, Px.lemonLo)
        l.hline(x, x + w - 1, y + h - 1, Px.terraLo)
        for (i in x until x + w) if ((i - x) % 3 == 0) { l.set(i, y - 1, Px.wallLo); l.set(i, y + h, Px.wallLo) } // 술
        p.blit(l.outlined(), 0, 0)
    }

    /** 앞쪽 화단: 돌 상자 위로 둥근 잎 덩어리와 꽃. 화면 아래 가장자리를 감싼다. */
    private fun hedge(p: Pix, r: Rng) {
        val l = layer(); val top = 166
        l.rect(0, top + 4, W, H - top - 4, Px.wallLo); l.hline(0, W - 1, top + 4, Px.wall); l.hline(0, W - 1, top + 5, Px.wall)
        var jx = 20; while (jx < W) { l.vline(jx, top + 6, H - 1, Px.wallDot); jx += 34 }
        var bx = 30
        while (bx < W + 6) {
            val rad = 5f + r.f() * 3f; val cy = top + 2 - r.i(3)
            l.disc(bx, cy, rad, Px.leafLo); l.disc(bx + 1, cy - 1, rad - 1.2f, Px.leaf)
            repeat((rad * 1.5f).toInt()) { val a = r.f() * 3.2f + 3.1f; val d = r.f() * rad * 0.8f; l.set(bx + 1 + (cos(a) * d).roundToInt(), cy - 1 + (sin(a) * d * 0.7f).roundToInt(), Px.leafHi) }
            if (r.f() < 0.6f) repeat(3) { val fx = bx - 3 + r.i(7); val fy = cy - 2 + r.i(4); val col = listOf(Px.white, Px.lemon, Px.pink)[r.i(3)]; l.set(fx, fy, col); l.set(fx + 1, fy, col) }
            bx += 10 + r.i(5)
        }
        p.blit(l.outlined(), 0, 0)
    }

    /** 레몬 나무: 큰 화분, 곧은 줄기, 둥근 수관에 노란 열매. 앱 이름(리모나타)의 나무. */
    private fun lemonTree(l: Pix, bx: Int, by: Int, r: Rng) {
        l.blit(Stuff.bigPot, bx - 6, by - 9)
        val base = by - 9
        l.vline(bx, base - 14, base, Px.wood); l.vline(bx + 1, base - 14, base, Px.woodLo)
        val cx = bx + 1; val cy = base - 24
        l.disc(cx, cy + 1, 13f, Px.leafLo); l.disc(cx + 1, cy - 1, 11.5f, Px.leaf)
        repeat(26) { val a = r.f() * 6.283f; val d = r.f() * 10f; val x = cx + 2 + (cos(a) * d).roundToInt(); val y = cy - 3 + (sin(a) * d * 0.8f).roundToInt(); if (l.get(x, y) == Px.leaf) { l.set(x, y, Px.leafHi); l.set(x + 1, y, Px.leafHi) } }
        repeat(9) {
            val a = r.f() * 6.283f; val d = 3f + r.f() * 8f; val x = cx + (cos(a) * d).roundToInt(); val y = cy + (sin(a) * d * 0.85f).roundToInt()
            l.rect(x, y, 3, 2, Px.lemon); l.set(x + 2, y + 1, Px.lemonLo); l.set(x, y, c(0xFFF0A0))
        }
    }

    /** 화단: 나무 상자에 꽃 몇 송이. 난간 아래에 붙어 있다. */
    private fun planter(p: Pix, x: Int, y: Int, r: Rng) {
        val l = layer()
        l.rect(x, y + 4, 22, 6, Px.wood); l.hline(x, x + 21, y + 4, Px.woodHi); l.hline(x, x + 21, y + 9, Px.woodLo); l.vline(x + 7, y + 5, y + 8, Px.woodLo); l.vline(x + 14, y + 5, y + 8, Px.woodLo)
        l.rect(x + 1, y + 3, 20, 1, c(0x6B4A3F))
        for (k in 0 until 7) {
            val fx = x + 2 + k * 3; val h = 3 + r.i(4)
            l.vline(fx, y + 3 - h, y + 2, Px.leafLo); l.set(fx + 1, y + 2 - h / 2, Px.leaf)
            val col = listOf(Px.red, Px.lemon, Px.pink, Px.white)[r.i(4)]
            l.set(fx, y + 2 - h, col); l.set(fx - 1, y + 3 - h, col); l.set(fx + 1, y + 3 - h, col); l.set(fx, y + 3 - h, Px.lemonLo)
        }
        p.blit(l.outlined(), 0, 0)
    }

    private fun bougainvillea(p: Pix, r: Rng) {
        val l = layer()
        val blooms = listOf(Triple(3, WALL - 2, 6f), Triple(12, WALL - 5, 5f), Triple(21, WALL, 5f), Triple(6, WALL + 8, 5f), Triple(30, WALL - 2, 4f), Triple(2, WALL + 17, 4f), Triple(15, WALL + 9, 3f))
        for ((x, y, rad) in blooms) l.disc(x, y, rad, Px.leafLo)
        for ((x, y, rad) in blooms) repeat((rad * rad * 1.4f).toInt()) {
            val a = r.f() * 6.283f; val d = r.f() * rad * 0.9f
            val fx = x + (cos(a) * d).roundToInt(); val fy = y + (sin(a) * d).roundToInt()
            val col = when (r.i(7)) { 0 -> Px.leaf; 1, 2 -> Px.pinkLo; else -> Px.pink }
            l.set(fx, fy, col); if (col != Px.leaf && r.f() < 0.5f) l.set(fx + 1, fy, col)
        }
        p.blit(l.outlined(), 0, 0)
    }
}

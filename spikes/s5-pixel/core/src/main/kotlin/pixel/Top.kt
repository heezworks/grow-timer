package pixel

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// 둘째 판(2026-12-02): 3/4 탑다운 + 2.5등신 캐릭터 + 알아보기 쉬운 정물.
// 참고의 몫 — 포니타운: 캐릭터와 색 바꿔 꾸미기 / 필즈 오브 미스트리아: 파스텔과 보랏빛 그늘, 시점 / 언패킹: 물건.

private fun c(hex: Long) = (0xFF000000 or hex).toInt()

/** 파스텔 한 벌. 그늘은 보라 쪽, 밝은 곳은 노랑 쪽으로 기운다. */
object T {
    val line = c(0x4A3049)          // 외곽선: 검정이 아니라 짙은 자두색
    val sky0 = c(0x9FDCF2); val sky1 = c(0xC9EEF6); val cloud = c(0xFFFDF7); val cloudLo = c(0xDDEFF6)
    val sea = c(0x4DB7D8); val seaLo = c(0x3393C4); val seaHi = c(0xA6E6EA); val isle = c(0x8FCFB4)
    val wall = c(0xFFF8EA); val wallLo = c(0xEBD9CB); val wallSh = c(0xCDB5C6)
    val floorA = c(0xF6D8B8); val floorB = c(0xF1CBA6); val grout = c(0xE2B38F)
    val wood = c(0xBF7F58); val woodLo = c(0x92594A); val woodHi = c(0xE0AC7E)
    val leaf = c(0x7DC47A); val leafLo = c(0x4E9B6C); val leafHi = c(0xBDE59C); val olive = c(0x9CC3A0); val oliveLo = c(0x6B9A80)
    val terra = c(0xE2805A); val terraLo = c(0xB85B4C); val terraHi = c(0xF6A87E)
    val lemon = c(0xFFD95E); val lemonLo = c(0xEFAC3C)
    val pink = c(0xF58FB4); val pinkLo = c(0xD4608F); val red = c(0xEC6A5E); val purple = c(0xA98BE0); val purpleLo = c(0x7C63B8)
    val blue = c(0x4F8FE0); val blueLo = c(0x3A6FC0)
    val white = c(0xFFFDF7); val whiteLo = c(0xE4DCE6)
    val navy = c(0x3C4A7A); val dark = c(0x3B2A45)
    val blush = c(0xF7A8A0)
}

/** 겹: 따로 그린 뒤 외곽선을 두르고 장면에 얹는다. */
fun layer() = Pix(TopScene.W, TopScene.H)

fun Pix.outlined(col: Int = T.line): Pix {
    val o = Pix(w, h)
    for (y in 0 until h) for (x in 0 until w) {
        val v = get(x, y)
        if (v != 0) o.d[y * w + x] = v
        else if (get(x - 1, y) != 0 || get(x + 1, y) != 0 || get(x, y - 1) != 0 || get(x, y + 1) != 0) o.d[y * w + x] = col
    }
    return o
}

fun Pix.padded(n: Int = 1): Pix { val o = Pix(w + 2 * n, h + 2 * n); o.blit(this, n, n); return o }

/** 그늘: 색을 덮지 않고 어둡게(보라 쪽으로) 만든다. 타일 무늬가 그늘 안에서도 보인다. */
fun Pix.shade(cx: Int, cy: Int, rx: Float, ry: Float) {
    val nx = rx.toInt() + 1; val ny = ry.toInt() + 1
    for (j in -ny..ny) for (i in -nx..nx) if ((i * i) / (rx * rx) + (j * j) / (ry * ry) <= 1f) {
        val x = cx + i; val y = cy + j; if (x !in 0 until w || y !in 0 until h) continue
        val v = d[y * w + x]; if (v == 0) continue
        val r = ((v shr 16 and 255) * 0.84f).toInt(); val g = ((v shr 8 and 255) * 0.78f).toInt(); val b = ((v and 255) * 0.90f).toInt()
        d[y * w + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}

/** 저녁: 초록·파랑을 덜고 보라를 섞어 분홍빛 노을로 물들인다. */
fun Pix.dusk(): Pix {
    val o = Pix(w, h)
    for (i in d.indices) {
        val v = d[i]; if (v == 0) continue
        val r = (v shr 16 and 255) * 1.0f; val g = (v shr 8 and 255) * 0.80f; val b = (v and 255) * 0.88f
        val k = 0.18f
        o.d[i] = (0xFF shl 24) or ((r + (90 - r) * k).toInt() shl 16) or ((g + (60 - g) * k).toInt() shl 8) or (b + (140 - b) * k).toInt()
    }
    return o
}

// ───────────── 캐릭터 ─────────────

enum class Face { NONE, EYES, FULL }
enum class Hair { SHORT, LONG, BUN, HAT }
data class Look(
    val skin: Int, val skinLo: Int, val hair: Int, val hairHi: Int, val style: Hair,
    val shirt: Int, val stripe: Int, val shorts: Int, val shoe: Int, val face: Face = Face.EYES,
)

object Chibi {
    const val W = 16; const val TOP = 4 // 위 여백 4줄(올림머리·모자 자리)
    private const val HEAD = """
.....OOOOOO.....
...OOHHHHHHOO...
..OHHHHhhHHHHO..
.OHHHHHHHhHHHHO.
.OHHHHHHHHHHHHO.
.OHHHSSSSSSHHHO.
.OHSSSSSSSSSSHO.
.OHSSeSSSSeSSHO.
.OHSSeSSSSeSSHO.
.OSSkSSSSSSkSSO.
..OSSSSmmSSSSO..
...OOSSSSSSOO...
"""
    private const val STAND = """
....OOWWWWOO....
...OWWWWWWWWO...
..OSWBBBBBBWSO..
..OSWWWWWWWWSO..
..OSWBBBBBBWSO..
...OWWWWWWWWO...
...ONNNNNNNNO...
...ONNNOONNNO...
...OSSO..OSSO...
...OSSO..OSSO...
...OTTO..OTTO...
...OOOO..OOOO...
"""
    // 앉아서 책을 읽는다. 다리는 장면이 선베드 길이에 맞춰 이어 그린다
    private const val READ = """
....OOWWWWOO....
...OWWWWWWWWO...
..OSWBBBBBBWSO..
..OSSRRRRRRSSO..
...ORRRwwRRRO...
...ORRRwwRRRO...
...OOOOOOOOOO...
"""
    private const val LONG = """
.OH..........HO.
.OH..........HO.
.OH..........HO.
.OH..........HO.
.OHH........HHO.
..OO........OO..
"""
    private const val BUN = """
......OOOO......
.....OHHhHO.....
.....OHHHHO.....
"""
    private const val HAT = """
.....OOOOOO.....
....OLLLLLLO....
....OLLLLLLO....
....OBBBBBBO....
OOOOLLLLLLLLOOOO
OLLLLLLLLLLLLLLO
.OOOlllllllllOO.
"""

    fun draw(look: Look, reading: Boolean = false): Pix {
        val eye = if (look.face == Face.NONE) look.skin else T.dark
        val full = look.face == Face.FULL
        val m = mapOf(
            'O' to T.line, 'S' to look.skin, 's' to look.skinLo, 'H' to look.hair, 'h' to look.hairHi,
            'e' to eye, 'k' to (if (full) T.blush else look.skin), 'm' to (if (full) look.skinLo else look.skin),
            'W' to look.shirt, 'B' to look.stripe, 'N' to look.shorts, 'T' to look.shoe,
            'R' to T.terra, 'w' to T.white, 'L' to T.lemon, 'l' to T.lemonLo,
        )
        val body = if (reading) READ else STAND
        val p = Pix(W, TOP + 12 + body.trim('\n').lines().size)
        if (look.style == Hair.LONG) p.blit(sprite(LONG, m), 0, TOP + 9)
        p.blit(sprite(HEAD, m), 0, TOP)
        p.blit(sprite(body, m), 0, TOP + 12)
        if (look.style == Hair.BUN) p.blit(sprite(BUN, m), 0, TOP - 2)
        if (look.style == Hair.HAT) p.blit(sprite(HAT.replace('B', 'b'), m + ('b' to T.blue)), 0, TOP - 1)
        return p
    }

    private val SKINS = listOf(c(0xFFDDBF) to c(0xEFB191), c(0xEDB48C) to c(0xC98C6A), c(0xB5795A) to c(0x8C5645))
    private val HAIRS = listOf(c(0x7A4B3A) to c(0x9C6A4E), c(0x3B2F45) to c(0x5A4A66), c(0xF2C56B) to c(0xFBE09A), c(0xD9684F) to c(0xF08E6E), c(0xF58FB4) to c(0xFBB9CF))
    fun look(skin: Int, hair: Int, style: Hair, shirt: Int = T.white, stripe: Int = T.blue, shorts: Int = T.navy, face: Face = Face.EYES) =
        Look(SKINS[skin].first, SKINS[skin].second, HAIRS[hair].first, HAIRS[hair].second, style, shirt, stripe, shorts, T.terra, face)
    val ME = look(0, 0, Hair.HAT)
}

// ───────────── 정물 ─────────────

object Stuff {
    private val M = mapOf(
        'O' to T.line, 'w' to T.white, 'v' to T.whiteLo, 'G' to T.woodHi, 'g' to T.wood, 'k' to T.woodLo, 'd' to T.dark,
        'T' to T.terra, 't' to T.terraLo, 'h' to T.terraHi, 'L' to T.lemon, 'l' to T.lemonLo, 'P' to T.pink, 'p' to T.pinkLo,
        'B' to T.blue, 'b' to T.blueLo, 'E' to T.leaf, 'e' to T.leafLo, 'Y' to T.lemon, 'N' to T.navy, 'r' to T.red, 'a' to T.seaHi,
    )
    val pot = sprite("""
OOOOOOOOOOO
OhTTTTTTTtO
OOOOOOOOOOO
.OhTTTTTtO.
.OhTTTTTtO.
.OTTTTTTtO.
..OTTTTtO..
..OOOOOOO..
""", M)
    val guitar = sprite("""
...OOO...
..OwwwO..
..OwwwO..
...OkO...
...OkO...
...OkO...
...OkO...
...OkO...
...OkO...
..OOkOO..
.OGGkGGO.
OGGGkGGGO
OGGdddGGO
OGGdddGGO
.OGGdGGO.
.OGGGGGO.
OGGGGGGGO
OGGwwwGGO
OGGGGGGGO
OgGGGGGgO
.OggggggO
..OOOOOO.
""", M)
    val basket = sprite("""
...OOO.OOO....
..OPPPOLLLO...
.OPPpPOLlLLOO.
.OPPPPOLLLOBBO
OOOOOOOOOOBBbO
OGGGGGGGGGGGGO
OGgGgGgGgGgGgO
OGGGGGGGGGGGGO
.OGgGgGgGgGgO.
.OggggggggggO.
..OOOOOOOOOO..
""", M)
    val hat = sprite("""
....OOOOO....
...OLLLLLO...
...OBBBBBO...
.OOLLLLLLLOO.
OLLLLLLLLLLLO
.OOlllllllOO.
...OOOOOOO...
""", M)
    val lantern = sprite("""
..OOO..
..OkO..
.OOOOO.
.OkkkO.
OkYYYkO
OkYwYkO
OkYYYkO
OkYYYkO
.OkkkO.
.OOOOO.
""", M)
    val pitcher = sprite("""
..OOOOO..
.OaaaaaOO
.OLLLLLOaO
.OLlLLLOaO
.OLLLlLOO
.OLLLLLO.
.OLlLLLO.
..OOOOO..
""", M)
    val glass = sprite("""
...P.
..P..
OaPaO
OLLLO
OLlLO
OLLLO
.OOO.
""", M)
    val books = sprite("""
.OOOOOOOOO.
OTTTTTTTTwO
OOOOOOOOOOO
.OBBBBBBBwO
.OOOOOOOOOO
OEEEEEEEEwO
OOOOOOOOOOO
""", M)
    val camera = sprite("""
..OOO....
OOONOOOOO
ONNNNNNLO
ONNOOONNO
ONOaaaONO
ONNOOONNO
OOOOOOOOO
""", M)
    val sandals = sprite("""
OOO.OOO
OTO.OTO
OtO.OtO
OTO.OTO
OOO.OOO
""", M)

    /** 놓일 자리: 아직 없는 물건은 점선 윤곽만 보인다(도감의 빈 칸과 같은 생각). */
    fun ghost(s: Pix): Pix {
        val o = Pix(s.w, s.h)
        for (y in 0 until s.h) for (x in 0 until s.w) if (s.get(x, y) == T.line && (x + y) % 2 == 0) {
            val edge = s.get(x - 1, y) == 0 || s.get(x + 1, y) == 0 || s.get(x, y - 1) == 0 || s.get(x, y + 1) == 0
            if (edge) o.set(x, y, T.woodLo)
        }
        return o
    }
}

// ───────────── 장면 ─────────────

enum class Mode { PLAIN, SLOTS, EDIT }
data class TopInput(val seed: Long, val things: Int, val look: Look = Chibi.ME, val mode: Mode = Mode.PLAIN, val plants: Int = 3)

object TopScene {
    const val W = 180; const val H = 180
    private const val HORIZON = 24; private const val WALL = 58; private const val FLOOR = 75
    private const val TILE_W = 18; private const val TILE_H = 15

    fun build(inp: TopInput): Pix {
        val p = Pix(W, H); val r = Rng(inp.seed)
        // 하늘과 구름
        p.rect(0, 0, W, HORIZON, T.sky0); p.rect(0, 14, W, HORIZON - 14, T.sky1)
        for (x in 0 until W) if (x % 2 == 0) p.set(x, 13, T.sky1)
        cloud(p, 12, 6, 22); cloud(p, 118, 10, 16); cloud(p, 70, 3, 10)
        // 먼 섬과 바다
        p.ellipse(150, HORIZON, 22f, 4f, T.isle)
        p.rect(0, HORIZON, W, WALL - HORIZON, T.sea)
        p.rect(0, HORIZON, W, 2, T.seaHi)
        p.rect(0, WALL - 14, W, 14, T.seaLo)
        for (x in 0 until W) if ((x / 3) % 2 == 0) p.set(x, WALL - 15, T.seaLo)
        repeat(16) { val x = r.i(W); val y = HORIZON + 4 + r.i(WALL - HORIZON - 8); p.hline(x, x + 2 + r.i(5), y, T.seaHi) }
        val bx = 96 + r.i(20); val boat = layer()
        for (k in 0..5) boat.hline(bx - k, bx, HORIZON + 2 + k, T.white)
        boat.hline(bx - 6, bx + 3, HORIZON + 8, T.terra)
        p.blit(boat.outlined(), 0, 0)

        // 바닥: 두 톤 타일
        for (y in FLOOR until H) for (x in 0 until W) {
            val tx = x / TILE_W; val ty = (y - FLOOR) / TILE_H
            val edge = x % TILE_W == 0 || (y - FLOOR) % TILE_H == 0
            p.set(x, y, if (edge) T.grout else if ((tx + ty) % 2 == 0) T.floorA else T.floorB)
        }
        // 난간(회벽): 윗면과 앞면
        p.rect(0, WALL, W, 6, T.wall); p.rect(0, WALL + 6, W, FLOOR - WALL - 6, T.wallLo)
        p.hline(0, W - 1, WALL - 1, T.line); p.hline(0, W - 1, WALL + 6, T.wallSh); p.hline(0, W - 1, FLOOR, T.line)
        for (x in 0 until W) for (y in FLOOR + 1..FLOOR + 3) p.shade(x, y, 0.6f, 0.6f) // 난간 그늘

        // 그늘 먼저
        p.shade(58, 130, 30f, 19f)   // 파라솔
        p.shade(106, 142, 13f, 3f)   // 탁자
        p.shade(158, 126, 12f, 3f)   // 큰 화분

        // 난간 위 화분들(다 키운 식물이 여기 줄지어 선다)
        val back = layer()
        if (inp.plants >= 2) bush(back, 146, WALL + 4, 6f, T.leaf, T.leafLo, T.leafHi, T.red, r)        // 제라늄
        if (inp.plants >= 3) spikes(back, 116, WALL + 4, r)                                           // 라벤더
        p.blit(back.outlined(), 0, 0)
        bougainvillea(p, r)

        // 기타는 난간에 기대어 있다
        if (inp.things >= 5) p.blit(Stuff.guitar, 130, FLOOR - 14) else if (inp.mode == Mode.SLOTS) p.blit(Stuff.ghost(Stuff.guitar), 130, FLOOR - 14)

        parasol(p, 58, 30)
        lounger(p, inp.look)

        // 탁자
        val tb = layer()
        tb.rect(105, 132, 3, 10, T.wood); tb.ellipse(106, 142, 6f, 1.6f, T.woodLo)
        tb.ellipse(106, 128, 13f, 6f, T.whiteLo); tb.ellipse(106, 126, 13f, 6f, T.white)
        p.blit(tb.outlined(), 0, 0)
        place(p, inp, 1, Stuff.pitcher, 96, 116); place(p, inp, 2, Stuff.glass, 109, 120)

        // 큰 화분: 지금 키우는 올리브
        val tree = layer(); olive(tree, 158, 125, r); p.blit(tree.outlined(), 0, 0)

        // 바닥의 물건들
        if (inp.mode != Mode.EDIT) place(p, inp, 3, Stuff.books, 124, 152); place(p, inp, 4, Stuff.hat, 44, 158)
        place(p, inp, 6, Stuff.basket, 14, 148); place(p, inp, 7, Stuff.lantern, 146, 150)
        place(p, inp, 8, Stuff.camera, 112, 164); place(p, inp, 9, Stuff.sandals, 80, 138)

        if (inp.mode == Mode.EDIT) editOverlay(p)
        return p
    }

    private fun place(p: Pix, inp: TopInput, n: Int, s: Pix, x: Int, y: Int) {
        if (inp.things >= n) { p.shade(x + s.w / 2, y + s.h, s.w / 2f, 1.6f); p.blit(s, x, y) }
        else if (inp.mode == Mode.SLOTS) p.blit(Stuff.ghost(s), x, y)
    }

    private fun cloud(p: Pix, x: Int, y: Int, w: Int) {
        p.hline(x + 4, x + w - 5, y, T.cloud); p.hline(x + 1, x + w - 1, y + 1, T.cloud); p.hline(x, x + w, y + 2, T.cloud)
        p.hline(x + 2, x + w - 2, y + 3, T.cloudLo)
    }

    private fun parasol(p: Pix, ax: Int, ay: Int) {
        val l = layer(); val R = 36f; val hc = 20; val bottom = ay + hc
        l.vline(ax + 1, bottom, 124, T.woodLo); l.vline(ax, bottom, 124, T.wood)
        l.ellipse(ax, 126, 5f, 2f, T.woodLo)
        fun panelAt(u: Float) = ((asin(u.coerceIn(-1f, 1f)) / PI.toFloat() + 0.5f) * 8f).toInt().coerceIn(0, 7)
        for (y in ay..bottom) {
            val f = (bottom - y).toFloat() / hc
            val wRow = R * sqrt((1f - f * f).coerceAtLeast(0f)) * 0.98f + 1f
            for (dx in -wRow.toInt()..wRow.toInt()) {
                val blue = panelAt(dx / wRow) % 2 == 0
                val lit = dx > -wRow * 0.2f // 오른쪽 위에서 빛이 온다
                val col = if (blue) (if (y >= bottom - 1 || !lit) T.blueLo else T.blue) else (if (y >= bottom - 1 || !lit) T.whiteLo else T.white)
                l.set(ax + dx, y, col)
            }
        }
        val edge = (0..8).map { k -> ax + (sin((-90 + 22.5 * k) * PI / 180) * R).roundToInt() }
        for (k in 0 until 8) {
            val xa = edge[k]; val xb = edge[k + 1]; val col = if (k % 2 == 0) T.blue else T.white
            if (xb - xa >= 3) l.hline(xa + 1, xb - 1, bottom + 1, col)
            if (xb - xa >= 6) l.hline(xa + 2, xb - 2, bottom + 2, col)
        }
        l.rect(ax, ay - 3, 2, 3, T.lemon)
        p.blit(l.outlined(), 0, 0)
    }

    /** 선베드(위에서 비스듬히 본 모습)와 그 위의 "나". */
    private fun lounger(p: Pix, look: Look) {
        val l = layer(); val x0 = 43; val x1 = 74
        l.rect(x0 + 1, 144, 2, 4, T.woodLo); l.rect(x1 - 2, 144, 2, 4, T.woodLo)           // 다리
        l.rect(x0, 96, x1 - x0 + 1, 15, T.white)                                             // 등받이
        l.rect(x0, 111, x1 - x0 + 1, 30, T.white)                                            // 매트
        for (y in 96..140) if ((y - 96) % 6 >= 4) l.hline(x0, x1, y, T.blue)                 // 줄무늬
        l.hline(x0, x1, 110, T.whiteLo); l.hline(x0, x1, 111, T.whiteLo)                     // 등받이가 꺾이는 곳
        l.rect(x0, 141, x1 - x0 + 1, 3, T.wood)                                              // 앞 테두리
        p.blit(l.outlined(), 0, 0)

        val me = layer(); val cx = x0 + (x1 - x0 + 1) / 2 - Chibi.W / 2
        // 다리: 선베드를 따라 보는 사람 쪽으로 뻗는다
        me.rect(cx + 3, 116, 10, 4, look.shorts)
        me.rect(cx + 3, 120, 4, 9, look.skin); me.rect(cx + 9, 120, 4, 9, look.skin)
        me.vline(cx + 6, 120, 128, look.skinLo); me.vline(cx + 12, 120, 128, look.skinLo)
        me.rect(cx + 3, 129, 4, 3, look.shoe); me.rect(cx + 9, 129, 4, 3, look.shoe)
        p.blit(me.outlined(), 0, 0)
        p.blit(Chibi.draw(look, reading = true), cx, 97 - Chibi.TOP)
    }

    private fun bush(l: Pix, bx: Int, by: Int, rad: Float, col: Int, lo: Int, hi: Int, flower: Int, r: Rng) {
        l.blit(Stuff.pot, bx - 5, by - 7)
        val cy = by - 7 - (rad * 0.7f).toInt()
        l.disc(bx, cy, rad, col); l.disc(bx - 2, cy + 2, rad * 0.7f, lo); l.disc(bx + 1, cy - 1, rad * 0.75f, col)
        repeat((rad * 2).toInt()) { val a = r.f() * 6.283f; val d = r.f() * rad * 0.9f; l.set(bx + (cos(a) * d).roundToInt(), cy + (sin(a) * d).roundToInt(), hi) }
        repeat((rad * 1.6f).toInt()) {
            val a = r.f() * 6.283f; val d = r.f() * rad * 0.85f; val x = bx + (cos(a) * d).roundToInt(); val y = cy + (sin(a) * d).roundToInt()
            l.set(x, y, flower); l.set(x + 1, y, flower)
        }
    }

    private fun spikes(l: Pix, bx: Int, by: Int, r: Rng) { // 라벤더: 가는 줄기 끝에 보라색 이삭
        l.blit(Stuff.pot, bx - 5, by - 7)
        l.ellipse(bx, by - 9, 5f, 2.4f, T.leafLo); l.ellipse(bx, by - 10, 4f, 1.6f, T.leaf)
        for (k in -3..3) {
            val h = 7 + r.i(6); val x = bx + k * 2
            l.vline(x, by - 10 - h, by - 10, T.leaf)
            l.vline(x, by - 10 - h, by - 10 - h + 3, if (k % 2 == 0) T.purple else T.purpleLo)
        }
    }

    private fun olive(l: Pix, bx: Int, by: Int, r: Rng) {
        l.blit(Stuff.pot, bx - 5, by - 7)
        val top = by - 34
        for (t in 0..24) { val x = bx + (sin(t / 24f * 3.4f) * 2f).roundToInt(); l.set(x, by - 8 - t, T.wood); l.set(x + 1, by - 8 - t, T.woodLo) }
        l.line(bx, by - 26, bx - 7, by - 34, T.wood); l.line(bx + 1, by - 24, bx + 8, by - 33, T.wood)
        val blobs = listOf(Triple(bx - 8, top - 2, 7f), Triple(bx + 8, top - 1, 7f), Triple(bx, top - 7, 8f), Triple(bx + 1, top + 1, 6f))
        for ((x, y, rad) in blobs) l.disc(x, y, rad, T.oliveLo)
        for ((x, y, rad) in blobs) l.disc(x + 1, y - 1, rad - 1.5f, T.olive)
        for ((x, y, rad) in blobs) repeat((rad * 3).toInt()) {
            val a = r.f() * 6.283f; val d = r.f() * rad * 0.8f
            val px = x + 1 + (cos(a) * d).roundToInt(); val py = y - 2 + (sin(a) * d * 0.8f).roundToInt()
            l.set(px, py, T.leafHi); if (r.f() < 0.5f) l.set(px + 1, py, T.leafHi)
        }
        repeat(5) { val (x, y, rad) = blobs[r.i(blobs.size)]; l.set(x + r.i(rad.toInt()) - 2, y + r.i(rad.toInt()), T.dark) }
    }

    private fun bougainvillea(p: Pix, r: Rng) {
        val l = layer()
        val blooms = listOf(Triple(3, WALL - 2, 6f), Triple(12, WALL - 5, 5f), Triple(21, WALL, 5f), Triple(6, WALL + 8, 5f), Triple(30, WALL - 2, 4f), Triple(2, WALL + 17, 4f), Triple(15, WALL + 9, 3f))
        for ((x, y, rad) in blooms) l.disc(x, y, rad, T.leafLo)
        for ((x, y, rad) in blooms) repeat((rad * rad * 1.4f).toInt()) {
            val a = r.f() * 6.283f; val d = r.f() * rad * 0.9f
            val fx = x + (cos(a) * d).roundToInt(); val fy = y + (sin(a) * d).roundToInt()
            val col = when (r.i(7)) { 0 -> T.leaf; 1, 2 -> T.pinkLo; else -> T.pink }
            l.set(fx, fy, col); if (col != T.leaf && r.f() < 0.5f) l.set(fx + 1, fy, col)
        }
        p.blit(l.outlined(), 0, 0)
    }

    /** 직접 놓기 화면: 칸이 보이고, 든 물건과 놓을 수 있는 칸이 표시된다. */
    private fun editOverlay(p: Pix) {
        for (y in FLOOR until H) for (x in 0 until W) {
            val onLine = x % TILE_W == 0 || (y - FLOOR) % TILE_H == 0
            if (onLine && (x + y) % 2 == 0) p.set(x, y, T.white)
        }
        // 놓을 수 있는 칸 둘(연두), 들고 있는 책 더미
        for ((tx, ty) in listOf(4 to 5, 5 to 5)) {
            val x = tx * TILE_W; val y = FLOOR + ty * TILE_H
            for (j in 1 until TILE_H) for (i in 1 until TILE_W) if ((i + j) % 2 == 0) p.set(x + i, y + j, T.leafHi)
            p.rect(x, y, TILE_W + 1, 1, T.leafLo); p.rect(x, y + TILE_H, TILE_W + 1, 1, T.leafLo)
            p.rect(x, y, 1, TILE_H, T.leafLo); p.rect(x + TILE_W, y, 1, TILE_H + 1, T.leafLo)
        }
        val s = Stuff.books; val lx = 4 * TILE_W + 4; val ly = FLOOR + 5 * TILE_H - 4
        p.shade(lx + s.w / 2, ly + s.h + 5, s.w / 2f, 2f)
        p.blit(s.padded().outlined(T.white), lx - 1, ly - 1)
    }
}

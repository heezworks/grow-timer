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
    val sea = c(0x3FA9D6); val seaLo = c(0x2B80C0); val seaHi = c(0x93DEEA); val seaDeep = c(0x236BAE); val isle = c(0x7FC3A6)
    val wall = c(0xFFF4DF); val wallLo = c(0xEBD3BC); val wallSh = c(0xC9A9B5); val wallDot = c(0xDDC2AC)
    val floorA = c(0xE9BC92); val floorB = c(0xE2AE84); val grout = c(0xC48A66); val floorHi = c(0xF3CFA8); val floorLo = c(0xD39B74)
    val wood = c(0xBF7F58); val woodLo = c(0x92594A); val woodHi = c(0xE0AC7E)
    val leaf = c(0x62B65C); val leafLo = c(0x3B8B55); val leafHi = c(0xA9DE7C); val olive = c(0x8DBA90); val oliveLo = c(0x5B8E74)
    val terra = c(0xE2805A); val terraLo = c(0xB85B4C); val terraHi = c(0xF6A87E)
    val lemon = c(0xFFD95E); val lemonLo = c(0xEFAC3C)
    val pink = c(0xF58FB4); val pinkLo = c(0xD4608F); val red = c(0xEC6A5E); val purple = c(0xA98BE0); val purpleLo = c(0x7C63B8)
    val blue = c(0x4F8FE0); val blueLo = c(0x3A6FC0)
    val white = c(0xFFFDF7); val whiteLo = c(0xE4DCE6)
    val navy = c(0x3C4A7A); val dark = c(0x3B2A45)
    val blush = c(0xF7A8A0)
}

fun darker(v: Int): Int = (0xFF shl 24) or (((v shr 16 and 255) * 0.78f).toInt() shl 16) or (((v shr 8 and 255) * 0.72f).toInt() shl 8) or ((v and 255) * 0.84f).toInt()

/** 옷·머리의 그늘 색: 조금 어둡고 보라 쪽으로. */
fun shadeOf(v: Int): Int = (0xFF shl 24) or (((v shr 16 and 255) * 0.86f).toInt() shl 16) or (((v shr 8 and 255) * 0.80f).toInt() shl 8) or ((v and 255) * 0.90f).toInt()

/** 겹: 따로 그린 뒤 외곽선을 두르고 장면에 얹는다. */
fun layer() = Pix(TopScene.W, TopScene.H)

/** 닿은 면의 짙은 색(외곽선용). */
fun edgeOf(n: Int): Int {
    val r = ((n shr 16 and 255) * 0.36f + 74 * 0.26f).toInt(); val g = ((n shr 8 and 255) * 0.30f + 48 * 0.26f).toInt(); val b = ((n and 255) * 0.36f + 73 * 0.26f).toInt()
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
}

/** 겹에 외곽선을 두른다. soft면 한 색(자두색)이 아니라 닿은 면의 짙은 색으로 — 딱딱한 테가 풀린다. */
fun Pix.outlined(col: Int = T.line, soft: Boolean = true): Pix {
    val o = Pix(w, h)
    for (y in 0 until h) for (x in 0 until w) {
        val v = get(x, y)
        if (v != 0) { o.d[y * w + x] = v; continue }
        val n = intArrayOf(get(x, y + 1), get(x, y - 1), get(x + 1, y), get(x - 1, y)).firstOrNull { it != 0 } ?: continue
        o.d[y * w + x] = if (soft) edgeOf(n) else col
    }
    return o
}

/** 글자 격자에 박아 둔 외곽선(O)을 닿은 면의 짙은 색으로 바꾼다. */
fun Pix.soften(): Pix {
    val out = d.copyOf()
    for (y in 0 until h) for (x in 0 until w) if (get(x, y) == T.line) {
        val n = intArrayOf(get(x, y + 1), get(x, y - 1), get(x + 1, y), get(x - 1, y)).firstOrNull { it != 0 && it != T.line } ?: continue
        out[y * w + x] = edgeOf(n)
    }
    for (i in out.indices) d[i] = out[i]
    return this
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
// 22칸 너비(머리카락 여유 포함), 키 28칸. 머리 10줄 : 몸 18줄 = 약 2.8등신. 어깨가 머리보다 좁고 다리가 길다
// (주인 2026-12-02 "대갈통 너무 크다" → "스타듀랑 비슷하게": 비율과 명암 넣는 방식만 그 계열로, 그림은 우리 것).
// 얼굴은 눈 + 볼 + 입(D73).

enum class Hair { SHORT, PART, BUZZ, SPIKY, BOWL, BOB, LONG, WAVY, PONY, PIGTAILS, BRAIDS, BUN, TWIN, AFRO }
enum class Headwear { NONE, STRAW, CAP, BEANIE, RIBBON, FLOWER, BAND, HEADPHONES }
enum class Eyewear { NONE, GLASSES, SHADES }
enum class Top { STRIPE, PLAIN, DOTS }
enum class Pose { STAND, BOOK }
enum class Bottom { SHORTS, PANTS }
data class Look(
    val skin: Int = 0, val hair: Hair = Hair.SHORT, val hairColor: Int = 0, val headwear: Headwear = Headwear.NONE, val eyewear: Eyewear = Eyewear.NONE,
    val top: Top = Top.STRIPE, val shirt: Int = T.white, val accent: Int = T.blue, val shorts: Int = T.navy, val wearColor: Int = T.blue,
    val bottom: Bottom = Bottom.SHORTS, val shoe: Int = T.wood,
)

object Chibi {
    const val W = 22; const val PAD = 6 // 위 여백(올림머리·모자 자리)
    val SKINS = listOf(c(0xFFDDBF) to c(0xEFB191), c(0xF3C39A) to c(0xD79A74), c(0xC98E66) to c(0xA26B4E), c(0x9A6248) to c(0x76463A))
    val HAIRS = listOf(c(0x7A4B3A) to c(0x9C6A4E), c(0x3B2F45) to c(0x5A4A66), c(0xF2C56B) to c(0xFBE09A), c(0xD9684F) to c(0xF08E6E),
        c(0xF58FB4) to c(0xFBB9CF), c(0xB98A5E) to c(0xD8B085), c(0x8FA3B8) to c(0xB9C8D6), c(0x6FB3A8) to c(0x9BD3C6))

    // 머리: 머리카락이 두개골보다 한 칸씩 부풀고(옆머리가 눈높이까지 내려온다), 앞머리는 갈래로 나뉜다.
    // 밝은 띠(h)와 옆·아래 그늘(j)로 3단 명암. 앞머리 사이로 이마(s)가 보인다
    private const val HEAD = """
.......OOOOOOOO.......
.....OOHHhhhHHHOO.....
....OHHhhHHHHHHHjO....
....OHHHHHHHHHHHjO....
....OjHHsHHssHHHjO....
....OjHSSSSSSSSHjO....
....OjSSeSSSSeSSjO....
.....OSSeSSSSeSSO.....
.....OSkSSmmSSkSO.....
......OsSSSSSSsO......
"""
    // 머리 위쪽을 통째로 바꾸는 모양(줄 번호 = 머리 맨 윗줄 기준, 6번째 줄까지 덮는다)
    private val TOPS = mapOf(
        Hair.BUZZ to (0 to """
.......OOOOOOOO.......
......OjHHHHHHjO......
.....OjHHHHHHHHjO.....
.....OjHHHHHHHHjO.....
.....OSSSSSSSSSSO.....
.....OSSSSSSSSSSO.....
.....OSSeSSSSeSSO.....
"""),
        Hair.BOWL to (0 to """
.......OOOOOOOO.......
.....OOHHhhhHHHOO.....
....OHHHhhHHHHHHjO....
...OHHHHHHHHHHHHHjO...
...OjHHHHHHHHHHHHjO...
...OjjjjjjjjjjjjjjO...
....OjSSeSSSSeSSjO....
"""),
        Hair.PART to (0 to """
.......OOOOOOOO.......
.....OOHHhhhHHHOO.....
....OHHhhHHHHHHHjO....
....OHHHHHHHHHHHjO....
....OjHHHHHHsSSHjO....
....OjHHHHSSSSSSjO....
....OjSSeSSSSeSSjO....
"""),
    )
    // 몸: 팔은 2칸 굵기로 몸통 옆에 붙고(사이는 그늘 v), 소매 두 줄 아래로 맨팔. 다리(G·g)는 반바지면 살, 긴바지면 바지색. 신발은 따로
    private const val BODY_STAND = """
........OssssO........
......OOWWWWWWOO......
.....OWWvAAAAvWWO.....
.....OWWvWWWWvWWO.....
.....OSSvAAAAvSSO.....
.....OSSvWWWWvSSO.....
.....OSSvAAAAvSSO.....
.....OSSvWWWWvSSO.....
.....OSsnNNNNnsSO.....
.....OOOnNNNNnOOO.....
.......OnNNNNNO.......
.......OnNOONNO.......
.......OgGOOgGO.......
.......OgGOOgGO.......
.......OgGOOgGO.......
.......OgGOOgGO.......
......OTTtOOTTtO......
......OOOOOOOOOO......
"""
    // 선베드에 기대앉아 책을 읽는다. 다리는 보는 쪽으로 뻗어 짧게 보인다
    private const val BODY_BOOK = """
........OssssO........
......OOWWWWWWOO......
.....OWWvAAAAvWWO.....
.....OWWvWWWWvWWO.....
.....OSSRRRRRRSSO.....
......OStRwwRRSO......
.......OtRwwRRO.......
.......OOOOOOOO.......
.......OnNNNNNO.......
.......OnNNNNNO.......
.......OgGOOgGO.......
.......OgGOOgGO.......
.......OgGOOgGO.......
......OTTtOOTTtO......
......OOOOOOOOOO......
"""
    // 뒤에 깔리는 머리
    private val BACK = mapOf(
        Hair.BOB to (3 to """
...OHH..........HHO...
...OHH..........HHO...
...OHH..........HHO...
...OHH..........HHO...
...OHHH........HHHO...
...OHHH........HHHO...
....OHHH......HHHO....
.....OOO......OOO.....
"""),
        Hair.LONG to (3 to """
...OHH..........HHO...
...OHH..........HHO...
...OHH..........HHO...
...OHH..........HHO...
...OHH..........HHO...
...OHH..........HHO...
..OHHH..........HHHO..
..OHHH..........HHHO..
..OHHH..........HHHO..
..OHHH..........HHHO..
..OHHH..........HHHO..
..OHHH..........HHHO..
..OHHH..........HHHO..
...OHH..........HHO...
....OO..........OO....
"""),
        Hair.WAVY to (2 to """
...OHH..........HHO...
..OHHH..........HHHO..
..OHHH..........HHHO..
.OHHHH..........HHHHO.
.OHHHH..........HHHHO.
..OHHH..........HHHO..
..OHHH..........HHHO..
.OHHHH..........HHHHO.
.OHHHH..........HHHHO.
..OHHH..........HHHO..
...OHH..........HHO...
....OO..........OO....
"""),
        Hair.PONY to (1 to """
................OOOO..
...............OCHHHO.
................OHHHHO
................OHHHHO
.................OHHHO
.................OHHHO
..................OHHO
..................OHO.
...................O..
"""),
        Hair.PIGTAILS to (4 to """
...OO............OO...
..OHHC..........CHHO..
.OHHHO..........OHHHO.
.OHHHO..........OHHHO.
.OHHHO..........OHHHO.
.OHHHO..........OHHHO.
..OHHO..........OHHO..
..OHO............OHO..
...O..............O...
"""),
        Hair.BRAIDS to (5 to """
....OO..........OO....
...OHHO........OHHO...
...OhHO........OHhO...
...OHHO........OHHO...
...OhHO........OHhO...
...OHHO........OHHO...
...OhHO........OHhO...
...OHHO........OHHO...
...OCCO........OCCO...
...OHHO........OHHO...
....OO..........OO....
"""),
        Hair.BUN to (-4 to """
.........OOOO.........
........OHHhHO........
........OHHHHO........
........OHHHHO........
"""),
        Hair.TWIN to (-3 to """
.....OOO......OOO.....
....OHhHO....OHhHO....
....OHHHO....OHHHO....
.....OHHO....OHHO.....
"""),
        Hair.AFRO to (-3 to """
.......OOOOOOOO.......
.....OOHHHHHHHHOO.....
...OOHHHHHhhHHHHHOO...
..OHHHHHHHHHhHHHHHHO..
..OHHHHHHHHHHHHHHHHO..
.OHHHHHHHHHHHHHHHHHHO.
.OHHHHHHHHHHHHHHHHHHO.
.OHHHH..........HHHHO.
.OHHHH..........HHHHO.
..OHHH..........HHHO..
..OHH............HHO..
...OO............OO...
"""),
    )
    private val WEAR = mapOf(
        Headwear.STRAW to (-3 to """
........OOOOOO........
.......OLLLLLLO.......
.......OCCCCCCO.......
...OOOOLLLLLLLLOOOO...
..OLLLLLLLLLLLLLLLLO..
...OOllllllllllllOO...
"""),
        Headwear.CAP to (-1 to """
.......OOOOOOOO.......
......OCCCCCCCCO......
.....OCCCCCwCCCCO.....
.....OCCCCCCCCCCO.....
....OccccccccccccO....
.....OOOOOOOOOOOO.....
"""),
        Headwear.BEANIE to (-3 to """
.........OOOO.........
.........OwwO.........
.......OOCCCCOO.......
......OCCCCCCCCO......
.....OCCCCCCCCCCO.....
.....OccccccccccO.....
.....OccccccccccO.....
"""),
        Headwear.RIBBON to (-2 to """
....OO.OO.............
...OCCOCCO............
....OCCCO.............
...OCCOCCO............
....OO.OO.............
"""),
        Headwear.FLOWER to (1 to """
.............OCO......
............OCLCO.....
.............OCO......
"""),
    )

    fun draw(look: Look, pose: Pose = Pose.STAND): Pix {
        val (skin, skinLo) = SKINS[look.skin]; val (hair, hairHi) = HAIRS[look.hairColor]
        val stripe = if (look.top == Top.STRIPE) look.accent else look.shirt
        val m = mapOf(
            'O' to T.line, 'S' to skin, 's' to skinLo, 'H' to hair, 'h' to hairHi,
            'e' to T.dark, 'k' to T.blush, 'm' to c(0xD9756B),
            'W' to look.shirt, 'A' to stripe, 'N' to look.shorts, 'T' to look.shoe, 'v' to shadeOf(look.shirt), 'n' to shadeOf(look.shorts), 'j' to shadeOf(hair), 't' to shadeOf(look.shoe), 'x' to T.white,
            'G' to (if (look.bottom == Bottom.PANTS) look.shorts else skin), 'g' to (if (look.bottom == Bottom.PANTS) shadeOf(look.shorts) else skinLo),
            'R' to T.terra, 'w' to T.white, 'L' to T.lemon, 'l' to T.lemonLo, 'C' to look.wearColor, 'c' to darker(look.wearColor),
        )
        val body = if (pose == Pose.BOOK) BODY_BOOK else BODY_STAND
        val p = Pix(W, PAD + 10 + body.trim('\n').lines().size)
        BACK[look.hair]?.let { (row, g) -> p.blit(sprite(g, m), 0, PAD + row) }
        p.blit(sprite(body, m), 0, PAD + 10)
        if (look.top == Top.DOTS && pose == Pose.STAND) for ((x, y) in listOf(9 to 12, 12 to 13, 10 to 14, 11 to 12, 12 to 15, 9 to 16, 11 to 17)) p.set(x, PAD + y, look.accent)
        p.blit(sprite(HEAD, m), 0, PAD)
        TOPS[look.hair]?.let { (row, g) -> for (y in PAD + row until PAD + 7) for (x in 0 until W) p.d[y * W + x] = 0; p.blit(sprite(g, m), 0, PAD + row) }
        if (look.hair == Hair.SPIKY) for (x in listOf(6, 9, 12, 15)) { // 뾰족머리: 머리 위로 솟은 끝 넷
            p.set(x, PAD - 2, hairHi); p.hline(x - 1, x + 1, PAD - 1, hair); p.set(x, PAD - 3, T.line); p.set(x - 1, PAD - 2, T.line); p.set(x + 1, PAD - 2, T.line)
        }
        if (look.hair == Hair.SPIKY) { p.set(4, PAD - 1, T.line); p.set(17, PAD - 1, T.line); p.hline(5, 16, PAD - 1, hair) }
        mergeHair(p, hair, hairHi, shadeOf(hair))
        when (look.eyewear) {
            Eyewear.GLASSES -> { // 윗테와 옆테만(볼과 입을 가리지 않게)
                val fr = c(0x8A6A5A)
                for (ex in listOf(8, 13)) { p.hline(ex - 1, ex + 1, PAD + 5, fr); p.set(ex - 1, PAD + 6, fr); p.set(ex + 1, PAD + 6, fr); p.set(ex - 1, PAD + 7, fr); p.set(ex + 1, PAD + 7, fr) }
                p.hline(10, 11, PAD + 6, fr)
            }
            Eyewear.SHADES -> { p.rect(7, PAD + 6, 3, 2, T.dark); p.rect(12, PAD + 6, 3, 2, T.dark); p.hline(10, 11, PAD + 6, T.dark); p.set(7, PAD + 6, T.purple); p.set(12, PAD + 6, T.purple) }
            else -> {}
        }
        WEAR[look.headwear]?.let { (row, g) -> p.blit(sprite(g, m), 0, PAD + row) }
        when (look.headwear) {
            Headwear.BAND -> p.hline(6, 15, PAD + 2, look.wearColor)
            Headwear.HEADPHONES -> {
                p.hline(7, 14, PAD - 1, T.dark); p.set(6, PAD, T.dark); p.set(15, PAD, T.dark); p.set(5, PAD + 1, T.dark); p.set(16, PAD + 1, T.dark)
                for (x0 in listOf(3, 16)) { p.rect(x0, PAD + 3, 3, 5, T.line); p.rect(x0 + (if (x0 == 3) 0 else 1), PAD + 4, 2, 3, look.wearColor) }
            }
            else -> {}
        }
        return p.soften()
    }

    /** 머리카락 덩어리 안에 남은 외곽선을 지운다(뒤 머리와 머리통이 한 덩어리로 보이게). */
    private fun mergeHair(p: Pix, hair: Int, hi: Int, lo: Int) {
        fun isHair(x: Int, y: Int) = p.get(x, y).let { it == hair || it == hi || it == lo }
        repeat(2) {
            val hits = ArrayList<Pair<Int, Int>>()
            for (y in 0 until p.h) for (x in 0 until p.w) if (p.get(x, y) == T.line && ((isHair(x - 1, y) && isHair(x + 1, y)) || (isHair(x, y - 1) && isHair(x, y + 1)))) hits += x to y
            for ((x, y) in hits) p.set(x, y, hair)
        }
    }
    val ME = Look(headwear = Headwear.STRAW)
}

// ───────────── 정물 ─────────────
// 모두 같은 규칙: 윗면이 조금 보이고 앞면이 보인다(위에서 비스듬히). 빛은 오른쪽 위.

object Stuff {
    private val M = mapOf(
        'O' to T.line, 'w' to T.white, 'v' to T.whiteLo, 'G' to T.woodHi, 'g' to T.wood, 'k' to T.woodLo, 'd' to T.dark,
        'T' to T.terra, 't' to T.terraLo, 'h' to T.terraHi, 'L' to T.lemon, 'l' to T.lemonLo, 'P' to T.pink, 'p' to T.pinkLo,
        'B' to T.blue, 'b' to T.blueLo, 'E' to T.leaf, 'e' to T.leafLo, 'Y' to T.lemon, 'N' to T.navy, 'n' to c(0x5868A0), 'r' to T.red, 'a' to T.seaHi, 's' to c(0x6B4A3F),
    )
    val pot = sprite("""
..OOOOOOO..
.OsssssssO.
OhTTTTTTTtO
OOOOOOOOOOO
.OhTTTTTtO.
.OhTTTTTtO.
.OTTTTTTtO.
..OTTTTtO..
..OOOOOOO..
""", M).soften()
    val bigPot = sprite("""
..OOOOOOOOO..
.OsssssssssO.
OhTTTTTTTTTtO
OOOOOOOOOOOOO
.OhTTTTTTTtO.
.OhTTTTTTTtO.
.OhTTTTTTTtO.
..OTTTTTTtO..
..OTTTTTTtO..
...OOOOOOO...
""", M).soften()
    val guitar = sprite("""
...OOO...
..OwwwO..
...OkO...
...OkO...
...OkO...
...OkO...
..OOkOO..
.OGGkGGO.
OGGGkGGGO
OGGdddGGO
.OGGdGGO.
.OGGGGGO.
OGGGGGGGO
OGGwwwGGO
OGGGGGGGO
OgGGGGGgO
.OggggggO
..OOOOOO.
""", M).soften()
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
""", M).soften()
    val hat = sprite("""
.....OOOOOO.....
....OLLLLLLO....
....OBBBBBBO....
.OOOLLLLLLLLOOO.
OLLLLLLLLLLLLLLO
.OOlllllllllllOO
...OOOOOOOOOOO..
""", M).soften()
    val lantern = sprite("""
..OOO..
..OkO..
.OOOOO.
.OgggO.
OkYYYkO
OkYwYkO
OkYYYkO
OkYYYkO
.OkkkO.
.OOOOO.
""", M).soften()
    val pitcher = sprite("""
.OOOOO..
OaaaaaOO.
OLLLLLOaO
OLlLLLOaO
OLLLlLOO.
OLLLLLO..
.OOOOO...
""", M).soften()
    val glass = sprite("""
...P.
..P..
OaPaO
OLLLO
OLlLO
.OOO.
""", M).soften()
    val books = sprite("""
.OOOOOOOOOO.
OhhhhhhhhhhO
OhhhhhhhhhhO
OOOOOOOOOOOO
OTTTTTTTTTwO
OOOOOOOOOOOO
OBBBBBBBBBwO
OOOOOOOOOOOO
OEEEEEEEEEwO
OOOOOOOOOOOO
""", M).soften()
    val camera = sprite("""
..OOO.....
.OnnnOOOO.
OnnnnnnnnO
ONNNNNNNLO
ONNOOONNNO
ONOaaaONNO
ONNOOONNNO
OOOOOOOOOO
""", M).soften()
    val sandals = sprite("""
.OO..OO.
OTTOOTTO
OtTOOtTO
OTTOOTTO
OTTOOTTO
.OO..OO.
""", M).soften()

    /** 놓일 자리: 아직 없는 물건은 점선 윤곽만 보인다(도감의 빈 칸과 같은 생각). */
    fun ghost(s: Pix): Pix {
        val o = Pix(s.w, s.h)
        for (y in 0 until s.h) for (x in 0 until s.w) if (s.get(x, y) != 0 && (x + y) % 2 == 0) {
            val edge = s.get(x - 1, y) == 0 || s.get(x + 1, y) == 0 || s.get(x, y - 1) == 0 || s.get(x, y + 1) == 0
            if (edge) o.set(x, y, T.woodLo)
        }
        return o
    }
}

// ───────────── 장면 ─────────────
// 크기의 기준: 타일 한 칸 = 16×12(깊이는 0.75배로 눌린다). 캐릭터 = 타일 한 칸 안에 서고(몸 10칸, 머리 12칸), 키는 두 칸 남짓.

data class TopInput(val seed: Long, val things: Int, val look: Look = Chibi.ME, val slots: Boolean = false, val plants: Int = 3)

object TopScene {
    const val W = 180; const val H = 180
    private const val HORIZON = 22; private const val WALL = 54; private const val FLOOR = 71
    private const val TILE_W = 16; private const val TILE_H = 12

    fun build(inp: TopInput): Pix {
        val p = Pix(W, H); val r = Rng(inp.seed)
        // 하늘과 구름
        p.rect(0, 0, W, HORIZON, T.sky0); p.rect(0, 13, W, HORIZON - 13, T.sky1)
        for (x in 0 until W) if (x % 2 == 0) p.set(x, 12, T.sky1)
        cloud(p, 12, 5, 22); cloud(p, 120, 9, 16); cloud(p, 72, 2, 10)
        // 먼 섬과 바다: 멀수록 밝고 가까울수록 짙다. 물결은 짧은 활 모양
        p.ellipse(150, HORIZON, 22f, 4f, T.isle); p.ellipse(146, HORIZON, 12f, 2.4f, T.leaf)
        p.rect(0, HORIZON, W, WALL - HORIZON, T.sea)
        p.rect(0, HORIZON, W, 2, T.seaHi)
        p.rect(0, WALL - 16, W, 16, T.seaLo); p.rect(0, WALL - 6, W, 6, T.seaDeep)
        for (x in 0 until W) { if ((x / 3) % 2 == 0) p.set(x, WALL - 17, T.seaLo); if ((x / 2) % 3 == 0) p.set(x, WALL - 7, T.seaDeep) }
        repeat(22) {
            val x = r.i(W); val y = HORIZON + 4 + r.i(WALL - HORIZON - 7); val len = 2 + r.i(4)
            val col = if (y > WALL - 16) T.sea else T.seaHi
            p.hline(x, x + len, y, col); p.set(x - 1, y + 1, col); p.set(x + len + 1, y + 1, col)
        }
        val bx = 104 + r.i(16); val boat = layer()
        for (k in 0..5) boat.hline(bx - k, bx, HORIZON + 1 + k, T.white)
        boat.hline(bx - 6, bx + 3, HORIZON + 7, T.terra)
        p.blit(boat.outlined(), 0, 0)
        p.hline(bx - 8, bx + 5, HORIZON + 9, T.seaHi)

        // 바닥: 결이 있는 타일. 타일마다 왼쪽 위 모서리는 밝고 오른쪽 아래는 어둡다, 군데군데 점
        for (y in FLOOR until H) for (x in 0 until W) {
            val tx = x / TILE_W; val ty = (y - FLOOR) / TILE_H; val ix = x % TILE_W; val iy = (y - FLOOR) % TILE_H
            val base = if ((tx + ty) % 2 == 0) T.floorA else T.floorB
            p.set(x, y, when {
                ix == 0 || iy == 0 -> T.grout
                ix == 1 || iy == 1 -> T.floorHi
                ix == TILE_W - 1 || iy == TILE_H - 1 -> T.floorLo
                else -> base
            })
        }
        // 몇 장은 조금 짙고, 한두 장은 금이 가 있다
        val vary = Rng(inp.seed * 17 + 3)
        for (ty in 0..(H - FLOOR) / TILE_H) for (tx in 0 until W / TILE_W + 1) if (vary.f() < 0.16f) {
            for (y in FLOOR + ty * TILE_H + 2 until minOf(H, FLOOR + (ty + 1) * TILE_H - 1)) for (x in tx * TILE_W + 2 until minOf(W, (tx + 1) * TILE_W - 1)) p.set(x, y, T.floorLo)
            if (vary.f() < 0.4f) { val cx = tx * TILE_W + 4 + vary.i(6); val cy = FLOOR + ty * TILE_H + 3; p.line(cx, cy, cx + 3, cy + 3, T.grout); p.line(cx + 3, cy + 3, cx + 2, cy + 6, T.grout) }
        }
        val speck = Rng(inp.seed * 31 + 5)
        repeat(170) { val x = speck.i(W); val y = FLOOR + speck.i(H - FLOOR); if (p.get(x, y) == T.floorA || p.get(x, y) == T.floorB) p.set(x, y, if (speck.f() < 0.6f) T.floorLo else T.floorHi) }
        // 난간(회벽): 윗면(덮개돌)과 앞면. 앞면에는 돌 이음매와 거친 점
        p.rect(0, WALL, W, 6, T.wall); p.rect(0, WALL + 6, W, FLOOR - WALL - 6, T.wallLo)
        p.hline(0, W - 1, WALL - 1, edgeOf(T.wall)); p.hline(0, W - 1, WALL + 5, T.wallLo); p.hline(0, W - 1, WALL + 6, T.wallSh); p.hline(0, W - 1, FLOOR, edgeOf(T.wallLo))
        var jx = 14; while (jx < W) { p.vline(jx, WALL, WALL + 4, T.wallLo); jx += 30 }
        jx = 28; while (jx < W) { p.vline(jx, WALL + 8, FLOOR - 1, T.wallDot); jx += 30 }
        repeat(60) { val x = speck.i(W); val y = WALL + 8 + speck.i(FLOOR - WALL - 9); p.set(x, y, T.wallDot) }
        for (x in 0 until W) for (y in FLOOR + 1..FLOOR + 3) p.shade(x, y, 0.6f, 0.6f)

        rug(p, 28, 128, 68, 26)
        // 그늘 먼저: 파라솔, 탁자, 큰 화분
        p.shade(62, 114, 26f, 13f); p.shade(100, 129, 10f, 2.4f); p.shade(152, 126, 11f, 3f)

        // 난간 위 화분들(다 키운 식물이 여기 줄지어 선다)
        val back = layer()
        if (inp.plants >= 2) spikes(back, 112, WALL + 5, r)
        if (inp.plants >= 3) bush(back, 138, WALL + 5, 6f, r)
        p.blit(back.outlined(), 0, 0)
        bougainvillea(p, r)
        repeat(14) { val x = r.i(44); val y = FLOOR + 3 + r.i(22 - x / 3); p.set(x, y, if (r.f() < 0.5f) T.pink else T.pinkLo) } // 떨어진 꽃잎
        planter(p, 84, FLOOR - 3, r)
        slot(p, inp, 5, Stuff.guitar, 124, FLOOR - 12, shadow = false) // 기타는 난간에 기대어 있다

        parasolPole(p, 62)
        lounger(p, inp.look)
        parasol(p, 62, 55)

        // 탁자: 둥근 윗면이 보인다
        val tb = layer()
        tb.rect(99, 120, 3, 9, T.wood); tb.vline(101, 120, 128, T.woodLo); tb.ellipse(100, 129, 5f, 1.6f, T.woodLo)
        tb.ellipse(100, 118, 9.5f, 4.5f, T.whiteLo); tb.ellipse(100, 116, 9.5f, 4.5f, T.white)
        p.blit(tb.outlined(), 0, 0)
        slot(p, inp, 1, Stuff.pitcher, 93, 107, shadow = false); slot(p, inp, 2, Stuff.glass, 102, 110, shadow = false)

        // 큰 화분: 지금 키우는 올리브
        val tree = layer(); olive(tree, 152, 126, r); p.blit(tree.outlined(), 0, 0)

        // 바닥의 물건들: 러그 위에 모이고, 책과 등은 올리브 곁에
        slot(p, inp, 6, Stuff.basket, 34, 133); slot(p, inp, 4, Stuff.hat, 74, 143)
        slot(p, inp, 8, Stuff.camera, 56, 143); slot(p, inp, 9, Stuff.sandals, 74, 124)
        slot(p, inp, 3, Stuff.books, 124, 132); slot(p, inp, 7, Stuff.lantern, 140, 140)

        // 앞쪽: 낮은 화단이 화면 아래를 감싸고, 왼쪽 구석에 레몬 나무
        hedge(p, r)
        val lt = layer(); lemonTree(lt, 20, 178, r); p.blit(lt.outlined(), 0, 0)
        return p
    }

    private fun slot(p: Pix, inp: TopInput, n: Int, s: Pix, x: Int, y: Int, shadow: Boolean = true) {
        if (inp.things >= n) { if (shadow) p.shade(x + s.w / 2, y + s.h, s.w / 2f + 1, 1.8f); p.blit(s, x, y) }
        else if (inp.slots) p.blit(Stuff.ghost(s), x, y)
    }

    private fun cloud(p: Pix, x: Int, y: Int, w: Int) {
        p.hline(x + 4, x + w - 5, y, T.cloud); p.hline(x + 1, x + w - 1, y + 1, T.cloud); p.hline(x, x + w, y + 2, T.cloud)
        p.hline(x + 2, x + w - 2, y + 3, T.cloudLo)
    }

    private fun parasolPole(p: Pix, ax: Int) {
        val l = layer(); l.vline(ax, 66, 100, T.wood); l.vline(ax + 1, 66, 100, T.woodLo); p.blit(l.outlined(), 0, 0)
    }

    /** 파라솔: 위에서 비스듬히 보면 지붕 윗면이 넓게 보인다. 꼭지에서 여덟 폭이 퍼지고 가장자리는 물결. */
    private fun parasol(p: Pix, cx: Int, cy: Int) {
        val l = layer(); val rx = 33f; val ry = 17f; val ax = cx; val ay = cy - 5
        fun panel(x: Int, y: Int): Int {
            val a = kotlin.math.atan2((y - ay) * (rx / ry), (x - ax).toFloat()) + PI.toFloat()
            return (((a / (2 * PI.toFloat())) * 8f + 0.5f).toInt()) % 8
        }
        // 물결 끝단: 폭의 가운데마다 작은 둥근 자락
        for (k in 0 until 8) {
            val a = (k / 8f) * 2 * PI.toFloat() - PI.toFloat()
            val ex = ax + (cos(a) * rx * 0.97f).roundToInt(); val ey = cy + (sin(a) * ry * 0.97f).roundToInt() + (if (sin(a) > 0) 1 else 0)
            if (sin(a) > 0.2f) l.ellipse(ex, ey, 5f, 2.2f, if (k % 2 == 0) T.blueLo else T.whiteLo)
        }
        for (y in (cy - ry.toInt() - 1)..(cy + ry.toInt() + 1)) for (x in (cx - rx.toInt() - 1)..(cx + rx.toInt() + 1)) {
            val u = (x - cx) / rx; val v = (y - cy) / ry
            if (u * u + v * v > 1f) continue
            val blue = panel(x, y) % 2 == 0
            val low = v > 0.62f - u * 0.12f       // 아래쪽 가장자리는 그늘(지붕이 둥글다)
            l.set(x, y, if (blue) (if (low) T.blueLo else T.blue) else (if (low) T.whiteLo else T.white))
        }
        l.rect(ax, ay - 1, 2, 2, T.lemon)
        p.blit(l.outlined(), 0, 0)
    }

    /** 선베드: 나무 틀 안에 줄무늬 매트. 등받이는 세워져 앞면이 보인다. 그 위에 "나". */
    private fun lounger(p: Pix, look: Look) {
        val l = layer(); val x0 = 53; val x1 = 70
        l.rect(x0, 124, 2, 4, T.woodLo); l.rect(x1 - 1, 124, 2, 4, T.woodLo)        // 다리
        l.rect(x0, 88, x1 - x0 + 1, 36, T.wood)                                      // 나무 틀
        l.vline(x0, 88, 123, T.woodHi); l.vline(x1, 88, 123, T.woodLo); l.hline(x0, x1, 88, T.woodHi)
        l.rect(x0 + 1, 90, x1 - x0 - 1, 12, T.white)                                 // 등받이 앞면
        l.rect(x0 + 1, 103, x1 - x0 - 1, 18, T.white)                                // 매트 윗면
        for (y in 90..120) if ((y - 90) % 5 >= 3 && y != 102) l.hline(x0 + 1, x1 - 1, y, T.blue)
        l.hline(x0 + 1, x1 - 1, 102, T.whiteLo); l.vline(x0 + 1, 90, 120, T.whiteLo) // 꺾이는 곳, 왼쪽 그늘
        l.rect(x0, 121, x1 - x0 + 1, 3, T.wood); l.hline(x0, x1, 123, T.woodLo)      // 앞 테두리
        p.blit(l.outlined(), 0, 0)
        p.blit(Chibi.draw(look, Pose.BOOK), 62 - Chibi.W / 2, 82 - Chibi.PAD)
    }

    /** 러그: 테라코타 바탕에 레몬색 줄, 양 끝에 술. 위에서 비스듬히 보니 납작하다. */
    private fun rug(p: Pix, x: Int, y: Int, w: Int, h: Int) {
        val l = layer()
        l.rect(x, y, w, h, T.terra)
        l.rect(x + 2, y + 2, w - 4, h - 4, T.terraHi)
        l.rect(x + 4, y + 4, w - 8, h - 8, T.terra)
        for (k in 0..2) l.hline(x + 6, x + w - 7, y + 7 + k * 6, T.lemon)
        for (k in 0..2) for (i in x + 6 until x + w - 6) if ((i - x) % 4 == 0) l.set(i, y + 8 + k * 6, T.lemonLo)
        l.hline(x, x + w - 1, y + h - 1, T.terraLo)
        for (i in x until x + w) if ((i - x) % 3 == 0) { l.set(i, y - 1, T.wallLo); l.set(i, y + h, T.wallLo) } // 술
        p.blit(l.outlined(), 0, 0)
    }

    /** 앞쪽 화단: 돌 상자 위로 둥근 잎 덩어리와 꽃. 화면 아래 가장자리를 감싼다. */
    private fun hedge(p: Pix, r: Rng) {
        val l = layer(); val top = 166
        l.rect(0, top + 4, W, H - top - 4, T.wallLo); l.hline(0, W - 1, top + 4, T.wall); l.hline(0, W - 1, top + 5, T.wall)
        var jx = 20; while (jx < W) { l.vline(jx, top + 6, H - 1, T.wallDot); jx += 34 }
        var bx = 30
        while (bx < W + 6) {
            val rad = 5f + r.f() * 3f; val cy = top + 2 - r.i(3)
            l.disc(bx, cy, rad, T.leafLo); l.disc(bx + 1, cy - 1, rad - 1.2f, T.leaf)
            repeat((rad * 1.5f).toInt()) { val a = r.f() * 3.2f + 3.1f; val d = r.f() * rad * 0.8f; l.set(bx + 1 + (cos(a) * d).roundToInt(), cy - 1 + (sin(a) * d * 0.7f).roundToInt(), T.leafHi) }
            if (r.f() < 0.6f) repeat(3) { val fx = bx - 3 + r.i(7); val fy = cy - 2 + r.i(4); val col = listOf(T.white, T.lemon, T.pink)[r.i(3)]; l.set(fx, fy, col); l.set(fx + 1, fy, col) }
            bx += 10 + r.i(5)
        }
        p.blit(l.outlined(), 0, 0)
    }

    /** 레몬 나무: 큰 화분, 곧은 줄기, 둥근 수관에 노란 열매. 앱 이름(리모나타)의 나무. */
    private fun lemonTree(l: Pix, bx: Int, by: Int, r: Rng) {
        l.blit(Stuff.bigPot, bx - 6, by - 9)
        val base = by - 9
        l.vline(bx, base - 14, base, T.wood); l.vline(bx + 1, base - 14, base, T.woodLo)
        val cx = bx + 1; val cy = base - 24
        l.disc(cx, cy + 1, 13f, T.leafLo); l.disc(cx + 1, cy - 1, 11.5f, T.leaf)
        repeat(26) { val a = r.f() * 6.283f; val d = r.f() * 10f; val x = cx + 2 + (cos(a) * d).roundToInt(); val y = cy - 3 + (sin(a) * d * 0.8f).roundToInt(); if (l.get(x, y) == T.leaf) { l.set(x, y, T.leafHi); l.set(x + 1, y, T.leafHi) } }
        repeat(9) {
            val a = r.f() * 6.283f; val d = 3f + r.f() * 8f; val x = cx + (cos(a) * d).roundToInt(); val y = cy + (sin(a) * d * 0.85f).roundToInt()
            l.rect(x, y, 3, 2, T.lemon); l.set(x + 2, y + 1, T.lemonLo); l.set(x, y, c(0xFFF0A0))
        }
    }

    /** 화단: 나무 상자에 꽃 몇 송이. 난간 아래에 붙어 있다. */
    private fun planter(p: Pix, x: Int, y: Int, r: Rng) {
        val l = layer()
        l.rect(x, y + 4, 22, 6, T.wood); l.hline(x, x + 21, y + 4, T.woodHi); l.hline(x, x + 21, y + 9, T.woodLo); l.vline(x + 7, y + 5, y + 8, T.woodLo); l.vline(x + 14, y + 5, y + 8, T.woodLo)
        l.rect(x + 1, y + 3, 20, 1, c(0x6B4A3F))
        for (k in 0 until 7) {
            val fx = x + 2 + k * 3; val h = 3 + r.i(4)
            l.vline(fx, y + 3 - h, y + 2, T.leafLo); l.set(fx + 1, y + 2 - h / 2, T.leaf)
            val col = listOf(T.red, T.lemon, T.pink, T.white)[r.i(4)]
            l.set(fx, y + 2 - h, col); l.set(fx - 1, y + 3 - h, col); l.set(fx + 1, y + 3 - h, col); l.set(fx, y + 3 - h, T.lemonLo)
        }
        p.blit(l.outlined(), 0, 0)
    }

    private fun bush(l: Pix, bx: Int, by: Int, rad: Float, r: Rng) { // 제라늄
        l.blit(Stuff.pot, bx - 5, by - 8)
        val cy = by - 8 - (rad * 0.7f).toInt()
        l.disc(bx, cy, rad, T.leafLo); l.disc(bx + 1, cy - 1, rad - 1.2f, T.leaf)
        repeat((rad * 2).toInt()) { val a = r.f() * 6.283f; val d = r.f() * rad * 0.8f; l.set(bx + 1 + (cos(a) * d).roundToInt(), cy - 1 + (sin(a) * d).roundToInt(), T.leafHi) }
        repeat(7) {
            val a = r.f() * 6.283f; val d = r.f() * rad * 0.8f; val x = bx + (cos(a) * d).roundToInt(); val y = cy + (sin(a) * d).roundToInt()
            l.set(x, y, T.red); l.set(x + 1, y, T.red); l.set(x, y - 1, T.pink)
        }
    }

    private fun spikes(l: Pix, bx: Int, by: Int, r: Rng) { // 라벤더
        l.blit(Stuff.pot, bx - 5, by - 8)
        l.ellipse(bx, by - 9, 5f, 2.4f, T.leafLo); l.ellipse(bx, by - 10, 4f, 1.6f, T.leaf)
        for (k in -3..3) {
            val h = 7 + r.i(6); val x = bx + k * 2
            l.vline(x, by - 10 - h, by - 10, T.leaf)
            l.vline(x, by - 10 - h, by - 10 - h + 3, if (k % 2 == 0) T.purple else T.purpleLo)
        }
    }

    /** 올리브: 굽은 줄기가 둘로 갈라지고, 납작한 잎 뭉치가 층층이 얹힌다. 은빛 잎은 오른쪽 위에. */
    private fun olive(l: Pix, bx: Int, by: Int, r: Rng) {
        l.blit(Stuff.bigPot, bx - 6, by - 9)
        val base = by - 9
        for (t in 0..15) { val x = bx + (sin(t / 15f * 2.6f) * 2f).roundToInt(); l.set(x, base - t, T.wood); l.set(x + 1, base - t, T.woodLo); if (t < 6) l.set(x - 1, base - t, T.wood) }
        l.limb(bx + 1, base - 15, bx - 8, base - 24, 0.8f, T.wood); l.limb(bx + 2, base - 14, bx + 9, base - 22, 0.8f, T.woodLo); l.line(bx + 1, base - 16, bx + 1, base - 28, T.wood)
        // 잎 뭉치: (가운데, 반지름 가로, 세로). 뒤에서 앞으로
        val clumps = listOf(Triple(bx - 9, base - 27, 8f to 4.5f), Triple(bx + 10, base - 25, 8f to 4.5f), Triple(bx + 1, base - 33, 9f to 5f), Triple(bx - 3, base - 22, 6f to 3.5f), Triple(bx + 5, base - 29, 6f to 3.5f))
        for ((x, y, rr) in clumps) {
            l.ellipse(x, y + 1, rr.first, rr.second, T.oliveLo)
            l.ellipse(x + 1, y - 1, rr.first - 1.5f, rr.second - 1.2f, T.olive)
            repeat((rr.first * 1.6f).toInt()) { // 은빛 잎: 오른쪽 위에 짧은 사선
                val u = r.f() * 1.4f - 0.4f; val v = -r.f() * 0.9f + 0.2f
                val px = x + 1 + (u * rr.first * 0.7f).roundToInt(); val py = y - 1 + (v * rr.second * 0.8f).roundToInt()
                if (l.get(px, py) == T.olive) { l.set(px, py, T.leafHi); if (l.get(px + 1, py - 1) == T.olive) l.set(px + 1, py - 1, T.leafHi) }
            }
        }
        repeat(5) { val (x, y, rr) = clumps[r.i(clumps.size)]; l.set(x + r.i(rr.first.toInt()) - 3, y + 1 + r.i(rr.second.toInt()), T.dark) }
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
}

package app.sn62kr.grow.core.pixel

// ───────────── 정물 ─────────────
// 모두 같은 규칙: 윗면이 조금 보이고 앞면이 보인다(위에서 비스듬히). 빛은 오른쪽 위.

object Stuff {
    private val M = mapOf(
        'O' to Px.line, 'w' to Px.white, 'v' to Px.whiteLo, 'G' to Px.woodHi, 'g' to Px.wood, 'k' to Px.woodLo, 'd' to Px.dark,
        'T' to Px.terra, 't' to Px.terraLo, 'h' to Px.terraHi, 'L' to Px.lemon, 'l' to Px.lemonLo, 'P' to Px.pink, 'p' to Px.pinkLo,
        'B' to Px.blue, 'b' to Px.blueLo, 'E' to Px.leaf, 'e' to Px.leafLo, 'Y' to Px.lemon, 'N' to Px.navy, 'n' to c(0x5868A0), 'r' to Px.red, 'a' to Px.seaHi, 's' to c(0x6B4A3F),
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

    val radio = sprite("""
....OOO.....
...O...O....
OOOOOOOOOOOO
OTTTTTTTTTTO
OTOOOOTwwTTO
OTOkkOTTTTTO
OTOOOOTwwTTO
OOOOOOOOOOOO
""", M).soften()
    val can = sprite("""
.....OOO.....
....O...O....
.OOOOOOOOO..O
OBBBBBBBBBOOB
OBBBBBBBBBBBO
OBBBBBBBBBO..
ObbbbbbbbbO..
.OOOOOOOOO...
""", M).soften()
    val fan = sprite("""
OOOOOOOOOO
OPwPwPwPwO
.OPwPwPwO.
..OPwPwO..
...OPPO...
....Ok....
....OO....
""", M).soften()

    val shell = sprite("""
..OOO..
.OhwhO.
OhwhwhO
OwhwhwO
.OOOOO.
""", M).soften()
    val sunscreen = sprite("""
.OOO.
.OBO.
OOOOO
OLLLO
OLaLO
OLLLO
OlllO
.OOO.
""", M).soften()
    val bucket = sprite("""
....OO...
....OEO..
....OEO..
...OOEOO.
OOOOEEEOO
OaaaEEEaO
OvaaaaavO
OvvvvvvvO
.OvvvvvO.
.OOOOOOO.
""", M).soften()
    val succulent = sprite("""
..O.O..
.OEOEO.
OEEeEEO
.OEEEO.
OOOOOOO
OhTTTtO
.OTTtO.
..OOO..
""", M).soften()
    val record = sprite("""
OOOOOOOOOOOO
OggggggggggO
OgOOOOOOOggO
OOdddddddOkO
OgOOOOOOOgkO
OggggggggggO
OOOOOOOOOOOO
""", M).soften()
    /** 마지막 정물: 볕에서 자는 고양이(누적 171시간). 말하지 않고 움직이지 않는다(D57). */
    val cat = sprite("""
...OO...OO..
..OhhO.OhhO.
.OhhhhOhhhhO
OhhthhhhhhhO
OhhhhhhhhhtO
.OhhhhhhhhO.
..OOOOOOOO..
""", M).soften()

    /** 놓일 자리: 아직 없는 물건은 점선 윤곽만 보인다(도감의 빈 칸과 같은 생각). */
    fun ghost(s: Pix): Pix {
        val o = Pix(s.w, s.h)
        for (y in 0 until s.h) for (x in 0 until s.w) if (s.get(x, y) != 0 && (x + y) % 2 == 0) {
            val edge = s.get(x - 1, y) == 0 || s.get(x + 1, y) == 0 || s.get(x, y - 1) == 0 || s.get(x, y + 1) == 0
            if (edge) o.set(x, y, Px.woodLo)
        }
        return o
    }
}


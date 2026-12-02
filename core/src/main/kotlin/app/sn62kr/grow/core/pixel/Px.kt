package app.sn62kr.grow.core.pixel

// 파스텔 한 벌과 겹 도우미. 그늘은 보라 쪽, 밝은 곳은 노랑 쪽(참고: 필즈 오브 미스트리아의 색 문법).
internal fun c(hex: Long) = (0xFF000000 or hex).toInt()

/** 파스텔 한 벌. 그늘은 보라 쪽, 밝은 곳은 노랑 쪽으로 기운다. */
object Px {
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
fun layer() = Pix(Terrace.W, Terrace.H)

/** 닿은 면의 짙은 색(외곽선용). */
fun edgeOf(n: Int): Int {
    val r = ((n shr 16 and 255) * 0.36f + 74 * 0.26f).toInt(); val g = ((n shr 8 and 255) * 0.30f + 48 * 0.26f).toInt(); val b = ((n and 255) * 0.36f + 73 * 0.26f).toInt()
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
}

/** 겹에 외곽선을 두른다. soft면 한 색(자두색)이 아니라 닿은 면의 짙은 색으로 — 딱딱한 테가 풀린다. */
fun Pix.outlined(col: Int = Px.line, soft: Boolean = true): Pix {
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
    for (y in 0 until h) for (x in 0 until w) if (get(x, y) == Px.line) {
        val n = intArrayOf(get(x, y + 1), get(x, y - 1), get(x + 1, y), get(x - 1, y)).firstOrNull { it != 0 && it != Px.line } ?: continue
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


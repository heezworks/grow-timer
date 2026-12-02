package app.sn62kr.grow.core.pixel

/**
 * 앱 아이콘(Limonata = 레모네이드): 테라스의 화분 레몬나무. 적응형 아이콘의 108dp를 54칸(한 칸 2dp)으로 그린다.
 * 배경 = 하늘·바다·타일, 앞 = 나무와 화분. 가운데 66dp(33칸) 안에 나무가 들어가야 어떤 모양으로 잘려도 보인다.
 * 아이콘 파일은 손으로 고치지 않는다 — `./gradlew :core:test -Picon=app/src/main/res`로 다시 만든다(IconTest).
 */
object AppIcon {
    const val N = 54

    fun background(): Pix {
        val p = Pix(N, N)
        for (y in 0 until N) for (x in 0 until N) p.set(x, y, when {
            y < 16 -> Px.sky1
            y < 27 -> Px.sky0
            y < 33 -> if (y == 27) Px.seaHi else if (y >= 31) Px.seaLo else Px.sea
            y == 33 -> Px.wall // 난간 윗면
            y == 34 -> Px.wallLo
            else -> if (((x + 3) / 7 + (y - 35) / 5) % 2 == 0) Px.floorA else Px.floorB
        })
        // 바다의 반짝임, 구름 하나, 섬
        for ((x, y) in listOf(8 to 29, 9 to 29, 30 to 30, 31 to 30, 44 to 28, 45 to 28)) p.set(x, y, Px.seaHi)
        p.ellipse(40, 14, 4f, 1.4f, Px.cloud); p.ellipse(42, 13, 2.5f, 1.4f, Px.cloud); p.hline(37, 44, 15, Px.cloudLo)
        p.ellipse(41, 26, 6f, 1.5f, Px.isle); p.hline(35, 47, 27, Px.sea)
        // 타일 줄눈
        for (y in 35 until N) for (x in 0 until N) if ((x + 3) % 7 == 0 || (y - 35) % 5 == 0) p.set(x, y, Px.grout)
        return p
    }

    /** 나무: 둥근 잎 덩이 넷을 겹쳐 빛(왼쪽 위)과 그늘(오른쪽 아래)을 나누고, 레몬 넷을 단다. */
    fun foreground(): Pix {
        val tree = Pix(N, N)
        val cx = 27; val cy = 21
        val blobs = listOf(Triple(cx, cy - 2, 4.6f), Triple(cx - 4, cy + 1, 4.1f), Triple(cx + 4, cy + 1, 4.1f), Triple(cx, cy + 3, 4.6f))
        for (y in 0 until N) for (x in 0 until N) {
            if (blobs.none { (bx, by, r) -> (x - bx) * (x - bx) + (y - by) * (y - by) <= r * r }) continue
            val lit = -(x - cx) * 0.55f - (y - cy) * 0.8f
            tree.set(x, y, when { lit > 3.0f -> Px.leafHi; lit < -2.6f -> Px.leafLo; else -> Px.leaf })
        }
        // 잎결: 몇 칸에 짙은 점·밝은 점(고정 자리 — 같은 그림)
        for ((x, y) in listOf(24 to 18, 30 to 20, 26 to 23, 21 to 23, 28 to 21)) tree.set(x, y, Px.leafLo)
        for ((x, y) in listOf(25 to 16, 26 to 16, 22 to 20)) tree.set(x, y, Px.leafHi)
        val lemon = sprite("""
.wL
LLL
.ll
""", mapOf('L' to Px.lemon, 'l' to Px.lemonLo, 'w' to Px.white))
        for ((x, y) in listOf(21 to 20, 28 to 17, 31 to 22, 25 to 24)) tree.blit(lemon, x, y)
        // 줄기
        val trunk = Pix(N, N)
        trunk.rect(26, 27, 2, 5, Px.wood); trunk.vline(27, 27, 31, Px.woodLo)
        // 화분
        val pot = sprite("""
OOOOOOOOOOO
OsssssssssO
OhTTTTTTTtO
OOOOOOOOOOO
.OhTTTTTtO.
.OhTTTTTtO.
..OhTTTtO..
..OOOOOOO..
""", mapOf('O' to Px.line, 's' to c(0x6B4A3F), 'T' to Px.terra, 't' to Px.terraLo, 'h' to Px.terraHi)).soften()
        val out = Pix(N, N)
        // 바닥 그늘(앞 겹에 둔다 — 배경이 움직여도 화분 밑에 붙어 있게)
        out.ellipse(27, 39, 7f, 1.4f, c(0xC48A73))
        out.blit(trunk.outlined(), 0, 0)
        out.blit(tree.outlined(), 0, 0)
        out.blit(pot, 22, 31)
        return out
    }

    /** 흑백 아이콘(Android 13 테마 아이콘): 나무와 화분의 실루엣, 레몬은 구멍. */
    fun monochrome(): Pix {
        val f = foreground(); val m = Pix(N, N)
        for (y in 0 until N) for (x in 0 until N) {
            val v = f.get(x, y)
            if (v != 0 && v != Px.lemon && v != Px.lemonLo && v != Px.white && v != c(0xC48A73)) m.set(x, y, c(0x000000))
        }
        return m
    }

    /** 겹친 한 장(스토어 512 아이콘, 미리 보기). */
    fun full(): Pix = Pix(N, N).also { it.blit(background(), 0, 0); it.blit(foreground(), 0, 0) }

    /**
     * 벡터 드로어블: 같은 색의 가로 줄을 사각형 하나로 묶어 색마다 path 하나. 한 칸 = 108/N dp.
     * 크기를 바꿔도 칸 경계가 흐려지지 않게 픽셀을 PNG 대신 사각형으로 둔다.
     */
    fun vectorXml(p: Pix, comment: String): String {
        val k = 108.0 / N
        val byColor = linkedMapOf<Int, StringBuilder>()
        for (y in 0 until p.h) {
            var x = 0
            while (x < p.w) {
                val v = p.get(x, y); if (v == 0) { x++; continue }
                var e = x; while (e + 1 < p.w && p.get(e + 1, y) == v) e++
                fun f(d: Double) = if (d == Math.floor(d)) d.toInt().toString() else "%.3f".format(java.util.Locale.ROOT, d).trimEnd('0')
                byColor.getOrPut(v) { StringBuilder() }.append("M${f(x * k)},${f(y * k)}h${f((e - x + 1) * k)}v${f(k)}h-${f((e - x + 1) * k)}z")
                x = e + 1
            }
        }
        val paths = byColor.entries.joinToString("\n") { (v, d) -> "    <path android:fillColor=\"#%06X\" android:pathData=\"%s\" />".format(v and 0xFFFFFF, d) }
        return """<?xml version="1.0" encoding="utf-8"?>
<!-- $comment 만든 것: core AppIcon(IconTest). 손으로 고치지 않는다. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp"
    android:viewportWidth="108" android:viewportHeight="108">
$paths
</vector>
"""
    }
}

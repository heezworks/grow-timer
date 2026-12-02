package app.sn62kr.grow.core.pixel

import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertTrue

/** 앱 아이콘. -Picon=app/src/main/res 를 주면 드로어블 셋과 스토어용 PNG(512)를 쓴다. */
class IconTest {
    @Test fun treeStaysInSafeZone() {
        // 적응형 아이콘의 안전 지대: 가운데 지름 66dp = 33칸. 바닥 그늘 말고는 그 원 안에 있어야 한다
        val f = AppIcon.foreground(); val c = AppIcon.N / 2.0 - 0.5
        for (y in 0 until f.h) for (x in 0 until f.w) if (f.get(x, y) != 0 && y < 38)
            assertTrue((x - c) * (x - c) + (y - c) * (y - c) <= 16.5 * 16.5 + 1, "($x,$y)가 안전 지대 밖")
    }

    @Test fun write() {
        val res = System.getProperty("icon.out")?.let(::File) ?: return
        val draw = File(res, "drawable")
        File(draw, "ic_launcher_background.xml").writeText(AppIcon.vectorXml(AppIcon.background(), "아이콘 배경: 하늘·바다·타일."))
        File(draw, "ic_launcher_foreground.xml").writeText(AppIcon.vectorXml(AppIcon.foreground(), "아이콘 앞: 화분 레몬나무."))
        File(draw, "ic_launcher_monochrome.xml").writeText(AppIcon.vectorXml(AppIcon.monochrome(), "테마 아이콘(흑백)."))
        // 스토어 512: 54칸 중 가운데 32칸(마스크가 자르는 테두리를 뺀 것) × 16
        val p = AppIcon.full(); val off = (AppIcon.N - 32) / 2
        val img = BufferedImage(512, 512, BufferedImage.TYPE_INT_ARGB)
        for (y in 0 until 512) for (x in 0 until 512) img.setRGB(x, y, p.get(off + x / 16, off + y / 16))
        // 테라스 위젯 미리 보기(추가 창): 2×2 비율, 최근접 3배
        run {
            val t = Terrace.build(TerraceInput(7, app.sn62kr.grow.core.draw.PlantSpot(app.sn62kr.grow.core.garden.Species.LEMON, 11, 0.7f),
                listOf(app.sn62kr.grow.core.draw.PlantSpot(app.sn62kr.grow.core.garden.Species.LAVENDER, 3, 1f)), things = 8,
                pose = app.sn62kr.grow.core.draw.Pose.BOOK, slots = false))
            val x0 = 10; val y0 = 16; val n = 160
            val im = BufferedImage(n * 3, n * 3, BufferedImage.TYPE_INT_ARGB)
            for (y in 0 until n * 3) for (x in 0 until n * 3) im.setRGB(x, y, t.get(x0 + x / 3, y0 + y / 3))
            ImageIO.write(im, "png", File(res, "drawable-nodpi/widget_preview_terrace.png"))
        }
        val store = File(res, "../../../../docs/store").canonicalFile.apply { mkdirs() }
        ImageIO.write(img, "png", File(store, "icon-512.png"))
    }

    /** 스토어 그래픽 1024×500: 왼쪽에 픽셀 글자 "Limonata", 오른쪽에 테라스. 256×125 아트픽셀 × 4. */
    @Test fun featureGraphic() {
        val res = System.getProperty("icon.out")?.let(::File) ?: return
        val W = 256; val H = 125; val p = Pix(W, H)
        val panel = 100
        for (y in 0 until H) for (x in 0 until W) p.set(x, y, Px.wall)
        // 테라스: 180 중 왼쪽 24를 잘라 156 너비, 세로는 바다부터 바닥까지
        val t = Terrace.build(TerraceInput(7, app.sn62kr.grow.core.draw.PlantSpot(app.sn62kr.grow.core.garden.Species.LEMON, 11, 0.8f),
            listOf(app.sn62kr.grow.core.draw.PlantSpot(app.sn62kr.grow.core.garden.Species.LAVENDER, 3, 1f), app.sn62kr.grow.core.draw.PlantSpot(app.sn62kr.grow.core.garden.Species.OLIVE, 5, 1f)),
            things = 14, pose = app.sn62kr.grow.core.draw.Pose.REST, slots = false))
        for (y in 0 until H) for (x in 0 until W - panel) p.set(panel + x, y, t.get(24 + x, 40 + y))
        for (y in 0 until H) p.set(panel, y, Px.wallLo)
        // 글자(5×7 칸, 소문자는 x높이 5)
        val g = mapOf(
            'L' to "X....|X....|X....|X....|X....|X....|XXXXX", 'i' to "X|.|X|X|X|X|X",
            'm' to ".......|.......|XXX.XX.|X..X..X|X..X..X|X..X..X|X..X..X", 'o' to ".....|.....|.XXX.|X...X|X...X|X...X|.XXX.",
            'n' to ".....|.....|XXXX.|X...X|X...X|X...X|X...X", 'a' to ".....|.....|.XXX.|....X|.XXXX|X...X|.XXXX",
            't' to ".X..|.X..|XXXX|.X..|.X..|.X..|..XX",
        )
        val word = "Limonata"; val k = 2
        val width = word.sumOf { g[it]!!.split('|')[0].length + 1 } - 1
        var cx = (panel - width * k) / 2; val cy = 52
        for (ch in word) {
            val rows = g[ch]!!.split('|')
            rows.forEachIndexed { r, row -> row.forEachIndexed { c, v -> if (v == 'X') {
                p.rect(cx + c * k + 1, cy + r * k + 1, k, k, Px.terraHi) // 그림자
            } } }
            rows.forEachIndexed { r, row -> row.forEachIndexed { c, v -> if (v == 'X') p.rect(cx + c * k, cy + r * k, k, k, Px.line) } }
            cx += (rows[0].length + 1) * k
        }
        // 글자 위 작은 레몬
        val lemon = sprite(".OOO.|OLLwO|OLLLO|OlLLO|.OOO.".replace('|', '\n'), mapOf('O' to Px.line, 'L' to Px.lemon, 'l' to Px.lemonLo, 'w' to Px.white)).soften()
        val lx = panel / 2 - 7; val ly = cy - 22
        for (y in 0 until lemon.h) for (x in 0 until lemon.w) p.rect(lx + x * 3, ly + y * 3, 3, 3, lemon.get(x, y))
        p.rect(lx + 7, ly - 3, 2, 3, Px.leafLo); p.rect(lx + 9, ly - 4, 4, 2, Px.leaf)
        val img = BufferedImage(1024, 500, BufferedImage.TYPE_INT_RGB)
        for (y in 0 until 500) for (x in 0 until 1024) img.setRGB(x, y, p.get(x / 4, y / 4))
        ImageIO.write(img, "png", File(res, "../../../../docs/store/feature-1024x500.png").canonicalFile)
    }
}

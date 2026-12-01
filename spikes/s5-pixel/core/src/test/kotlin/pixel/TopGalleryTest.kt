package pixel

import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test

/** 둘째 판 갤러리(td-*.png): 3/4 탑다운 장면과 세 가지 결정의 후보. */
class TopGalleryTest {
    private val out = File(System.getProperty("gallery.out")).apply { mkdirs() }

    private fun save(p: Pix, k: Int, name: String) {
        val img = BufferedImage(p.w * k, p.h * k, BufferedImage.TYPE_INT_ARGB)
        for (y in 0 until p.h) for (x in 0 until p.w) for (j in 0 until k) for (i in 0 until k) img.setRGB(x * k + i, y * k + j, p.get(x, y))
        ImageIO.write(img, "png", File(out, name))
    }

    private fun lineup(looks: List<Look>, reading: Boolean = false): Pix {
        val p = Pix(looks.size * 24, 36)
        for (y in 0 until p.h) for (x in 0 until p.w) p.set(x, y, if (((x / 12) + (y / 12)) % 2 == 0) T.floorA else T.floorB)
        looks.forEachIndexed { i, l -> val s = Chibi.draw(l, reading); p.shade(i * 24 + 12, 32, 7f, 1.6f); p.blit(s, i * 24 + 4, 32 - s.h + 1) }
        return p
    }

    @Test fun scenes() {
        save(TopScene.build(TopInput(7, 9)), 6, "td-scene-day.png")
        save(TopScene.build(TopInput(7, 9)).dusk(), 6, "td-scene-dusk.png")
        save(TopScene.build(TopInput(7, 0, plants = 1)), 6, "td-scene-first-day.png")
    }

    @Test fun decision1Face() {
        save(lineup(Face.entries.map { Chibi.look(0, 0, Hair.SHORT, face = it) }), 12, "td-face.png")
        save(lineup(Face.entries.map { Chibi.look(0, 0, Hair.HAT, face = it) }), 12, "td-face-hat.png")
    }

    @Test fun decision2Looks() {
        save(lineup(listOf(
            Chibi.look(0, 0, Hair.HAT), Chibi.look(1, 1, Hair.LONG, shirt = T.pink, stripe = T.white, shorts = T.white),
            Chibi.look(2, 1, Hair.BUN, shirt = T.lemon, stripe = T.lemon, shorts = T.blue), Chibi.look(0, 2, Hair.SHORT, shirt = T.white, stripe = T.red, shorts = T.terra),
            Chibi.look(1, 3, Hair.LONG, shirt = T.leaf, stripe = T.leafHi, shorts = T.navy), Chibi.look(2, 4, Hair.HAT, shirt = T.purple, stripe = T.white, shorts = T.navy),
        )), 10, "td-looks.png")
        save(TopScene.build(TopInput(7, 9, look = Chibi.look(1, 1, Hair.LONG, shirt = T.pink, stripe = T.white, shorts = T.white))), 6, "td-scene-friend.png")
    }

    @Test fun decision3Placement() {
        save(TopScene.build(TopInput(7, 3, mode = Mode.SLOTS)), 6, "td-place-auto.png")
        save(TopScene.build(TopInput(7, 9, mode = Mode.EDIT)), 6, "td-place-free.png")
    }
}

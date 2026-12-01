package pixel

import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals

/** 갤러리 PNG를 docs/checks/s5-pixel/에 쓴다. 확대는 정수배, 최근접(한 아트픽셀 = k×k 실제 픽셀). */
class GalleryTest {
    private val out = File(System.getProperty("gallery.out")).apply { mkdirs() }

    private fun save(p: Pix, k: Int, name: String, bg: Int = 0) {
        val img = BufferedImage(p.w * k, p.h * k, BufferedImage.TYPE_INT_ARGB)
        for (y in 0 until p.h) for (x in 0 until p.w) {
            val c = p.get(x, y).let { if (it == 0) bg else it }
            for (j in 0 until k) for (i in 0 until k) img.setRGB(x * k + i, y * k + j, c)
        }
        ImageIO.write(img, "png", File(out, name))
    }

    @Test fun scenes() {
        save(SceneArt.build(SceneInput(7, 3, 3)), 6, "scene-day.png")
        save(SceneArt.build(SceneInput(7, 3, 3, dusk = true)), 6, "scene-dusk.png")
        save(SceneArt.build(SceneInput(21, 0, 0)), 6, "scene-first-day.png")
        save(SceneArt.polaroid(SceneInput(7, 5, 3)), 6, "polaroid.png")
    }

    @Test fun oliveStages() {
        val c = Palette.DAY
        val p = Pix(6 * 34, 56)
        p.rect(0, 0, p.w, p.h, c.white); p.rect(0, 50, p.w, 6, c.floor)
        for (s in 0..5) Olive.draw(p, 17 + s * 34, 52, s, 7, c)
        save(p, 8, "olive-stages.png")
        // 씨앗이 다르면 다른 나무: 다 자란 올리브 여섯 그루
        val q = Pix(6 * 34, 56)
        q.rect(0, 0, q.w, q.h, c.white); q.rect(0, 50, q.w, 6, c.floor)
        for (k in 0..5) Olive.draw(q, 17 + k * 34, 52, 5, 100L + k * 13, c)
        save(q, 8, "olive-seeds.png")
    }

    @Test fun things() {
        val c = Palette.DAY
        val p = Pix(40, 14); p.rect(0, 0, p.w, p.h, c.white)
        p.blit(Things.glass(c), 3, 3); p.blit(Things.books(c), 14, 6); p.blit(Things.camera(c), 29, 5)
        save(p, 12, "things.png")
    }

    @Test fun grid() {
        val r = Rng(3)
        val m = IntArray(371) { i -> if (i > 330) -1 else if (r.f() < 0.45f) 0 else (r.f() * 150).toInt() }
        save(GridArt.build(m), 5, "grid.png", bg = Palette.DAY.white)
    }

    @Test fun sameSeedSamePicture() {
        assertEquals(SceneArt.build(SceneInput(7, 3, 3)).d.toList(), SceneArt.build(SceneInput(7, 3, 3)).d.toList())
    }
}

package pixel

import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test

/** 둘째 판 갤러리(td-*.png): 3/4 탑다운 장면, 캐릭터와 꾸미기. */
class TopGalleryTest {
    private val out = File(System.getProperty("gallery.out")).apply { mkdirs() }

    private fun save(p: Pix, k: Int, name: String) {
        val img = BufferedImage(p.w * k, p.h * k, BufferedImage.TYPE_INT_ARGB)
        for (y in 0 until p.h) for (x in 0 until p.w) for (j in 0 until k) for (i in 0 until k) img.setRGB(x * k + i, y * k + j, p.get(x, y))
        ImageIO.write(img, "png", File(out, name))
    }

    private fun lineup(looks: List<Look>, pose: Pose = Pose.STAND, cell: Int = 28): Pix {
        val p = Pix(looks.size * cell, 46)
        for (y in 0 until p.h) for (x in 0 until p.w) p.set(x, y, if (((x / 14) + (y / 14)) % 2 == 0) T.floorA else T.floorB)
        looks.forEachIndexed { i, l -> val s = Chibi.draw(l, pose); p.shade(i * cell + cell / 2, 42, 6f, 1.8f); p.blit(s, i * cell + (cell - Chibi.W) / 2, 43 - s.h) }
        return p
    }

    @Test fun scenes() {
        save(TopScene.build(TopInput(7, 9)), 6, "td-scene-day.png")
        save(TopScene.build(TopInput(7, 9)).dusk(), 6, "td-scene-dusk.png")
        save(TopScene.build(TopInput(7, 3, slots = true)), 6, "td-scene-slots.png")
        save(TopScene.build(TopInput(7, 9, look = Look(skin = 2, hair = Hair.WAVY, hairColor = 1, headwear = Headwear.FLOWER, wearColor = T.pink, shirt = T.pink, accent = T.white, shorts = T.white))), 6, "td-scene-friend.png")
    }

    @Test fun characters() {
        save(lineup(listOf(
            Chibi.ME,
            Look(skin = 1, hair = Hair.WAVY, hairColor = 1, headwear = Headwear.FLOWER, wearColor = T.pink, shirt = T.pink, accent = T.white, shorts = T.white),
            Look(skin = 3, hair = Hair.AFRO, hairColor = 1, top = Top.PLAIN, shirt = T.lemon, shorts = T.blue),
            Look(skin = 0, hair = Hair.PART, hairColor = 2, eyewear = Eyewear.GLASSES, accent = T.red, shorts = T.navy, bottom = Bottom.PANTS),
            Look(skin = 2, hair = Hair.PIGTAILS, hairColor = 3, wearColor = T.lemon, top = Top.DOTS, shirt = T.leaf, accent = T.leafHi),
            Look(skin = 1, hair = Hair.PONY, hairColor = 4, wearColor = T.purple, shirt = T.purple, accent = T.white),
            Look(skin = 3, hair = Hair.BUZZ, hairColor = 1, headwear = Headwear.HEADPHONES, wearColor = T.red, eyewear = Eyewear.SHADES, top = Top.PLAIN, shirt = T.navy, shorts = T.wallLo, bottom = Bottom.PANTS, shoe = T.white),
            Look(skin = 0, hair = Hair.BRAIDS, hairColor = 7, headwear = Headwear.BEANIE, wearColor = T.lemon, top = Top.DOTS, shirt = T.white, accent = T.pink, shorts = T.pinkLo),
        )), 8, "td-looks.png")
        save(lineup(Hair.entries.take(7).map { Look(hair = it, hairColor = 5, wearColor = T.red) }), 8, "td-opt-hair1.png")
        save(lineup(Hair.entries.drop(7).map { Look(hair = it, hairColor = 3, wearColor = T.lemon) }), 8, "td-opt-hair2.png")
        save(lineup(Headwear.entries.map { Look(headwear = it, wearColor = T.red, hair = Hair.BOB, hairColor = 1) }), 8, "td-opt-headwear.png")
        save(lineup(listOf(Look(eyewear = Eyewear.NONE), Look(eyewear = Eyewear.GLASSES), Look(eyewear = Eyewear.SHADES), Look(top = Top.STRIPE, accent = T.red), Look(top = Top.PLAIN, shirt = T.lemon), Look(top = Top.DOTS, shirt = T.pink, accent = T.white))), 8, "td-opt-wear.png")
        save(lineup((0..3).map { Look(skin = it, hairColor = it * 2 + 1) } + (0..3).map { Look(hairColor = it * 2, hair = Hair.PART) }), 8, "td-opt-color.png")
    }
}

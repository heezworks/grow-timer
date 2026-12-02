package app.sn62kr.grow.core.pixel

import app.sn62kr.grow.core.draw.PlantSpot
import app.sn62kr.grow.core.draw.Pose
import app.sn62kr.grow.core.garden.Species
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** 픽셀 테라스(D73). -Pgallery=docs/checks/pixel 을 주면 갤러리 PNG를 쓴다(정수배·최근접). */
class PixelTest {
    private val out = System.getProperty("gallery.out")?.let { File(it).apply { mkdirs() } }

    private fun save(p: Pix, k: Int, name: String) {
        val dir = out ?: return
        val img = BufferedImage(p.w * k, p.h * k, BufferedImage.TYPE_INT_ARGB)
        for (y in 0 until p.h) for (x in 0 until p.w) for (j in 0 until k) for (i in 0 until k) img.setRGB(x * k + i, y * k + j, p.get(x, y))
        ImageIO.write(img, "png", File(dir, name))
    }

    private val olive = PlantSpot(Species.OLIVE, 11, 0.62f)

    @Test fun samePictureForSameInput() {
        val a = Terrace.build(TerraceInput(7, olive, things = 5, pose = Pose.BOOK))
        val b = Terrace.build(TerraceInput(7, olive, things = 5, pose = Pose.BOOK))
        assertTrue(a.d.contentEquals(b.d))
        assertFalse(a.d.contentEquals(Terrace.build(TerraceInput(7, olive, things = 6, pose = Pose.BOOK)).d)) // 정물이 하나 더 놓였다
    }

    @Test fun lookRoundTripsAndRejectsJunk() {
        val l = Look(skin = 2, hair = Hair.AFRO, hairColor = 3, headwear = Headwear.CAP, eyewear = Eyewear.GLASSES, top = Top.DOTS, shirt = 4, accent = 2, shorts = 1, wearColor = 6, bottom = Bottom.PANTS, shoe = 11)
        assertEquals(l, Look.decode(l.encode()))
        assertEquals(Chibi.ME, Look.decode(null))
        assertEquals(Chibi.ME.copy(skin = 1), Look.decode("1,99,x")) // 이상한 칸은 그 칸만 기본값
        assertEquals(Chibi.ME, Look.decode("<script>"))
    }

    @Test fun twoFramesDifferOnlyALittle() {
        val a = Terrace.build(TerraceInput(7, olive, things = 5, pose = Pose.KNIT, frame = 0))
        val b = Terrace.build(TerraceInput(7, olive, things = 5, pose = Pose.KNIT, frame = 1))
        val diff = a.d.indices.count { a.d[it] != b.d[it] }
        assertTrue(diff in 1 until a.d.size / 20, "바뀐 칸 $diff") // 물결과 머리만
    }

    @Test fun gallery() {
        // 장면: 낮·저녁·첫날(빈 테라스, 싹)
        val grown = listOf(PlantSpot(Species.LAVENDER, 3, 1f), PlantSpot(Species.GERANIUM, 4, 1f), PlantSpot(Species.LEMON, 5, 1f))
        save(Terrace.build(TerraceInput(7, PlantSpot(Species.OLIVE, 11, 0.62f), grown, things = 18, pose = Pose.BOOK)), 6, "terrace-day.png")
        save(Terrace.build(TerraceInput(7, PlantSpot(Species.OLIVE, 11, 0.62f), grown, things = 12, pose = Pose.GUITAR, dusk = true)), 6, "terrace-dusk.png")
        save(Terrace.build(TerraceInput(7, PlantSpot(Species.OLIVE, 11, 0f), things = 0, pose = Pose.REST)), 6, "terrace-first-day.png")
        save(Terrace.build(TerraceInput(7, PlantSpot(Species.LEMON, 21, 0.3f), grown.take(1), things = 3, pose = Pose.KNIT,
            look = Look(skin = 2, hair = Hair.WAVY, hairColor = 1, headwear = Headwear.FLOWER, wearColor = 3, shirt = 3, accent = 0, shorts = 0))), 6, "terrace-friend.png")

        // 두 장(숨쉬기·물결): 같은 장면의 0·1을 나란히, 캐릭터와 바다 쪽만
        run {
            val f = (0..1).map { Terrace.build(TerraceInput(7, olive, things = 3, pose = Pose.BOOK, frame = it)) }
            val o = Pix(2 * 90 + 4, 100)
            f.forEachIndexed { i, t -> for (y in 0 until 100) for (x in 0 until 90) o.set(i * 94 + x, y, t.get(20 + x, 30 + y)) }
            save(o, 6, "frames.png")
        }

        // 식물 넷 × 여섯 단계(0, 0.2, 0.4, 0.6, 0.8, 1)
        val plants = Pix(6 * 30, 4 * 52)
        for (y in 0 until plants.h) for (x in 0 until plants.w) plants.set(x, y, Px.wall)
        Species.entries.forEachIndexed { row, sp ->
            val l = Pix(plants.w, plants.h)
            for (s in 0..5) PlantPx.draw(l, 15 + s * 30, 48 + row * 52, sp, s / 5f, 100L + row, big = true)
            plants.blit(l.outlined(), 0, 0)
        }
        save(plants, 6, "plants-stages.png")

        // 자세 다섯(앉아서 든 것) + 선 모습
        val poses = Pix(6 * 26, 40)
        for (y in 0 until poses.h) for (x in 0 until poses.w) poses.set(x, y, if (((x / 13) + (y / 13)) % 2 == 0) Px.floorA else Px.floorB)
        (listOf<Pose?>(null) + Pose.entries).forEachIndexed { i, pose -> val c = Chibi.draw(Chibi.ME, pose); poses.blit(c, i * 26 + 2, 39 - c.h) }
        save(poses, 8, "poses.png")
    }
}

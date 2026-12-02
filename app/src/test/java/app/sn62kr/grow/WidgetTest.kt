package app.sn62kr.grow

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.sn62kr.grow.core.draw.PlantSpot
import app.sn62kr.grow.core.draw.Pose
import app.sn62kr.grow.core.garden.Species
import app.sn62kr.grow.core.pixel.Terrace
import app.sn62kr.grow.core.pixel.TerraceInput
import app.sn62kr.grow.widget.terraceBitmap
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/** 테라스 위젯 그림: 위젯 크기 그대로, 최근접(칸 안의 픽셀이 한 색). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetTest {
    @Test fun terraceBitmapFitsAndStaysCrisp() {
        val t = Terrace.build(TerraceInput(7, PlantSpot(Species.OLIVE, 1, 0.5f), things = 4, pose = Pose.BOOK, slots = false))
        for ((w, h) in listOf(420 to 700, 900 to 420, 500 to 500)) {
            val b = terraceBitmap(t, w, h)
            assertEquals(w to h, b.width to b.height)
        }
        // 정수배일 때: 4×4 칸마다 같은 색
        val b = terraceBitmap(t, 180 * 4, 154 * 4)
        for (y in 0 until b.height step 4) for (x in 0 until b.width step 4) {
            val c = b.getPixel(x, y)
            assertEquals(c, b.getPixel(x + 3, y + 3))
        }
    }
}

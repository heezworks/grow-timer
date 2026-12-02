package app.sn62kr.grow.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.sn62kr.grow.core.draw.PlantSpot
import app.sn62kr.grow.core.draw.Pose
import app.sn62kr.grow.core.garden.GardenState
import app.sn62kr.grow.core.garden.PlantState
import app.sn62kr.grow.core.pixel.Chibi
import app.sn62kr.grow.core.pixel.Look
import app.sn62kr.grow.core.pixel.Pix
import app.sn62kr.grow.core.pixel.Terrace
import app.sn62kr.grow.core.pixel.TerraceInput
import kotlin.math.roundToInt

/** 정원 상태 → 테라스 입력(D73). 지금 식물은 큰 화분, 다 자란 것은 난간 위에 최근 것부터. */
fun terraceInput(gs: GardenState, seed: Long, pose: Pose, dusk: Boolean, look: Look = Chibi.ME, slots: Boolean = true) = TerraceInput(
    seed, gs.current.spot(), gs.grown.reversed().map { it.spot() }, gs.stillLife.coerceAtMost(Terrace.THINGS), look, pose, dusk, slots,
)

fun PlantState.spot() = PlantSpot(species, seed, growth)

/** 아트픽셀 → 비트맵(한 칸 = 한 픽셀). 화면에서는 최근접으로 키운다. */
fun Pix.toBitmap(): Bitmap = Bitmap.createBitmap(d, w, h, Bitmap.Config.ARGB_8888)

/**
 * 픽셀 테라스(D73). 그림은 저장하지 않고 입력으로 매번 그린다(D43). 다크 모드면 저녁.
 * [cropTop]·[cropBottom]: 위아래를 이만큼(아트픽셀) 잘라 낮게 보인다 — 홈은 시작 버튼이 첫 화면에 보이게 자른다.
 */
@Composable
fun SceneView(gs: GardenState, seed: Long, pose: Pose, description: String, modifier: Modifier = Modifier,
              look: Look = Chibi.ME, cropTop: Int = 0, cropBottom: Int = 0, slots: Boolean = true) {
    val dusk = isSystemInDarkTheme()
    val pix = remember(gs, seed, pose, dusk, look, slots) { Terrace.build(terraceInput(gs, seed, pose, dusk, look, slots)) }
    PixelImage(pix, description, modifier, cropTop, cropBottom)
}

/** 아트픽셀 그림을 칸 경계 그대로(최근접) 키워 그린다 — 흐리게 늘어난 픽셀은 픽셀 앱의 대표 불만이다(재설계 보고서). */
@Composable
fun PixelImage(pix: Pix, description: String, modifier: Modifier = Modifier, cropTop: Int = 0, cropBottom: Int = 0) {
    val img: ImageBitmap = remember(pix) { pix.toBitmap().asImageBitmap() }
    val h = pix.h - cropTop - cropBottom
    Canvas(modifier.aspectRatio(pix.w.toFloat() / h).semantics { contentDescription = description }) {
        drawImage(img, srcOffset = IntOffset(0, cropTop), srcSize = IntSize(pix.w, h),
            dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), filterQuality = FilterQuality.None)
    }
}

/** 화분 하나만 크게(식물 화면). */
@Composable
fun PlantView(p: PlantState, description: String, modifier: Modifier = Modifier) {
    val dusk = isSystemInDarkTheme()
    PixelImage(remember(p, dusk) { Terrace.plantAlone(p.spot(), dusk) }, description, modifier)
}

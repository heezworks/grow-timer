package app.sn62kr.grow

import android.app.Application
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.sn62kr.grow.core.pixel.Eyewear
import app.sn62kr.grow.core.pixel.Hair
import app.sn62kr.grow.core.pixel.Headwear
import app.sn62kr.grow.core.pixel.Look
import app.sn62kr.grow.core.pixel.Top
import app.sn62kr.grow.core.stats.Recap
import app.sn62kr.grow.core.stats.Span
import app.sn62kr.grow.data.Records
import app.sn62kr.grow.ui.activity.ActivityScreen
import app.sn62kr.grow.ui.activity.ActivityViewModel
import app.sn62kr.grow.ui.home.HomeRoute
import app.sn62kr.grow.ui.home.HomeViewModel
import app.sn62kr.grow.ui.look.LookScreen
import app.sn62kr.grow.ui.look.LookViewModel
import app.sn62kr.grow.ui.plant.CollectionScreen
import app.sn62kr.grow.ui.plant.CollectionViewModel
import app.sn62kr.grow.ui.recap.RecapScreen
import app.sn62kr.grow.ui.recap.RecapViewModel
import app.sn62kr.grow.ui.records.YearScreen
import app.sn62kr.grow.ui.records.YearViewModel
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.random.Random

/**
 * 스토어 스크린샷(1080×1920, 위에 짧은 문구 띠). 문구는 docs/store/listing.md 마지막 표와 같다.
 * 평소 시험에서는 건너뛴다. 찍기: ./gradlew :app:recordRoborazziDebug --tests '*StoreShotsTest*' -Pstore=docs/store/shots
 * 기록은 꾸며 낸 한 해(2026-01 ~ 12-02)다. 사진은 넣지 않는다(실제와 다른 그림을 보이지 않으려고).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StoreShotsTest {
    @get:Rule val compose = createComposeRule()
    private val app: Application = ApplicationProvider.getApplicationContext()
    private val clock = FakeClock(LocalDateTime.of(2026, 12, 2, 20, 30))
    private val g = testGraph(app, clock)
    private val out = System.getProperty("store.shots")?.let(::File)

    private fun waitFor(what: () -> Boolean) = compose.waitUntil(20_000) { shadowOf(Looper.getMainLooper()).idle(); what() }
    private fun waitText(t: String) = waitFor { compose.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty() }

    private class Names(val reading: String, val guitar: String, val knitting: String, val scarf: String, val bag: String, val notes: List<String>)
    private val ko = Names("독서", "기타", "뜨개질", "겨울 목도리", "여름 가방", listOf("한 단 더", "코 잡기를 다시 했다", "색이 예쁘게 나온다", "오늘은 천천히"))
    private val en = Names("Reading", "Guitar", "Knitting", "Winter scarf", "Summer bag", listOf("One more row", "Cast on again", "Love these colors", "Slow evening"))

    /** 꾸며 낸 한 해: 독서는 한 해 내내 주 3일쯤, 기타는 주 2일쯤, 뜨개질은 9월에 처음 시작(처음 해 봐요). 합 약 150시간. */
    private fun seed(n: Names): String = runBlocking {
        val z = ZoneId.of("Asia/Seoul"); val today = clock.today(); val r = Random(7)
        g.settings.ensureGardenSeed(); g.settings.setOnboarded()
        g.settings.setLook(Look(skin = 1, hair = Hair.WAVY, hairColor = 2, headwear = Headwear.STRAW, eyewear = Eyewear.NONE, top = Top.STRIPE, shirt = 3, accent = 1, wearColor = 4))
        val reading = g.records.addActivity(n.reading, 0, "reading")
        val guitar = g.records.addActivity(n.guitar, 2, "instrument")
        val knit = g.records.addActivity(n.knitting, 1, "knitting", firstTime = true)
        val scarf = g.records.addWork(knit.id, n.scarf); val bag = g.records.addWork(knit.id, n.bag)
        g.records.setWorkDone(bag, true)
        var d = LocalDate.of(2026, 1, 5)
        var knitN = 0
        while (!d.isAfter(today)) {
            if (r.nextFloat() < 0.42f) g.records.addManual(reading.id, d, (20 + r.nextInt(35)) * 60, z, today)
            if (r.nextFloat() < 0.27f) g.records.addManual(guitar.id, d, (25 + r.nextInt(40)) * 60, z, today)
            if (!d.isBefore(LocalDate.of(2026, 9, 1)) && r.nextFloat() < 0.5f) {
                val res = g.records.addManual(knit.id, d, (30 + r.nextInt(45)) * 60, z, today)
                if (res is Records.AddResult.Added) {
                    val work = if (d.isBefore(LocalDate.of(2026, 10, 10))) bag else scarf
                    g.records.setExtras(res.session.id, work.id, if (knitN % 5 == 0) n.notes[(knitN / 5) % n.notes.size] else null, if (knitN % 3 == 0) knitN % 4 else null, null)
                    knitN++
                }
            }
            d = d.plusDays(1)
        }
        // 홈의 "지난주 돌아보기" 띠는 빼고 장면을 크게(그 주의 시작은 설정의 주 시작 요일을 따른다)
        g.settings.setRecapSeen(Recap.range(Span.WEEK, today, g.weekStart(), 1).first.toString())
        knit.id
    }

    /** 문구 띠 + 폰 화면(실제 크기 360×640dp를 줄여서). */
    @Composable
    private fun Shot(caption: String, screen: @Composable () -> Unit) {
        Column(Modifier.fillMaxSize().background(Color(0xFFFFF4DF))) {
            Text(caption, color = Color(0xFF4A3049), fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().height(100.dp).padding(start = 24.dp, end = 24.dp, top = 36.dp))
            // 폰 화면은 실제 크기(360×640dp)로 그린 뒤 0.8배: 자리는 288×512dp
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                Box(Modifier.size(288.dp, 512.dp)) {
                    Box(Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).requiredSize(360.dp, 640.dp).graphicsLayer {
                        scaleX = 0.8f; scaleY = 0.8f; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                        shape = RoundedCornerShape(28.dp); clip = true; shadowElevation = 24f
                    }) { AppFrame(screen) }
                }
            }
        }
    }

    @Composable
    private fun WithTabs(selected: Int, content: @Composable () -> Unit) {
        Scaffold(bottomBar = {
            NavigationBar {
                listOf(Triple(R.string.tab_home, Icons.Default.Home, 0), Triple(R.string.tab_year, Icons.Default.DateRange, 1), Triple(R.string.tab_friends, Icons.Default.Face, 2)).forEach { (l, i, k) ->
                    NavigationBarItem(selected = k == selected, onClick = {}, icon = { Icon(i, null) }, label = { Text(stringResource(l)) })
                }
            }
        }) { pad -> Box(Modifier.padding(pad)) { content() } }
    }

    private fun run(lang: String, n: Names, captions: List<String>, waits: List<String>) {
        assumeTrue("스토어 사진은 -Pstore를 줄 때만", out != null)
        val knit = seed(n)
        // setContent는 시험마다 한 번만 된다 — 한 내용 안에서 화면을 바꿔 가며 찍는다
        var step by mutableIntStateOf(0)
        compose.setContent {
            when (step) {
                0 -> Shot(captions[0]) { WithTabs(0) { HomeRoute(remember { HomeViewModel(g) }, onActivities = {}) } }
                1 -> Shot(captions[1]) { WithTabs(1) { YearScreen(remember { YearViewModel(g) }) } }
                2 -> Shot(captions[2]) { ActivityScreen(remember { ActivityViewModel(g, knit) }, onBack = {}) }
                3 -> Shot(captions[3]) { CollectionScreen(remember { CollectionViewModel(g) }, onBack = {}) }
                4 -> Shot(captions[4]) { LookScreen(remember { LookViewModel(g) }, onBack = {}) }
                else -> Shot(captions[5]) { RecapScreen(remember { RecapViewModel(g, Span.MONTH, 1) }, onBack = {}) }
            }
        }
        for (k in 0..5) {
            step = k
            waitText(waits[k])
            compose.waitForIdle()
            compose.onRoot().captureRoboImage(File(out, "$lang-${k + 1}.png").path)
        }
    }

    @Test @Config(qualifiers = "ko-w360dp-h640dp-xxhdpi")
    fun korean() = run("ko", ko,
        listOf("취미에 쓰는 시간은 작은 휴가", "한 해를 칸으로", "만든 것을 남겨요", "시간이 쌓이면 물건이 놓여요", "나를 닮게 꾸며요", "견주지 않는 돌아보기"),
        listOf("뜨개질", "독서", "겨울 목도리", "테라스 물건", "머리 모양", "11월"))

    @Test @Config(qualifiers = "en-w360dp-h640dp-xxhdpi")
    fun english() = run("en", en,
        listOf("A small vacation for your hobby time", "Your year, in pixels", "Keep what you made", "Things appear as hours add up", "Make it look like you", "A gentle look back"),
        listOf("Knitting", "Reading", "Winter scarf", "Terrace things", "Hair", "Last month"))
}

package app.sn62kr.grow

import android.Manifest
import android.app.Application
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.sn62kr.grow.ui.home.HomeRoute
import app.sn62kr.grow.ui.home.HomeViewModel
import app.sn62kr.grow.ui.onboarding.OnboardingScreen
import app.sn62kr.grow.ui.onboarding.OnboardingViewModel
import app.sn62kr.grow.ui.recap.RecapScreen
import app.sn62kr.grow.ui.recap.RecapViewModel
import app.sn62kr.grow.core.stats.Span
import app.sn62kr.grow.ui.theme.GrowTheme
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import app.sn62kr.grow.core.model.Feel
import app.sn62kr.grow.data.Records
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performTextInput
import app.sn62kr.grow.ui.activity.ActivityScreen
import app.sn62kr.grow.ui.look.LookScreen
import app.sn62kr.grow.ui.look.LookViewModel
import androidx.compose.ui.test.onNodeWithContentDescription
import app.sn62kr.grow.ui.activity.ActivityViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlinx.coroutines.flow.first

/**
 * 화면 흐름 시험 + 화면 사진(D62). 폰 없이 JVM에서 돈다.
 * 사진은 app/screenshots/에 남는다. 기준 사진 비교는 CI가 리눅스 기준을 만든 뒤에 켠다(.github/workflows/ci.yml).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ko-w400dp-h860dp-xxhdpi")
class FlowTest {
    @get:Rule val compose = createComposeRule()

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val clock = FakeClock()
    private val g = testGraph(app, clock)

    init { shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS) }

    /** Robolectric에서 compose.waitUntil은 메인 스레드 큐를 돌리지 않는다 — 메인으로 돌아오는 코루틴이 멈춘 채 남는다. 직접 돌린다. */
    // 15초: CI 기계가 느리다
    private fun waitFor(what: () -> Boolean) = compose.waitUntil(15_000) { shadowOf(Looper.getMainLooper()).idle(); what() }

    private fun waitText(text: String) = waitFor { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    @Test fun onboardingCreatesPickedActivities() {
        var done = false
        compose.setContent { AppFrame { OnboardingScreen(OnboardingViewModel(g)) { done = true } } }
        compose.onRoot().captureRoboImage("screenshots/01-onboarding.png")
        compose.onNodeWithText("독서").performClick()
        compose.onNodeWithText("악기").performClick()
        waitText("이 가운데 처음 해 보는 게 있으면 골라 주세요.")
        compose.onAllNodesWithText("악기")[1].performClick() // 아래 줄: 처음 해 보는 것
        compose.onNodeWithText("시작").performClick()
        waitFor { done }
        val acts = runBlocking { g.records.allActivities.first() }
        assertEquals(listOf("독서", "악기"), acts.map { it.name })
        assertEquals(listOf(false, true), acts.map { it.firstTime })
    }

    @Test fun skipMakesDefaultActivity() {
        var done = false
        compose.setContent { AppFrame { OnboardingScreen(OnboardingViewModel(g)) { done = true } } }
        compose.onNodeWithText("건너뛰기").performClick()
        waitFor { done }
        assertEquals(listOf("나의 시간"), runBlocking { g.records.allActivities.first().map { it.name } })
    }

    @Test fun startFinishShortAndNormal() {
        runBlocking { g.records.addActivities(listOf(Triple("독서", 0, "reading"), Triple("뜨개질", 1, "knitting"))) }
        val vm = HomeViewModel(g)
        compose.setContent { AppFrame { HomeRoute(vm, onActivities = {}) } }
        waitText("첫 시간을 재면 싹이 나요.")
        waitText("독서")
        compose.onRoot().captureRoboImage("screenshots/02-home-empty.png")

        // 1분 안에 끝내면 묻는다 → 남기기
        compose.onNodeWithText("시작").performClick()
        waitText("끝내기")
        clock.advance(20_000)
        compose.onNodeWithText("끝내기").performClick()
        waitText("1분이 안 됐어요. 그래도 남길까요?")
        compose.onRoot().captureRoboImage("screenshots/03-short-ask.png")
        compose.onNodeWithText("남기기").performClick()
        waitText("오늘 " + nb("1분 미만")) // 장면이 커져 오늘 목록은 화면 아래 — 위쪽 합계로 본다

        // 뜨개질 32분: 받침이 있으니 "뜨개질과"
        compose.onNodeWithText("뜨개질").performClick()
        compose.onNodeWithText("25분").performClick()
        compose.onNodeWithText("시작").performClick()
        waitText("끝내기")
        clock.advance(10 * 60_000)
        compose.mainClock.advanceTimeBy(500)
        compose.onRoot().captureRoboImage("screenshots/04-timer-countdown.png")
        clock.advance(22 * 60_000)
        compose.onNodeWithText("끝내기").performClick()
        waitText("뜨개질과 " + nb("32분") + "을 보냈어요. 식물이 조금 달라졌어요.") // 20초 + 32분: 첫 식물이 30분 단계를 넘었다
        waitText("뜨개질과 " + nb("32분") + "을 보냈어요") // 5분이 넘으면 "어땠어요?" 시트
        captureScreenRoboImage("screenshots/42-after-sheet.png")
        compose.onNodeWithText("건너뛰기").performClick()
        waitFor { compose.onAllNodesWithText("건너뛰기").fetchSemanticsNodes().isEmpty() }
        compose.onRoot().captureRoboImage("screenshots/05-home-today.png")
        compose.onNodeWithText("오늘 " + nb("32분")).assertIsDisplayed()

        assertEquals(listOf(32 * 60, 20), vm.todaySessions.value.map { it.durationSec }) // 화면이 보는 값으로 본다(메인에서 DB를 막고 읽지 않는다)
    }

    @Test fun homeLargeFont() {
        RuntimeEnvironment.setFontScale(2f)
        runBlocking { g.records.addActivities(listOf(Triple("정원 가꾸기", 0, "gardening"), Triple("뜨개질", 1, "knitting"))) }
        compose.setContent { AppFrame { HomeRoute(HomeViewModel(g), onActivities = {}) } }
        waitText("정원 가꾸기")
        compose.onRoot().captureRoboImage("screenshots/06-home-font2x.png")
    }

    @Test fun welcomeBackAfterAWeek() {
        runBlocking {
            val a = g.records.addActivity("독서", 0, "reading")
            g.records.addManual(a.id, clock.today().minusDays(10), 1800, java.time.ZoneId.of("Asia/Seoul"), clock.today())
        }
        compose.setContent { AppFrame { HomeRoute(HomeViewModel(g), onActivities = {}) } }
        waitText("다시 왔네요. 식물은 그대로 기다리고 있었어요.")
    }

    @Test fun dismissingShortAskResumes() {
        runBlocking { g.records.addActivities(listOf(Triple("독서", 0, "reading"))) }
        compose.setContent { AppFrame { HomeRoute(HomeViewModel(g), onActivities = {}) } }
        waitText("독서")
        compose.onNodeWithText("시작").performClick()
        waitText("끝내기")
        compose.onNodeWithText("끝내기").performClick()
        waitText("1분이 안 됐어요. 그래도 남길까요?")
        androidx.test.espresso.Espresso.pressBack() // 창 닫기 → 멈추기 전으로
        waitFor { runBlocking { g.timerStore.get()?.isPaused == false } }
        assertTrue(runBlocking { g.timerStore.get() != null })
    }

    @Test fun milestoneWhenCrossingOneHour() {
        val a = runBlocking { g.records.addActivity("독서", 0, "reading").also { g.records.addManual(it.id, clock.today().minusDays(1), 50 * 60, java.time.ZoneId.of("Asia/Seoul"), clock.today()) } }
        compose.setContent { AppFrame { HomeRoute(HomeViewModel(g), onActivities = {}) } }
        waitText("독서")
        compose.onNodeWithText("시작").performClick()
        waitText("끝내기")
        clock.advance(15 * 60_000)
        compose.onNodeWithText("끝내기").performClick()
        waitText("건너뛰기") // 먼저 "어땠어요?", 닫으면 이정표
        compose.onNodeWithText("건너뛰기").performClick()
        waitText("독서 · 1시간")
        compose.onAllNodesWithText("어느새 독서와 1시간을 함께 보냈어요. 다음은 5시간이에요.")[0].assertIsDisplayed()
        compose.onRoot().captureRoboImage("screenshots/41-milestone.png")
        compose.onNodeWithText("좋아요").performClick()
        waitFor { compose.onAllNodesWithText("독서 · 1시간").fetchSemanticsNodes().isEmpty() }
        assertEquals(a.id, runBlocking { g.records.allChrono.first() }.last().activityId)
    }

    @Test fun lastWeekPromptOpensOnce() {
        runBlocking {
            val a = g.records.addActivity("뜨개질", 1, "knitting")
            g.records.addManual(a.id, clock.today().minusDays(7), 90 * 60, java.time.ZoneId.of("Asia/Seoul"), clock.today())
        }
        var opened = false
        compose.setContent { AppFrame { HomeRoute(HomeViewModel(g), onActivities = {}, onRecap = { opened = true }) } }
        waitText("지난주 돌아보기")
        compose.onNodeWithText("보기").performClick()
        waitFor { opened }
        waitFor { compose.onAllNodesWithText("지난주 돌아보기").fetchSemanticsNodes().isEmpty() }
    }

    @Test fun recapWeek() {
        runBlocking {
            val z = java.time.ZoneId.of("Asia/Seoul"); val t = clock.today()
            val a = g.records.addActivity("기타", 0, "instrument"); val b = g.records.addActivity("독서", 1, "reading")
            g.records.addManual(a.id, t.minusDays(30), 50 * 60, z, t)     // 이번 주 앞: 이정표 세기용
            g.records.addManual(a.id, t, 40 * 60, z, t)                    // 1시간을 넘는다
            g.records.addManual(b.id, t, 25 * 60, z, t)
        }
        compose.setContent { AppFrame { RecapScreen(RecapViewModel(g, Span.WEEK, 0), onBack = {}) } }
        waitText("이번 주")
        waitText("기타 1시간")
        compose.onAllNodesWithText(nb("1시간 5분"))[0].assertIsDisplayed()
        compose.onRoot().captureRoboImage("screenshots/40-recap-week.png")
    }

    @Test fun afterSheetSavesPieceFeelAndLine() {
        val a = runBlocking { g.records.addActivity("뜨개질", 1, "knitting") }
        compose.setContent { AppFrame { HomeRoute(HomeViewModel(g), onActivities = {}) } }
        waitText("뜨개질")
        compose.onNodeWithText("시작").performClick()
        waitText("끝내기")
        clock.advance(30 * 60_000)
        compose.onNodeWithText("끝내기").performClick()
        waitText("새 작품")
        compose.onNodeWithText("새 작품").performClick()
        waitFor { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size == 2 }
        compose.onAllNodes(hasSetTextAction())[0].performTextInput("겨울 목도리")
        compose.onNodeWithText("뿌듯해요").performClick()
        compose.onAllNodes(hasSetTextAction())[1].performTextInput("첫 줄 완성")
        compose.onNodeWithText("남기기").performClick()
        waitFor { runBlocking { g.records.sessionsOf(a.id).first().firstOrNull()?.note } == "첫 줄 완성" }
        val s = runBlocking { g.records.sessionsOf(a.id).first().first() }
        val w = runBlocking { g.records.worksOf(a.id).first() }
        assertEquals(listOf("겨울 목도리"), w.map { it.title })
        assertEquals(w[0].id, s.workId)
        assertEquals(Feel.PROUD, s.feel)
    }

    @Test fun activityScreenShowsPiecesAndNotes() {
        val a = runBlocking {
            val z = java.time.ZoneId.of("Asia/Seoul"); val t = clock.today()
            val a = g.records.addActivity("뜨개질", 1, "knitting")
            val w = g.records.addWork(a.id, "겨울 목도리"); val done = g.records.addWork(a.id, "여름 가방")
            g.records.setWorkDone(done, true)
            for (d in 0..6) {
                val r = g.records.addManual(a.id, t.minusDays(d * 3L), (40 + d * 10) * 60, z, t) as Records.AddResult.Added
                g.records.setExtras(r.session.id, if (d < 4) w.id else done.id, if (d % 2 == 0) "한 단 더" else null, d % 4, null)
            }
            a
        }
        compose.setContent { AppFrame { ActivityScreen(ActivityViewModel(g, a.id), onBack = {}) } }
        waitText("겨울 목도리")
        waitText("여름 가방")
        compose.onAllNodesWithText("한 단 더")[0].assertIsDisplayed()
        compose.onRoot().captureRoboImage("screenshots/43-activity.png")
    }

    @Test fun lookScreenSavesChoice() {
        compose.setContent { AppFrame { LookScreen(LookViewModel(g), onBack = {}) } }
        waitText("머리 모양")
        compose.onRoot().captureRoboImage("screenshots/44-look.png")
        compose.onNodeWithContentDescription("머리색 4").performClick()
        waitFor { runBlocking { g.settings.look.first().hairColor } == 3 }
    }
}

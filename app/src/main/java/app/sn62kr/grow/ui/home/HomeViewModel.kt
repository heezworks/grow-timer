package app.sn62kr.grow.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.sn62kr.grow.Graph
import app.sn62kr.grow.core.model.Activity
import app.sn62kr.grow.core.model.Session
import app.sn62kr.grow.core.draw.Pose
import app.sn62kr.grow.core.garden.Garden
import app.sn62kr.grow.core.garden.GardenState
import app.sn62kr.grow.core.stats.Milestones
import app.sn62kr.grow.core.stats.Recap
import app.sn62kr.grow.core.stats.Span
import app.sn62kr.grow.core.stats.Sums
import app.sn62kr.grow.core.stats.YearGrid
import app.sn62kr.grow.core.time.Rules
import app.sn62kr.grow.core.time.RunningTimer
import app.sn62kr.grow.core.time.TimerMath
import app.sn62kr.grow.data.Records
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

/** 끝내기를 눌렀을 때 먼저 물어야 하는 것(design.md 2절). */
sealed interface FinishAsk {
    data class Short(val sec: Int) : FinishAsk
    data object OverMax : FinishAsk
    data object StalePause : FinishAsk
}

/** 끝낸 순간 식물에 생긴 일(plan M3 "자랐어요" 순간). */
enum class Growth { LEAF, STAGE, FULL, STILL_LIFE }

sealed interface HomeEvent {
    data class Finished(val activityName: String, val sec: Int, val growth: Growth) : HomeEvent
    data class Added(val activityName: String, val sec: Int, val date: LocalDate) : HomeEvent
    data class Deleted(val session: Session) : HomeEvent
    data object DayOver : HomeEvent
}

/** "어땠어요?"를 묻는 가장 짧은 시간: 5분(폴라로이드와 같다). 짧은 것까지 물으면 귀찮다. */
const val AFTER_MIN_SEC = 5 * 60

/** 이정표에 닿은 순간(재설계 "보상" ①). 한 번 탭으로 닫는다. */
data class MilestoneHit(val activityName: String, val hours: Int, val next: Int?)

/** 홈의 "지난주 돌아보기" 안내. */
data class RecapPrompt(val from: LocalDate, val totalSec: Long, val days: Int)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(private val g: Graph) : ViewModel() {
    private val stay = SharingStarted.WhileSubscribed(5_000)

    val activities: StateFlow<List<Activity>> = g.records.allActivities.stateIn(viewModelScope, stay, emptyList())
    val selectedId = MutableStateFlow<String?>(null)

    val today: StateFlow<LocalDate> = g.today.stateIn(viewModelScope, SharingStarted.Eagerly, g.clock.today())

    /** 홈의 격자는 올해·전체 활동. 해 넘기기와 활동별은 "한 해" 탭에서. */
    private val daily = g.records.daily(null)
    val grid: StateFlow<YearGrid?> = combine(daily, today, g.weekStartFlow) { d, t, w -> YearGrid.build(t.year, w, d, t) }.stateIn(viewModelScope, stay, null)
    val yearSec: StateFlow<Long> = combine(daily, today, g.weekStartFlow) { d, t, w -> Sums.totals(d, t, w).yearSec }.stateIn(viewModelScope, stay, 0L)

    /**
     * "다시 왔네요" — 마지막으로 보낸 날이 7일 넘게 지났고 오늘은 아직 없을 때(spec 2-1). 벌·경고가 아니라 반김(D23).
     * 기록을 못 읽으면 [dbError](spec 2-1 오류 문구).
     */
    val dbError = MutableStateFlow(false)
    val welcomeBack: StateFlow<Boolean> = combine(g.records.allChrono, today) { l, t ->
        val last = l.maxByOrNull { it.localDate }?.localDate?.let(LocalDate::parse) ?: return@combine false
        last.plusDays(7).isBefore(t)
    }.catch { dbError.value = true; emit(false) }.stateIn(viewModelScope, stay, false)

    val garden: StateFlow<GardenState?> = g.garden.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val look: StateFlow<app.sn62kr.grow.core.pixel.Look> = g.settings.look.stateIn(viewModelScope, SharingStarted.Eagerly, app.sn62kr.grow.core.pixel.Chibi.ME)
    val gardenSeed: StateFlow<Long> = g.settings.gardenSeed.stateIn(viewModelScope, SharingStarted.Eagerly, 0L)
    private val totalSec: StateFlow<Long> = g.records.totalSec.stateIn(viewModelScope, SharingStarted.Eagerly, 0L)

    /** 활동별 모든 기록의 합 — 이정표를 센다. */
    private val activityTotals: StateFlow<Map<String, Long>> = g.records.activityTotalsAll.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** 고른 활동의 다음 이정표(홈의 작은 줄). */
    val nextMilestone: StateFlow<Pair<Activity, Milestones.Next>?> = combine(activityTotals, selectedId, activities) { t, sel, acts ->
        val a = acts.firstOrNull { it.id == sel && !it.archived } ?: acts.firstOrNull { !it.archived } ?: return@combine null
        Milestones.next(t[a.id] ?: 0L)?.let { a to it }
    }.stateIn(viewModelScope, stay, null)

    val milestone = MutableStateFlow<MilestoneHit?>(null)

    /** 끝낸 뒤 "어땠어요?" 시트. 5분 넘게 보낸 시간에만(폴라로이드와 같은 선). */
    val after = MutableStateFlow<AfterSession?>(null)

    fun worksFor(activityId: String) = g.records.worksOf(activityId)

    fun skipAfter() { after.value = null }

    /** 남긴 것을 세션에 붙인다. 사진은 줄여서 앱 전용 폴더로 복사한다. */
    fun saveAfter(a: AfterSession, workId: String?, newWork: String?, note: String, feel: Int?, photo: android.net.Uri?) {
        after.value = null
        viewModelScope.launch {
            val wid = newWork?.let { g.records.addWork(a.activityId, it).id } ?: workId
            val name = photo?.let { u -> kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { g.photos.importFrom(g.appContext.contentResolver, u, a.sessionId) } }
            g.records.setExtras(a.sessionId, wid, note, feel, name)
        }
    }

    /** 지난주에 보낸 시간이 있고 아직 열거나 닫지 않았으면 안내한다. 지난주와 견주지 않는다 — 쌓인 것만. */
    val recapPrompt: StateFlow<RecapPrompt?> = combine(g.records.allChrono, today, g.weekStartFlow, g.settings.recapSeen) { all, t, ws, seen ->
        val (from, to) = Recap.range(Span.WEEK, t, ws, 1)
        if (seen == from.toString()) return@combine null
        Recap.of(Span.WEEK, from, to, all).takeIf { !it.isEmpty }?.let { RecapPrompt(from, it.totalSec, it.days) }
    }.catch { emit(null) }.stateIn(viewModelScope, stay, null)

    fun closeRecapPrompt(from: LocalDate) = viewModelScope.launch { g.settings.setRecapSeen(from.toString()) }

    private fun hit(activityId: String, before: Long, add: Int): MilestoneHit? =
        Milestones.crossed(before, before + add)?.let { h -> MilestoneHit(nameOf(activityId), h, Milestones.next(before + add)?.hours) }

    /** "나"의 자세: 도는 타이머의 활동, 아니면 고른 활동(Q15). */
    fun poseFor(activityId: String?): Pose = Pose.of(activities.value.firstOrNull { it.id == activityId }?.iconKey)

    val selectedDay = MutableStateFlow<LocalDate?>(null)
    val daySessions: StateFlow<List<Session>> = selectedDay.flatMapLatest { d -> if (d == null) flowOf(emptyList()) else g.records.day(d) }
        .stateIn(viewModelScope, stay, emptyList())

    val todaySessions: StateFlow<List<Session>> = today.flatMapLatest { g.records.day(it) }.stateIn(viewModelScope, stay, emptyList())

    /** null = 아직 모름(첫 읽기 전). */
    val running: StateFlow<Loaded<RunningTimer?>> = g.timer.running.let { f ->
        flow { f.collect { emit(Loaded(it)) } }.stateIn(viewModelScope, SharingStarted.Eagerly, Loaded.Loading())
    }

    val ask = MutableStateFlow<FinishAsk?>(null)
    private val _events = MutableSharedFlow<HomeEvent>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    val targetMin = MutableStateFlow<Int?>(null)

    private var staleChecked = false

    fun now() = g.clock.now()
    fun canNotify() = g.notifier.canNotify()
    fun nameOf(id: String) = activities.value.firstOrNull { it.id == id }?.name ?: ""

    fun start() {
        val id = selectedId.value ?: activities.value.firstOrNull { !it.archived }?.id ?: return
        viewModelScope.launch {
            g.timer.start(id, nameOf(id), targetMin.value?.times(60))
            runCatching { g.friends.pushStatus(true, iconOf(id), todayMin()) } // 친구에게 "하는 중"(켰을 때만)
        }
    }

    private fun iconOf(id: String) = activities.value.firstOrNull { it.id == id }?.iconKey
    private suspend fun todayMin() = (g.records.daySum(g.clock.today().toString()) / 60)

    /** 오늘 같은 활동(아이콘)에 시간을 보낸 사람 수 — 셋 이상일 때만 보인다(적으면 초라하다, 보고서). 가짜 인원은 넣지 않는다. */
    val together = MutableStateFlow<Map<String, Int>>(emptyMap())
    fun refreshTogether() = viewModelScope.launch { together.value = runCatching { g.friends.tally() }.getOrDefault(emptyMap()) }

    fun pause(t: RunningTimer) = viewModelScope.launch { g.timer.pause(nameOf(t.activityId)) }
    fun resume(t: RunningTimer) = viewModelScope.launch { g.timer.resume(nameOf(t.activityId)) }

    /** 앱을 열었을 때 한 번: 멈춘 채 12시간이 지났으면 끝낼지 묻는다. */
    fun checkStale(t: RunningTimer) {
        if (staleChecked) return
        staleChecked = true
        if (t.isPaused && TimerMath.pausedForMs(t, now()) > Rules.STALE_PAUSE_MS) ask.value = FinishAsk.StalePause
    }

    fun requestFinish(t: RunningTimer) {
        val r = TimerMath.read(t, now())
        val q = when {
            r.needsCorrection -> FinishAsk.OverMax
            r.activeMs < Rules.SHORT_SESSION_MS -> FinishAsk.Short(TimerMath.durationSec(r))
            else -> return commit(t, TimerMath.durationSec(r))
        }
        // 묻는 동안 시간이 흐르지 않게 먼저 멈춘다. 멈춤이 저장된 뒤에 창을 띄운다(닫으면 resume이 뒤따르도록).
        viewModelScope.launch {
            g.timer.pause(nameOf(t.activityId))
            ask.value = q
        }
    }

    fun commit(t: RunningTimer, sec: Int?) {
        ask.value = null
        viewModelScope.launch {
            val before = totalSec.value
            val actBefore = g.records.recordedSec(t.activityId)
            val s = g.timer.finish(sec) ?: return@launch
            runCatching { g.friends.pushStatus(false, iconOf(t.activityId), todayMin()); g.friends.tallyIfDue(); refreshTogether() }
            // 이정표에 닿았으면 그것만 크게 보여 준다(보상 연출은 한 번에 하나, 탭 한 번 — 보고서 "넣지 않는 것")
            val m = hit(t.activityId, actBefore, s.durationSec)
            if (s.durationSec >= AFTER_MIN_SEC) after.value = AfterSession(s.id, t.activityId, nameOf(t.activityId), s.durationSec)
            if (m != null) milestone.value = m
            else _events.emit(HomeEvent.Finished(nameOf(t.activityId), s.durationSec, growth(before, before + s.durationSec)))
        }
    }

    private fun growth(before: Long, after: Long): Growth {
        val a = Garden.of(before, gardenSeed.value); val b = Garden.of(after, gardenSeed.value)
        return when {
            b.current.order > a.current.order -> Growth.FULL
            b.current.stage > a.current.stage -> Growth.STAGE
            b.stillLife > a.stillLife -> Growth.STILL_LIFE
            else -> Growth.LEAF
        }
    }

    /** 묻는 창을 닫으면 멈추기 전으로 돌린다. */
    fun dismissAsk(t: RunningTimer) {
        val a = ask.value
        ask.value = null
        if (a is FinishAsk.Short || a is FinishAsk.OverMax) resume(t)
    }

    fun finishFromStale(t: RunningTimer) {
        ask.value = null
        requestFinish(t)
    }

    fun addManual(activityId: String, date: LocalDate, sec: Int) = viewModelScope.launch {
        val actBefore = g.records.recordedSec(activityId)
        when (val r = g.records.addManual(activityId, date, sec, g.clock.zone(), g.clock.today())) {
            is Records.AddResult.Added -> hit(activityId, actBefore, sec)?.let { milestone.value = it } ?: _events.emit(HomeEvent.Added(nameOf(activityId), sec, date))
            Records.AddResult.OverDay -> _events.emit(HomeEvent.DayOver)
            Records.AddResult.Future -> Unit // 날짜 고르기에서 미래는 못 고른다
        }
    }

    fun updateSession(s: Session) = viewModelScope.launch {
        if (!g.records.updateSession(s)) _events.emit(HomeEvent.DayOver)
    }

    fun deleteSession(s: Session) = viewModelScope.launch {
        g.records.deleteSession(s.id)
        _events.emit(HomeEvent.Deleted(s))
    }

    fun undoDelete(s: Session) = viewModelScope.launch { g.records.restoreSession(s) }

    fun select(id: String) = selectedId.update { id }

    val askedNotify: StateFlow<Boolean> = g.settings.hasAskedNotify.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    fun markAskedNotify() = viewModelScope.launch { g.settings.setAskedNotify() }
}

/** 첫 읽기 전과 "없음"을 가른다 — 앱을 열 때 홈이 잠깐 보였다가 타이머로 바뀌는 깜빡임을 막는다. */
sealed interface Loaded<T> {
    class Loading<T> : Loaded<T>
    data class Value<T>(val v: T) : Loaded<T>

    companion object {
        operator fun <T> invoke(v: T): Loaded<T> = Value(v)
    }
}

package app.sn62kr.grow.ui.recap

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.sn62kr.grow.Graph
import app.sn62kr.grow.R
import app.sn62kr.grow.core.model.Activity
import app.sn62kr.grow.core.stats.Recap
import app.sn62kr.grow.core.stats.Span
import app.sn62kr.grow.ui.ColorDot
import app.sn62kr.grow.ui.Text
import app.sn62kr.grow.ui.theme.ActivityColors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

/** 한 주·한 달 돌아보기. [offset] 1 = 지난주(지난달). 지난번과 견주는 숫자는 없다 — 이번에 쌓인 것만. */
class RecapViewModel(g: Graph, span0: Span, offset0: Int) : ViewModel() {
    private val stay = SharingStarted.WhileSubscribed(5_000)
    val span = MutableStateFlow(span0)
    val offset = MutableStateFlow(offset0)
    val activities: StateFlow<List<Activity>> = g.records.allActivities.stateIn(viewModelScope, stay, emptyList())

    val recap: StateFlow<Recap?> = combine(g.records.allChrono, g.today, g.weekStartFlow, span, offset) { all, t, ws, sp, off ->
        val (from, to) = Recap.range(sp, t, ws, off)
        Recap.of(sp, from, to, all)
    }.stateIn(viewModelScope, stay, null)

    init { // 신호의 "돌아보기를 열었다" 칸(D63 고침): 연 주만 기억한다
        viewModelScope.launch { g.settings.setRecapOpenedWeek(app.sn62kr.grow.net.Friends.isoWeek(g.clock.today())) }
    }

    fun setSpan(s: Span) { span.value = s; offset.value = 0 }
    fun shift(by: Int) { offset.value = (offset.value - by).coerceAtLeast(0) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecapScreen(vm: RecapViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val r by vm.recap.collectAsStateWithLifecycle()
    val span by vm.span.collectAsStateWithLifecycle()
    val offset by vm.offset.collectAsStateWithLifecycle()
    val acts by vm.activities.collectAsStateWithLifecycle()
    fun act(id: String) = acts.firstOrNull { it.id == id }

    Scaffold(topBar = {
        TopAppBar(title = { Text(stringResource(R.string.recap_title)) }, windowInsets = WindowInsets(0),
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } })
    }) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(bottom = 32.dp)) {
            item {
                Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(span == Span.WEEK, { vm.setSpan(Span.WEEK) }, { Text(stringResource(R.string.recap_week)) })
                    FilterChip(span == Span.MONTH, { vm.setSpan(Span.MONTH) }, { Text(stringResource(R.string.recap_month)) })
                }
            }
            val rr = r ?: return@LazyColumn
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { vm.shift(-1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.recap_prev)) }
                    Text(rangeLabel(rr, offset), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f).semantics { heading() })
                    IconButton(onClick = { vm.shift(1) }, enabled = offset > 0) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.recap_next)) }
                }
            }
            if (rr.isEmpty) {
                item {
                    Text(stringResource(if (rr.span == Span.WEEK) R.string.recap_empty_week else R.string.recap_empty_month),
                        style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp))
                }
                return@LazyColumn
            }
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Text(Text.duration(ctx, rr.totalSec), style = MaterialTheme.typography.displaySmall)
                    Text(stringResource(R.string.recap_days_sessions, pluralStringResource(R.plurals.grid_days, rr.days, rr.days),
                        pluralStringResource(R.plurals.recap_sessions, rr.sessions, rr.sessions)),
                        style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (rr.milestones.isNotEmpty()) item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Text(stringResource(R.string.recap_milestones), style = MaterialTheme.typography.titleSmall)
                    rr.milestones.forEach { (id, h) ->
                        val a = act(id)
                        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            ColorDot(a?.colorIndex ?: 0)
                            Text(stringResource(R.string.recap_milestone_line, a?.name ?: "", androidx.compose.ui.res.pluralStringResource(R.plurals.milestone_hours, h, h)), style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(start = 10.dp))
                        }
                    }
                }
            }
            item {
                Text(stringResource(R.string.recap_by_activity), style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp))
            }
            val max = rr.perActivity.maxOfOrNull { it.second } ?: 1L
            items(rr.perActivity, key = { it.first }) { (id, sec) ->
                val a = act(id)
                Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ColorDot(a?.colorIndex ?: 0)
                        Text(a?.name ?: "", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 10.dp).weight(1f))
                        Text(Text.duration(ctx, sec), style = MaterialTheme.typography.bodyLarge)
                    }
                    // 막대: 가장 많은 활동을 꽉 채운다. 순위가 아니라 무엇에 시간을 썼는지의 모양
                    Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                        Box(Modifier.fillMaxWidth(sec.toFloat() / max).height(8.dp).clip(RoundedCornerShape(4.dp)).background(ActivityColors[a?.colorIndex ?: 0]))
                    }
                }
            }
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                    rr.bestDay?.let { (d, sec) ->
                        Text(stringResource(R.string.recap_best_day, dayLabel(d), Text.duration(ctx, sec)), style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.height(6.dp))
                    }
                    Text(stringResource(R.string.recap_longest, Text.duration(ctx, rr.longestSec.toLong())), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
private fun rangeLabel(r: Recap, offset: Int): String = when (r.span) {
    Span.WEEK -> when (offset) {
        0 -> stringResource(R.string.recap_this_week)
        1 -> stringResource(R.string.recap_last_week)
        else -> "${short(r.from)} – ${short(r.to)}"
    }
    Span.MONTH -> when (offset) {
        0 -> stringResource(R.string.recap_this_month)
        1 -> stringResource(R.string.recap_last_month)
        else -> r.from.format(DateTimeFormatter.ofPattern(if (Locale.getDefault().language == "ko") "yyyy년 M월" else "MMMM yyyy"))
    }
}

private fun short(d: LocalDate) = d.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT))

private fun dayLabel(d: LocalDate): String {
    val l = Locale.getDefault()
    val dow = d.dayOfWeek.getDisplayName(TextStyle.FULL, l)
    val md = d.format(DateTimeFormatter.ofPattern(if (l.language == "ko") "M월 d일" else "MMM d"))
    return "$dow($md)"
}

package app.sn62kr.grow.ui.activity

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.sn62kr.grow.Graph
import app.sn62kr.grow.R
import app.sn62kr.grow.core.model.Activity
import app.sn62kr.grow.core.model.Session
import app.sn62kr.grow.core.model.Work
import app.sn62kr.grow.core.stats.Milestones
import app.sn62kr.grow.data.Photos
import app.sn62kr.grow.data.Review
import app.sn62kr.grow.ui.ColorDot
import app.sn62kr.grow.ui.Text
import app.sn62kr.grow.ui.home.FEEL_TEXT
import app.sn62kr.grow.ui.review.ReviewSheet
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** 한 활동에 쌓인 것: 시간과 이정표, 처음과 지금, 작품, 남긴 것, 후기(재설계 "성장 기록"). */
class ActivityViewModel(private val g: Graph, val id: String) : ViewModel() {
    private val stay = SharingStarted.WhileSubscribed(5_000)
    val photos: Photos = g.photos
    val activity: StateFlow<Activity?> = g.records.allActivities.map { l -> l.firstOrNull { it.id == id } }.stateIn(viewModelScope, stay, null)
    val sessions: StateFlow<List<Session>> = g.records.sessionsOf(id).stateIn(viewModelScope, stay, emptyList())
    val works: StateFlow<List<Work>> = g.records.worksOf(id).stateIn(viewModelScope, stay, emptyList())
    val reviews: StateFlow<List<Review>> = g.reviews.all.map { l -> l.filter { it.activityId == id } }.stateIn(viewModelScope, stay, emptyList())
    val friendsOn: StateFlow<Boolean> = g.settings.friendCode.map { it != null }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun addWork(title: String) = viewModelScope.launch { g.records.addWork(id, title) }
    fun setDone(w: Work, done: Boolean) = viewModelScope.launch { g.records.setWorkDone(w, done) }
    fun addReview(stars: Int, line: Int, catalogId: String?, title: String?, shared: Boolean) =
        viewModelScope.launch { g.reviews.add(id, stars, line, catalogId, title, shared) }
    fun deleteReview(rid: String) = viewModelScope.launch { g.reviews.delete(rid) }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ActivityScreen(vm: ActivityViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val a by vm.activity.collectAsStateWithLifecycle()
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val works by vm.works.collectAsStateWithLifecycle()
    val reviews by vm.reviews.collectAsStateWithLifecycle()
    val friendsOn by vm.friendsOn.collectAsStateWithLifecycle()
    var adding by rememberSaveable { mutableStateOf(false) }
    var reviewing by rememberSaveable { mutableStateOf(false) }

    val total = sessions.sumOf { it.durationSec.toLong() }
    val workSec = sessions.filter { it.workId != null }.groupBy { it.workId!! }.mapValues { (_, l) -> l.sumOf { it.durationSec.toLong() } }
    val withPhoto = sessions.filter { it.photo != null }.sortedBy { it.startUtc }
    val notes = sessions.filter { it.note != null || it.feel != null || it.photo != null }

    Scaffold(topBar = {
        TopAppBar(title = { Text(a?.name ?: "") }, windowInsets = WindowInsets(0),
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } })
    }) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(bottom = 32.dp)) {
            // 쌓인 시간과 이정표
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ColorDot(a?.colorIndex ?: 0, 14.dp)
                        Text(stringResource(R.string.act_screen_total, Text.duration(ctx, total)), style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.padding(start = 10.dp))
                    }
                    Milestones.next(total)?.let { n ->
                        Text(stringResource(R.string.act_screen_next, androidx.compose.ui.res.pluralStringResource(R.plurals.milestone_hours, n.hours, n.hours), Text.duration(ctx, n.leftSec)),
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val reached = Milestones.reached(total)
                    if (reached.isNotEmpty()) FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        reached.forEach { h -> AssistChip(onClick = {}, label = { Text(stringResource(R.string.act_screen_reached_h, h)) }) }
                    }
                }
            }
            // 처음과 지금: 같은 활동의 가장 이른 사진과 가장 최근 사진
            if (withPhoto.size >= 2) item {
                Section(stringResource(R.string.act_screen_then_now))
                Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PhotoCard(vm.photos, withPhoto.first(), stringResource(R.string.act_screen_then), Modifier.weight(1f))
                    PhotoCard(vm.photos, withPhoto.last(), stringResource(R.string.act_screen_now), Modifier.weight(1f))
                }
            }
            // 작품: 하는 중과 끝낸 것
            item {
                Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.act_screen_works), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).semantics { heading() })
                    TextButton(onClick = { adding = true }) { Text(stringResource(R.string.act_screen_add_work)) }
                }
                if (works.isEmpty()) Text(stringResource(R.string.act_screen_works_empty), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp))
            }
            items(works.filter { it.doneAt == null }, key = { it.id }) { w -> WorkRow(w, workSec[w.id] ?: 0L, sessions.count { it.workId == w.id }) { vm.setDone(w, true) } }
            val done = works.filter { it.doneAt != null }
            if (done.isNotEmpty()) {
                item { Text(stringResource(R.string.act_screen_finished), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 20.dp, top = 12.dp)) }
                items(done, key = { it.id }) { w -> WorkRow(w, workSec[w.id] ?: 0L, sessions.count { it.workId == w.id }) { vm.setDone(w, false) } }
            }
            // 남긴 것
            if (notes.isNotEmpty()) {
                item { Section(stringResource(R.string.act_screen_notes)) }
                items(notes.take(30), key = { it.id }) { s -> NoteRow(vm.photos, s, works) }
            }
            item {
                HorizontalDivider(Modifier.padding(top = 20.dp))
                TextButton(onClick = { reviewing = true }, modifier = Modifier.padding(horizontal = 8.dp)) {
                    Text(stringResource(R.string.act_screen_reviews) + if (reviews.isNotEmpty()) " ${reviews.size}" else "")
                }
            }
        }
    }

    if (adding) {
        var t by rememberSaveable { mutableStateOf("") }
        AlertDialog(onDismissRequest = { adding = false }, title = { Text(stringResource(R.string.act_screen_add_work)) },
            text = { OutlinedTextField(t, { t = it.take(40) }, singleLine = true, label = { Text(stringResource(R.string.after_new_work_hint)) }) },
            confirmButton = { TextButton(enabled = t.isNotBlank(), onClick = { vm.addWork(t); adding = false }) { Text(stringResource(R.string.save)) } },
            dismissButton = { TextButton(onClick = { adding = false }) { Text(stringResource(R.string.cancel)) } })
    }
    if (reviewing) a?.let { act ->
        ReviewSheet(act, reviews, friendsOn, onDismiss = { reviewing = false },
            onAdd = { s, l, c, t, sh -> vm.addReview(s, l, c, t, sh) }, onDelete = { vm.deleteReview(it.id) })
    }
}

@Composable
private fun Section(title: String) {
    Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp).semantics { heading() })
}

@Composable
private fun WorkRow(w: Work, sec: Long, count: Int, onToggle: () -> Unit) {
    val ctx = LocalContext.current
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(w.title, style = MaterialTheme.typography.bodyLarge)
            val sub = Text.duration(ctx, sec) + (w.doneAt?.let { " · " + stringResource(R.string.act_screen_done_on, date(it)) } ?: "")
            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TextButton(onClick = onToggle) { Text(stringResource(if (w.doneAt == null) R.string.act_screen_done else R.string.act_screen_undone)) }
    }
}

@Composable
private fun NoteRow(photos: Photos, s: Session, works: List<Work>) {
    val ctx = LocalContext.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.Top) {
        s.photo?.let { Thumb(photos, it, Modifier.size(64.dp)) }
        Column(Modifier.weight(1f).padding(start = if (s.photo != null) 12.dp else 0.dp)) {
            val head = listOfNotNull(LocalDate.parse(s.localDate).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)), Text.duration(ctx, s.durationSec.toLong()),
                works.firstOrNull { it.id == s.workId }?.title).joinToString(" · ")
            Text(head, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            s.feel?.let { f -> FEEL_TEXT.getOrNull(f)?.let { Text(stringResource(it), style = MaterialTheme.typography.bodyMedium) } }
            s.note?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
        }
    }
}

@Composable
private fun PhotoCard(photos: Photos, s: Session, label: String, modifier: Modifier) {
    Column(modifier) {
        Thumb(photos, s.photo!!, Modifier.fillMaxWidth().aspectRatio(1f))
        Text("$label · " + LocalDate.parse(s.localDate).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)),
            style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun Thumb(photos: Photos, name: String, modifier: Modifier) {
    val bmp = remember(name) { runCatching { BitmapFactory.decodeFile(photos.file(name).path, BitmapFactory.Options().apply { inSampleSize = 2 }) }.getOrNull() }
    if (bmp != null) Image(bmp.asImageBitmap(), null, modifier.clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
}

private fun date(at: Long) = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).toLocalDate().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))

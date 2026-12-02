package app.sn62kr.grow.ui.plant

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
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
import app.sn62kr.grow.core.draw.PlantSpot
import app.sn62kr.grow.core.garden.Garden
import app.sn62kr.grow.core.garden.GardenState
import app.sn62kr.grow.core.garden.Species
import app.sn62kr.grow.core.model.Activity
import app.sn62kr.grow.core.pixel.Pix
import app.sn62kr.grow.core.pixel.Px
import app.sn62kr.grow.core.pixel.Stuff
import app.sn62kr.grow.core.pixel.Terrace
import app.sn62kr.grow.core.stats.Milestones
import app.sn62kr.grow.ui.ColorDot
import app.sn62kr.grow.ui.PixelImage
import app.sn62kr.grow.ui.Text
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/**
 * 도감(재설계 "보상" ②, D60 ①을 되살림): 모은 것은 그림, 다음 것은 점선과 남은 시간, 나머지는 물음표.
 * "다음에 무엇이 올지 보이지 않는다"를 고친다. 무작위 중복·화폐·상점은 없다.
 */
class CollectionViewModel(g: Graph) : ViewModel() {
    private val stay = SharingStarted.WhileSubscribed(5_000)
    val garden: StateFlow<GardenState?> = g.garden.stateIn(viewModelScope, stay, null)
    val activities: StateFlow<List<Activity>> = g.records.allActivities.stateIn(viewModelScope, stay, emptyList())
    val totals: StateFlow<Map<String, Long>> = g.records.activityTotalsAll.stateIn(viewModelScope, stay, emptyMap())
}

/** 바닥 한 칸 위에 그림 하나(가운데). 없는 칸은 회벽 바탕. */
private fun tile(s: Pix?, ghost: Boolean = false): Pix {
    val p = Pix(24, 24)
    for (y in 0 until 24) for (x in 0 until 24) p.set(x, y, if (s == null) Px.wallLo else if ((x / 12 + y / 12) % 2 == 0) Px.floorA else Px.floorB)
    if (s != null) { val g = if (ghost) Stuff.ghost(s) else s; p.blit(g, (24 - g.w) / 2, (24 - g.h) / 2 + 1) }
    return p
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CollectionScreen(vm: CollectionViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val gs by vm.garden.collectAsStateWithLifecycle()
    val acts by vm.activities.collectAsStateWithLifecycle()
    val totals by vm.totals.collectAsStateWithLifecycle()
    Scaffold(topBar = {
        TopAppBar(title = { Text(stringResource(R.string.col_title)) }, windowInsets = WindowInsets(0),
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } })
    }) { pad ->
        val g = gs ?: return@Scaffold
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(bottom = 32.dp)) {
            // 테라스 물건 18
            item {
                Header(stringResource(R.string.col_things, g.stillLife, Terrace.THINGS))
                FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), maxItemsInEachRow = 6) {
                    for (i in 0 until Terrace.THINGS) {
                        val have = i < g.stillLife; val next = i == g.stillLife
                        val desc = if (have) stringResource(R.string.col_have, i + 1) else if (next) stringResource(R.string.col_next, Text.duration(ctx, g.toNextStillLifeSec)) else "?"
                        Column(Modifier.width(48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(6.dp)), contentAlignment = Alignment.Center) {
                                PixelImage(remember(i, have, next) { tile(if (have || next) Terrace.thing(i) else null, ghost = next) }, desc, Modifier.fillMaxWidth())
                                if (!have && !next) Text("?", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                if (g.stillLife < Terrace.THINGS) Text(stringResource(R.string.col_next, Text.duration(ctx, g.toNextStillLifeSec)), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
                else Text(stringResource(R.string.col_things_all), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
            }
            // 화분 식물 넷: 다 키운 수, 지금 키우는 것, 아직 못 만난 것
            item {
                Header(stringResource(R.string.col_plants))
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Species.entries.forEach { sp ->
                        val grown = g.grown.count { it.species == sp }
                        val now = g.current.species == sp
                        val spot = when {
                            grown > 0 -> PlantSpot(sp, Garden.plantSeed(0, sp.ordinal), 1f)
                            now -> PlantSpot(sp, g.current.seed, g.current.growth)
                            else -> null
                        }
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            val name = stringResource(sp.label())
                            if (spot != null) PixelImage(remember(spot) { Terrace.plantAlone(spot) }, name, Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)))
                            else Box(Modifier.fillMaxWidth().aspectRatio(48f / 60f).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                                Text("?", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(if (spot != null) name else "?", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
                            Text(when { grown > 0 -> stringResource(R.string.col_grown_n, grown); now -> stringResource(R.string.col_growing); else -> "" },
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
            // 활동별 이정표: 닿은 것과 남은 것(아홉)
            val active = acts.filter { !it.archived }
            if (active.isNotEmpty()) item { Header(stringResource(R.string.col_milestones)) }
            active.forEach { a ->
                item(key = a.id) {
                    val t = totals[a.id] ?: 0L
                    val reached = Milestones.reached(t).toSet()
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ColorDot(a.colorIndex)
                            Text(a.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 8.dp).weight(1f))
                            Text("${reached.size}/${Milestones.HOURS.size}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Milestones.HOURS.forEach { h ->
                                val on = h in reached
                                Text(stringResource(R.string.act_screen_reached_h, h), style = MaterialTheme.typography.labelLarge,
                                    color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.clip(RoundedCornerShape(50)).background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(t: String) {
    Text(t, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 10.dp).semantics { heading() })
}

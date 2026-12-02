package app.sn62kr.grow.ui.look

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.sn62kr.grow.Graph
import app.sn62kr.grow.R
import app.sn62kr.grow.core.draw.Pose
import app.sn62kr.grow.core.pixel.Bottom
import app.sn62kr.grow.core.pixel.Chibi
import app.sn62kr.grow.core.pixel.Eyewear
import app.sn62kr.grow.core.pixel.Hair
import app.sn62kr.grow.core.pixel.Headwear
import app.sn62kr.grow.core.pixel.Look
import app.sn62kr.grow.core.pixel.Pix
import app.sn62kr.grow.core.pixel.Px
import app.sn62kr.grow.core.pixel.Top
import app.sn62kr.grow.ui.PixelImage
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** 내 캐릭터 꾸미기(D73). 전부 처음부터 무료 — 상점·화폐 없음(D57). 바꾸면 바로 저장된다. */
class LookViewModel(private val g: Graph) : ViewModel() {
    val look: StateFlow<Look> = g.settings.look.stateIn(viewModelScope, SharingStarted.Eagerly, Chibi.ME)
    fun set(l: Look) = viewModelScope.launch { g.settings.setLook(l) }

    /** 아무거나: 같은 버튼을 누를 때마다 다른 조합. */
    fun random() {
        val r = java.util.Random()
        fun <T> pick(xs: List<T>) = xs[r.nextInt(xs.size)]
        val n = Chibi.CLOTH.size
        set(Look(r.nextInt(Chibi.SKINS.size), pick(Hair.entries), r.nextInt(Chibi.HAIRS.size), pick(Headwear.entries), pick(Eyewear.entries),
            pick(Top.entries), r.nextInt(n), r.nextInt(n), r.nextInt(n), r.nextInt(n), pick(Bottom.entries), r.nextInt(n)))
    }
}

/** 캐릭터 한 명을 바닥 한 조각 위에. */
private fun stage(l: Look, pose: Pose? = null): Pix {
    val c = Chibi.draw(l, pose)
    val p = Pix(28, 40)
    for (y in 0 until p.h) for (x in 0 until p.w) p.set(x, y, if (((x / 14) + (y / 14)) % 2 == 0) Px.floorA else Px.floorB)
    p.blit(c, (p.w - c.w) / 2, p.h - 1 - c.h)
    return p
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LookScreen(vm: LookViewModel, onBack: () -> Unit) {
    val l by vm.look.collectAsStateWithLifecycle()
    Scaffold(topBar = {
        TopAppBar(title = { Text(stringResource(R.string.look_title)) }, windowInsets = WindowInsets(0),
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
            actions = { TextButton(onClick = vm::random) { Text(stringResource(R.string.look_random)) } })
    }) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(bottom = 32.dp)) {
            item {
                // 선 모습과 앉은 모습(책)을 나란히 크게
                Row(Modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    val desc = stringResource(R.string.look_preview)
                    PixelImage(remember(l) { stage(l) }, desc, Modifier.weight(1f).clip(RoundedCornerShape(8.dp)))
                    PixelImage(remember(l) { stage(l, Pose.BOOK) }, desc, Modifier.weight(1f).clip(RoundedCornerShape(8.dp)))
                }
            }
            item { Choices(R.string.look_hair, Hair.entries, l) { vm.set(l.copy(hair = it)) } }
            item { Swatches(R.string.look_hair_color, Chibi.HAIRS.map { it.first }, l.hairColor) { vm.set(l.copy(hairColor = it)) } }
            item { Swatches(R.string.look_skin, Chibi.SKINS.map { it.first }, l.skin) { vm.set(l.copy(skin = it)) } }
            item { PreviewRow(R.string.look_headwear, Headwear.entries.map { l.copy(headwear = it) }, Headwear.entries.indexOf(l.headwear)) { vm.set(it) } }
            item { Swatches(R.string.look_headwear_color, Chibi.CLOTH, l.wearColor) { vm.set(l.copy(wearColor = it)) } }
            item { PreviewRow(R.string.look_eyewear, Eyewear.entries.map { l.copy(eyewear = it) }, Eyewear.entries.indexOf(l.eyewear)) { vm.set(it) } }
            item { PreviewRow(R.string.look_top, Top.entries.map { l.copy(top = it) }, Top.entries.indexOf(l.top)) { vm.set(it) } }
            item { Swatches(R.string.look_shirt, Chibi.CLOTH, l.shirt) { vm.set(l.copy(shirt = it)) } }
            item { Swatches(R.string.look_accent, Chibi.CLOTH, l.accent) { vm.set(l.copy(accent = it)) } }
            item { PreviewRow(R.string.look_bottom, Bottom.entries.map { l.copy(bottom = it) }, Bottom.entries.indexOf(l.bottom)) { vm.set(it) } }
            item { Swatches(R.string.look_shorts, Chibi.CLOTH, l.shorts) { vm.set(l.copy(shorts = it)) } }
            item { Swatches(R.string.look_shoe, Chibi.CLOTH, l.shoe) { vm.set(l.copy(shoe = it)) } }
        }
    }
}

@Composable
private fun Choices(title: Int, hairs: List<Hair>, now: Look, onPick: (Hair) -> Unit) {
    // 머리 모양은 그 머리를 한 내 캐릭터로 고른다(이름보다 빨리 알아본다). 모자는 벗겨서 머리가 보이게
    val l = now.copy(headwear = Headwear.NONE)
    PreviewRow(title, hairs.map { l.copy(hair = it) }, hairs.indexOf(now.hair)) { onPick(it.hair) }
}

@Composable
private fun PreviewRow(title: Int, options: List<Look>, selected: Int, onPick: (Look) -> Unit) {
    Column(Modifier.padding(top = 12.dp)) {
        Text(stringResource(title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
        // 고른 것이 처음부터 보이게(뒤쪽 머리 모양을 고른 사람도)
        LazyRow(state = androidx.compose.foundation.lazy.rememberLazyListState(maxOf(0, selected - 2)),
            contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(options) { i, o ->
                val on = i == selected
                val label = stringResource(title) + " ${i + 1}"
                Box(Modifier.width(56.dp).clip(RoundedCornerShape(8.dp))
                    .border(if (on) 3.dp else 1.dp, if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                    .semantics { role = Role.RadioButton; this.selected = on; contentDescription = label }
                    .clickable { onPick(o) }) {
                    PixelImage(remember(o) { stage(o) }, label, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun Swatches(title: Int, colors: List<Int>, selected: Int, onPick: (Int) -> Unit) {
    Column(Modifier.padding(top = 12.dp)) {
        Text(stringResource(title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
        LazyRow(state = androidx.compose.foundation.lazy.rememberLazyListState(maxOf(0, selected - 3)),
            contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            itemsIndexed(colors) { i, c ->
                val on = i == selected
                val label = stringResource(title) + " ${i + 1}"
                Box(Modifier.size(40.dp).clip(CircleShape)
                    .border(if (on) 3.dp else 1.dp, if (on) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    .padding(if (on) 5.dp else 2.dp).clip(CircleShape).background(Color(c))
                    .semantics { role = Role.RadioButton; this.selected = on; contentDescription = label }
                    .clickable { onPick(i) })
            }
        }
    }
}

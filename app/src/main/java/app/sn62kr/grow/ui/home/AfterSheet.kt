package app.sn62kr.grow.ui.home

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.sn62kr.grow.R
import app.sn62kr.grow.core.model.Feel
import app.sn62kr.grow.core.model.Work
import app.sn62kr.grow.ui.Text
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** 끝낸 뒤 남길 것(재설계 "성장 기록"). */
data class AfterSession(val sessionId: String, val activityId: String, val activityName: String, val sec: Int)

/** 느낌 글자. getIdentifier를 쓰지 않는다 — 릴리스의 리소스 줄이기가 이름으로만 쓴 글을 지운다(M6). */
val FEEL_TEXT = intArrayOf(R.string.feel_fun, R.string.feel_calm, R.string.feel_hard_good, R.string.feel_proud)

/**
 * "어땠어요?" — 작품, 느낌, 한 줄, 사진 한 장. 전부 선택이고 건너뛰어도 기록은 이미 저장돼 있다.
 * 잘했는지를 묻지 않는다. 묻는 창은 이것 하나뿐이다(보고서: 끼어드는 점검 창을 싫어한다).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AfterSheet(
    after: AfterSession,
    works: Flow<List<Work>>,
    onSkip: () -> Unit,
    onSave: (workId: String?, newWork: String?, note: String, feel: Int?, photo: Uri?) -> Unit,
) {
    val ctx = LocalContext.current
    val list by remember(after.activityId) { works }.collectAsStateWithLifecycle(emptyList())
    val active = list.filter { it.doneAt == null }
    var workId by rememberSaveable { mutableStateOf<String?>(null) }
    var newWork by rememberSaveable { mutableStateOf<String?>(null) } // null = 새 작품 칸을 열지 않음
    var feel by rememberSaveable { mutableStateOf<Int?>(null) }
    var note by rememberSaveable { mutableStateOf("") }
    var photo by rememberSaveable { mutableStateOf<Uri?>(null) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { photo = it ?: photo }
    val preview = remember(photo) {
        photo?.let { u -> runCatching { ctx.contentResolver.openInputStream(u)?.use { android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = 8 }) } }.getOrNull() }
    }

    ModalBottomSheet(onDismissRequest = onSkip, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 16.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(stringResource(R.string.after_title, Text.with(ctx, after.activityName), Text.duration(ctx, after.sec.toLong())), style = MaterialTheme.typography.titleLarge)

            Text(stringResource(R.string.after_work), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                active.forEach { w -> FilterChip(workId == w.id, { workId = if (workId == w.id) null else w.id; newWork = null }, { Text(w.title) }) }
                FilterChip(newWork != null, { newWork = if (newWork == null) "" else null; workId = null }, { Text(stringResource(R.string.after_new_work)) })
            }
            newWork?.let { t ->
                OutlinedTextField(t, { newWork = it.take(40) }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(stringResource(R.string.after_new_work_hint)) })
            }

            Text(stringResource(R.string.after_feel), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Feel.ALL.forEach { f -> FilterChip(feel == f, { feel = if (feel == f) null else f }, { Text(stringResource(FEEL_TEXT[f])) }) }
            }

            OutlinedTextField(note, { note = it.take(60) }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text(stringResource(R.string.after_note)) })

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Text(stringResource(if (photo == null) R.string.after_photo else R.string.after_photo_change))
                }
                preview?.let {
                    Image(it.asImageBitmap(), null, Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                }
            }
            Text(stringResource(R.string.after_private), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onSkip) { Text(stringResource(R.string.after_skip)) }
                Button(onClick = { onSave(workId, newWork?.trim()?.ifEmpty { null }, note, feel, photo) }, modifier = Modifier.padding(start = 8.dp)) {
                    Text(stringResource(R.string.after_save))
                }
            }
        }
    }
}

/** 미리 보기·시험용: 작품이 없는 흐름. */
fun noWorks(): Flow<List<Work>> = flowOf(emptyList())

package app.sn62kr.grow.data

import app.sn62kr.grow.core.model.Activity
import app.sn62kr.grow.core.model.Feel
import app.sn62kr.grow.core.model.Work
import app.sn62kr.grow.core.model.Session
import app.sn62kr.grow.core.model.Source
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * 백업 파일(JSON 한 개, design.md 5절). S4에서 3,000건 어림 약 710KB.
 * format 글자는 앱 이름을 따른다(limonata-backup, 2026-12-01). 그 전 파일도 읽을 수 있게 옛 이름을 [Backup.FORMATS]에 남긴다.
 * 익명 키·친구는 M4b에서 넣는다(필드는 지금 없다. 모르는 필드는 읽을 때 무시한다).
 */
@Serializable
data class BackupSettings(
    val weekStart: Int = 0, val notify: Boolean = true, val gardenSeed: Long = 0L,
    /** 친구 기능의 기기 키·코드(켰을 때만). 폰을 바꿔도 친구가 이어진다. 옛 폰의 친구 기능은 같은 키라 함께 움직인다. */
    val friendKey: String? = null, val friendCode: String? = null,
    /** 내 캐릭터(D73, Look.encode()). 없으면 처음 캐릭터. */
    val look: String? = null,
)

@Serializable
data class BackupActivity(
    val id: String, val name: String, val colorIndex: Int, val iconKey: String,
    val sortOrder: Int, val archived: Boolean, val createdAt: Long,
    val firstTime: Boolean = false, // 형식 1에 더한 칸(없으면 false). 옛 파일도 그대로 읽힌다
)

@Serializable
data class BackupSession(
    val id: String, val activityId: String, val startUtc: Long, val durationSec: Int,
    val localDate: String, val source: String, val createdAt: Long, val updatedAt: Long,
    // 성장 기록(형식 1에 더한 칸, 없으면 비움)
    val workId: String? = null, val note: String? = null, val feel: Int? = null, val photo: String? = null,
)

@Serializable
data class BackupWork(val id: String, val activityId: String, val title: String, val createdAt: Long, val doneAt: Long? = null)

@Serializable
data class BackupReview(
    val id: String, val activityId: String, val stars: Int, val line: Int,
    val catalogId: String? = null, val title: String? = null, val shared: Boolean = true, val createdAt: Long,
)

@Serializable
data class BackupFile(
    val format: String,
    val version: Int,
    val exportedAt: Long,
    val activities: List<BackupActivity>,
    val sessions: List<BackupSession>,
    val settings: BackupSettings = BackupSettings(),
    val reviews: List<BackupReview> = emptyList(),
    val works: List<BackupWork> = emptyList(),
)

object Backup {
    const val FORMAT = "limonata-backup"
    val FORMATS = setOf(FORMAT, "grow-timer-backup") // 옛 이름(이름이 정해지기 전 판)의 파일도 읽는다
    /** 파일·폴더 이름은 언어와 상관없이 이 글자(한국어 폰에서도 limonata-날짜.json). */
    const val FILE_PREFIX = "limonata"
    const val VERSION = 1

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun encode(acts: List<Activity>, sessions: List<Session>, settings: BackupSettings, now: Long, reviews: List<Review> = emptyList(), works: List<Work> = emptyList()): String = json.encodeToString(
        BackupFile.serializer(),
        BackupFile(
            FORMAT, VERSION, now,
            acts.map { BackupActivity(it.id, it.name, it.colorIndex, it.iconKey, it.sortOrder, it.archived, it.createdAt, it.firstTime) },
            sessions.map { BackupSession(it.id, it.activityId, it.startUtc, it.durationSec, it.localDate, it.source.key, it.createdAt, it.updatedAt, it.workId, it.note, it.feel, it.photo) },
            settings,
            reviews.map { BackupReview(it.id, it.activityId, it.stars, it.line, it.catalogId, it.title, it.shared, it.createdAt) },
            works.map { BackupWork(it.id, it.activityId, it.title, it.createdAt, it.doneAt) },
        ),
    )

    sealed interface Read {
        data class Ok(val activities: List<Activity>, val sessions: List<Session>, val settings: BackupSettings, val reviews: List<Review> = emptyList(), val works: List<Work> = emptyList()) : Read
        /** "「이름」 백업 파일이 아니에요" */
        data object NotOurs : Read
        /** "더 새 버전에서 만든 백업이에요" */
        data object Newer : Read
        /** 읽을 수 없는 파일(잘렸거나 깨졌다) */
        data object Broken : Read
    }

    fun decode(text: String): Read {
        val f = try { json.decodeFromString(BackupFile.serializer(), text) } catch (e: Exception) {
            // format이 다른 JSON이면 "우리 파일이 아님", 아예 못 읽으면 "깨짐"
            return runCatching { json.parseToJsonElement(text) }.fold({ Read.NotOurs }, { Read.Broken })
        }
        if (f.format !in FORMATS) return Read.NotOurs
        if (f.version > VERSION) return Read.Newer
        val valid = f.sessions.filter { it.durationSec in 1..24 * 3600 && it.localDate.length == 10 }
        return Read.Ok(
            f.activities.map { Activity(it.id, it.name, it.colorIndex, it.iconKey, it.sortOrder, it.archived, it.createdAt, it.firstTime) },
            valid.map { Session(it.id, it.activityId, it.startUtc, it.durationSec, it.localDate, Source.of(it.source), it.createdAt, it.updatedAt,
                it.workId, it.note?.take(60), it.feel?.takeIf { f -> f in Feel.ALL }, it.photo?.takeIf { p -> Photos.SAFE.matches(p) }) },
            f.settings,
            f.reviews.filter { it.stars in 1..5 && it.line in 0 until PresetLines.COUNT }
                .map { Review(it.id, it.activityId, it.stars, it.line, it.catalogId, it.title, it.shared, it.createdAt) },
            f.works.map { Work(it.id, it.activityId, it.title.take(40), it.createdAt, it.doneAt) },
        )
    }
}

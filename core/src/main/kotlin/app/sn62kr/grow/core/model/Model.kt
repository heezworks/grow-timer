package app.sn62kr.grow.core.model

/** 활동(취미 하나). 색은 팔레트 번호, 아이콘은 정해진 목록의 키(design.md 5절). */
data class Activity(
    val id: String,
    val name: String,
    val colorIndex: Int,
    val iconKey: String,
    val sortOrder: Int,
    val archived: Boolean,
    val createdAt: Long,
    /** 이 앱을 쓰며 처음 시작한 활동인지(재설계 "야심의 숫자": 처음 해 본 사람이 4주 뒤에도 하는지). 사용자가 고른다. */
    val firstTime: Boolean = false,
)

enum class Source(val key: String) {
    TIMER("timer"), MANUAL("manual");

    companion object {
        fun of(key: String) = entries.firstOrNull { it.key == key } ?: MANUAL
    }
}

/**
 * 한 번 보낸 시간. [localDate]는 시작한 날의 현지 날짜(YYYY-MM-DD)를 박아 둔 것이다 —
 * 시간대를 옮겨도 과거 칸이 움직이지 않는다(design.md 2절, T6).
 */
data class Session(
    val id: String,
    val activityId: String,
    val startUtc: Long,
    val durationSec: Int,
    val localDate: String,
    val source: Source,
    val createdAt: Long,
    val updatedAt: Long,
    // 성장 기록(재설계 2026-12-02): 끝낼 때 남기는 것. 전부 선택이다
    val workId: String? = null,
    val note: String? = null,
    val feel: Int? = null,
    /** 앱 전용 폴더의 사진 파일 이름(폰 안에만, 서버로 가지 않는다). */
    val photo: String? = null,
)

/**
 * 작품: 한 활동 안에서 끝낼 수 있는 것(책 한 권, 곡 하나, 목도리 하나). 세션을 묶어 "이 목도리에 14시간"이 된다.
 * 실력 등급이 아니라 끝낸 것을 쌓는다(재설계 보고서 "성장 기록").
 */
data class Work(
    val id: String,
    val activityId: String,
    val title: String,
    val createdAt: Long,
    val doneAt: Long? = null,
)

/** 끝낼 때 "어땠어요?" — 잘했는지가 아니라 어땠는지. 낮아지는 점수가 아니다. */
object Feel {
    const val FUN = 0; const val CALM = 1; const val HARD_GOOD = 2; const val PROUD = 3
    val ALL = intArrayOf(FUN, CALM, HARD_GOOD, PROUD)
}

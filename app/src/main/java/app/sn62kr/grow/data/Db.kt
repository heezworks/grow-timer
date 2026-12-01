package app.sn62kr.grow.data

import androidx.room.AutoMigration
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import app.sn62kr.grow.core.model.Activity
import app.sn62kr.grow.core.model.Session
import app.sn62kr.grow.core.model.Source
import app.sn62kr.grow.core.model.Work
import kotlinx.coroutines.flow.Flow

// design.md 5절. id는 UUID 글자 — 백업 합치기가 INSERT … IGNORE 한 줄로 된다(S4).
// 스키마를 바꾸면 버전을 올리고 이전 규칙(자동 또는 손)을 쓴다 — 주인 폰에 실제 기록이 있다(M1 하루 사용).

@Entity(tableName = "activity")
data class ActivityEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorIndex: Int,
    val iconKey: String,
    val sortOrder: Int,
    val archived: Boolean,
    val createdAt: Long,
    @ColumnInfo(defaultValue = "0") val firstTime: Boolean = false,
) {
    fun toModel() = Activity(id, name, colorIndex, iconKey, sortOrder, archived, createdAt, firstTime)
}

fun Activity.toEntity() = ActivityEntity(id, name, colorIndex, iconKey, sortOrder, archived, createdAt, firstTime)

@Entity(tableName = "session", indices = [Index("localDate"), Index("activityId")])
data class SessionEntity(
    @PrimaryKey val id: String,
    val activityId: String,
    val startUtc: Long,
    val durationSec: Int,
    val localDate: String,
    val source: String,
    val createdAt: Long,
    val updatedAt: Long,
    val workId: String? = null,
    val note: String? = null,
    val feel: Int? = null,
    val photo: String? = null,
) {
    fun toModel() = Session(id, activityId, startUtc, durationSec, localDate, Source.of(source), createdAt, updatedAt, workId, note, feel, photo)
}

fun Session.toEntity() = SessionEntity(id, activityId, startUtc, durationSec, localDate, source.key, createdAt, updatedAt, workId, note, feel, photo)

@Dao
interface ActivityDao {
    @Query("SELECT * FROM activity ORDER BY archived, sortOrder, createdAt")
    fun observeAll(): Flow<List<ActivityEntity>>

    @Query("SELECT COUNT(*) FROM activity")
    suspend fun count(): Int

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM activity")
    suspend fun maxOrder(): Int

    @Query("SELECT * FROM activity WHERE id = :id")
    suspend fun get(id: String): ActivityEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(a: ActivityEntity): Long

    @Query("SELECT * FROM activity")
    suspend fun all(): List<ActivityEntity>

    @Query("DELETE FROM activity")
    suspend fun deleteAll()

    @Update
    suspend fun update(a: ActivityEntity)

    @Update
    suspend fun updateAll(a: List<ActivityEntity>)

    @Query("DELETE FROM activity WHERE id = :id")
    suspend fun delete(id: String)
}

/** 날짜별 합(초). */
data class DaySum(val localDate: String, val sec: Int)

/** 활동별 합(초). */
data class ActivitySum(val activityId: String, val sec: Long)

@Dao
interface SessionDao {
    /** 모든 날의 합. [activityId]가 null이면 전체. 3년 치라도 1,100줄 남짓이다. */
    @Query("SELECT localDate, SUM(durationSec) AS sec FROM session WHERE (:activityId IS NULL OR activityId = :activityId) GROUP BY localDate")
    fun observeDailySums(activityId: String?): Flow<List<DaySum>>

    /** 모든 세션, 시간 순. 폴라로이드가 그때까지 쌓인 시간을 센다. */
    @Query("SELECT * FROM session ORDER BY startUtc, createdAt")
    fun observeAllChrono(): Flow<List<SessionEntity>>

    @Query("SELECT COALESCE(SUM(durationSec), 0) FROM session")
    fun observeTotal(): Flow<Long>

    /** 기간 안의 활동별 합. 날짜는 YYYY-MM-DD 글자라 글자 비교가 곧 날짜 비교다. */
    @Query("SELECT activityId, SUM(durationSec) AS sec FROM session WHERE localDate BETWEEN :from AND :to GROUP BY activityId ORDER BY sec DESC")
    fun observeActivitySums(from: String, to: String): Flow<List<ActivitySum>>

    @Query("SELECT * FROM session WHERE localDate = :date ORDER BY startUtc DESC")
    fun observeDay(date: String): Flow<List<SessionEntity>>

    @Query("SELECT COALESCE(SUM(durationSec), 0) FROM session WHERE localDate = :date AND id != :exceptId")
    suspend fun daySum(date: String, exceptId: String = ""): Int

    @Query("SELECT COALESCE(SUM(durationSec), 0) FROM session WHERE activityId = :activityId")
    suspend fun activitySum(activityId: String): Long

    /** 같은 id가 있으면 건너뛴다(-1). 백업 합치기가 이것 하나로 된다(S4). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(s: SessionEntity): Long

    @Query("SELECT * FROM session ORDER BY startUtc")
    suspend fun all(): List<SessionEntity>

    @Query("DELETE FROM session")
    suspend fun deleteAll()

    @Update
    suspend fun update(s: SessionEntity)

    @Query("DELETE FROM session WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM session WHERE activityId = :activityId")
    suspend fun deleteForActivity(activityId: String)

    @Query("SELECT * FROM session WHERE activityId = :activityId ORDER BY startUtc DESC")
    fun observeForActivity(activityId: String): Flow<List<SessionEntity>>

    @Query("SELECT * FROM session WHERE id = :id")
    suspend fun byId(id: String): SessionEntity?

    @Query("UPDATE session SET workId = :workId, note = :note, feel = :feel, photo = :photo WHERE id = :id")
    suspend fun setExtras(id: String, workId: String?, note: String?, feel: Int?, photo: String?)

    @Query("UPDATE session SET workId = NULL WHERE workId = :workId")
    suspend fun unlinkWork(workId: String)

    @Query("SELECT photo FROM session WHERE photo IS NOT NULL")
    suspend fun allPhotos(): List<String>
}

@Entity(tableName = "work", indices = [Index("activityId")])
data class WorkEntity(
    @PrimaryKey val id: String,
    val activityId: String,
    val title: String,
    val createdAt: Long,
    val doneAt: Long? = null,
) {
    fun toModel() = Work(id, activityId, title, createdAt, doneAt)
}

fun Work.toEntity() = WorkEntity(id, activityId, title, createdAt, doneAt)

@Dao
interface WorkDao {
    @Query("SELECT * FROM work WHERE activityId = :activityId ORDER BY doneAt IS NOT NULL, COALESCE(doneAt, createdAt) DESC")
    fun observeFor(activityId: String): Flow<List<WorkEntity>>

    @Query("SELECT * FROM work")
    suspend fun all(): List<WorkEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(w: WorkEntity): Long

    @Update
    suspend fun update(w: WorkEntity)

    @Query("DELETE FROM work WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM work")
    suspend fun deleteAll()
}

/**
 * 고르기식 후기(D59): 별점 + 정해진 한 줄(번호) + 책은 Open Library의 작품 ID. 자유 글 칸은 없다.
 * [title]은 고른 책 제목을 이 폰에만 적어 둔 것(친구에게는 ID만 간다).
 */
@Entity(tableName = "review", indices = [Index("activityId")])
data class ReviewEntity(
    @PrimaryKey val id: String,
    val activityId: String,
    val kind: String,          // preset | catalog
    val stars: Int,
    val line: Int,
    val catalogId: String?,
    val title: String?,
    val shared: Boolean,
    val createdAt: Long,
)

@Dao
interface ReviewDao {
    @Query("SELECT * FROM review ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ReviewEntity>>

    @Query("SELECT * FROM review ORDER BY createdAt DESC")
    suspend fun all(): List<ReviewEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(r: ReviewEntity): Long

    @Query("DELETE FROM review WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM review")
    suspend fun deleteAll()
}

// 스키마 4(2026-12-02): 성장 기록 — 작품 표, 세션에 작품·한 줄·느낌·사진 칸(모두 비어도 된다).
// 스키마 3(2026-12-02): 활동에 "처음 해 봐요" 칸(기본 0). 칸을 더하는 것도 자동 이전이 된다.
// 스키마 2(2026-11-24): 후기 표를 더했다. 표를 더하는 것은 자동 이전이 된다 — 폰에 있는 기록을 지우지 않는다.
@Database(
    entities = [ActivityEntity::class, SessionEntity::class, ReviewEntity::class, WorkEntity::class], version = 4, exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4)],
)
abstract class GrowDb : RoomDatabase() {
    abstract fun activities(): ActivityDao
    abstract fun sessions(): SessionDao
    abstract fun reviews(): ReviewDao
    abstract fun works(): WorkDao
}

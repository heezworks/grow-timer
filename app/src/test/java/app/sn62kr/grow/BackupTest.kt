package app.sn62kr.grow

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.sn62kr.grow.data.Backup
import app.sn62kr.grow.data.BackupZip
import app.sn62kr.grow.data.Records
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import app.sn62kr.grow.data.Photos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneId

/** S4의 시험을 제품 코드로(plan M5 완료 기준). 화면 없이. */
@RunWith(AndroidJUnit4::class)
class BackupTest {
    private val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val zone = ZoneId.of("Asia/Seoul")
    private val today = LocalDate.of(2026, 11, 23)

    private fun filled(): Graph = testGraph(ctx).also { g ->
        runBlocking {
            g.settings.ensureGardenSeed(); g.settings.setWeekStart(1)
            val a = g.records.addActivity("기타", 0, "instrument", firstTime = true); val b = g.records.addActivity("독서", 1, "reading")
            g.reviews.add(b.id, 5, 8, "OL45883W", "The Little Prince", shared = true)
            var d = today.minusDays(400)
            var i = 0
            while (!d.isAfter(today)) { g.records.addManual(if (i % 3 == 0) a.id else b.id, d, 600 + (i % 7) * 300, zone, today); d = d.plusDays(2); i++ }
        }
    }

    @Test fun roundTripToEmptyPhone() = runBlocking {
        val src = filled()
        val text = src.exportBackup()
        val dst = testGraph(ctx)
        val r = Backup.decode(text) as Backup.Read.Ok
        val res = dst.importBackup(r)
        assertEquals(2, res.activitiesAdded); assertEquals(src.records.snapshot().second.size, res.sessionsAdded); assertEquals(0, res.skipped)
        assertEquals(src.records.daily().first(), dst.records.daily().first()) // 격자가 같다
        assertEquals(listOf(true, false), dst.records.allActivities.first().map { it.firstTime }) // "처음 해 봐요"도 온다(형식 1에 더한 칸)
        assertEquals(src.settings.gardenSeed.first(), dst.settings.gardenSeed.first()) // 빈 폰이면 정원도 같다
        assertEquals(1, dst.settings.weekStart.first()) // 설정도 온다(S4에서 빠졌던 것)
        assertTrue(dst.settings.isOnboarded.first())
        assertEquals(listOf("OL45883W"), dst.reviews.allOnce().map { it.catalogId }) // 후기도 온다
    }

    @Test fun importTwiceAddsNothing() = runBlocking {
        val src = filled(); val text = src.exportBackup()
        val r = Backup.decode(text) as Backup.Read.Ok
        val again = src.importBackup(r)
        assertEquals(0, again.activitiesAdded + again.sessionsAdded)
        assertEquals(r.activities.size + r.sessions.size, again.skipped)
    }

    @Test fun gardenSeedKeptWhenPhoneHasRecords() = runBlocking {
        val src = filled(); val text = src.exportBackup()
        val dst = filled() // 다른 정원 씨앗, 기록 있음
        val before = dst.settings.gardenSeed.first()
        dst.importBackup(Backup.decode(text) as Backup.Read.Ok)
        assertEquals(before, dst.settings.gardenSeed.first())
    }

    @Test fun rejects() {
        assertEquals(Backup.Read.NotOurs, Backup.decode("""{"format":"something-else","version":1,"exportedAt":0,"activities":[],"sessions":[]}"""))
        assertEquals(Backup.Read.NotOurs, Backup.decode("""{"hello":"world"}"""))
        assertEquals(Backup.Read.Newer, Backup.decode("""{"format":"grow-timer-backup","version":99,"exportedAt":0,"activities":[],"sessions":[]}"""))
        val good = runBlocking { filled().exportBackup() }
        assertEquals(Backup.Read.Broken, Backup.decode(good.substring(0, good.length / 2))) // 잘린 파일
        assertEquals(Backup.Read.Broken, Backup.decode("not json at all"))
    }

    @Test fun sizeIsSmall() = runBlocking {
        val text = filled().exportBackup() // 약 200건
        assertTrue("${text.length} bytes", text.length < 200 * 400)
    }

    @Test fun deleteAll() = runBlocking {
        val g = filled()
        g.records.deleteAll()
        assertEquals(0L, g.records.totalSec.first())
        assertTrue(g.records.allActivities.first().isEmpty())
    }
    /** 성장 기록(작품·한 줄·느낌·사진 이름)도 백업으로 오고, 사진은 ZIP에 묶여 온다. 이상한 이름은 받지 않는다. */
    @Test fun growthLogAndPhotosRoundTrip() = runBlocking {
        val src = testGraph(ctx, FakeClock())
        val a = src.records.addActivity("뜨개질", 1, "knitting")
        val w = src.records.addWork(a.id, "겨울 목도리")
        val s = (src.records.addManual(a.id, java.time.LocalDate.of(2026, 11, 20), 1800, java.time.ZoneId.of("Asia/Seoul"), java.time.LocalDate.of(2026, 12, 1)) as Records.AddResult.Added).session
        src.photos.dir.mkdirs(); src.photos.file("${s.id}.jpg").writeBytes(byteArrayOf(1, 2, 3))
        src.records.setExtras(s.id, w.id, "첫 줄 완성", 3, "${s.id}.jpg")
        val out = java.io.ByteArrayOutputStream(); src.writeBackup(out)
        assertTrue(BackupZip.isZip(out.toByteArray()))

        val dst = testGraph(ctx, FakeClock()) // 사진 폴더는 같은 앱 폴더라, 받기 전에 지워 둔다
        dst.photos.file("${s.id}.jpg").delete()
        val json = dst.readBackup(out.toByteArray())!!
        dst.importBackup(Backup.decode(json) as Backup.Read.Ok)
        val got = dst.records.sessionsOf(a.id).first().single()
        assertEquals(listOf("겨울 목도리"), dst.records.worksOf(a.id).first().map { it.title })
        assertEquals(Triple("첫 줄 완성", 3, "${s.id}.jpg"), Triple(got.note, got.feel, got.photo))
        assertEquals(listOf<Byte>(1, 2, 3), dst.photos.file("${s.id}.jpg").readBytes().toList())

        // 폴더 밖으로 쓰려는 이름은 버린다
        val evil = Backup.decode(json.replace("${s.id}.jpg", "../../evil.jpg")) as Backup.Read.Ok
        assertEquals(null, evil.sessions.single().photo)
    }

    @Test fun sweepRemovesOnlyOldOrphans() {
        val dir = java.io.File(ctx.cacheDir, "sweep-${System.nanoTime()}").apply { mkdirs() }
        val p = Photos(dir)
        val now = System.currentTimeMillis(); val day = 24 * 3600_000L
        fun f(n: String, age: Long) = java.io.File(dir, n).apply { writeText("x"); setLastModified(now - age) }
        val kept = f("a.jpg", 3 * day); val orphanOld = f("b.jpg", 3 * day); val orphanNew = f("c.jpg", 60_000)
        assertEquals(1, p.sweep(setOf("a.jpg"), now))
        assertTrue(kept.exists()); assertTrue(!orphanOld.exists()); assertTrue(orphanNew.exists()) // 방금 지운 세션은 되돌릴 수 있다
    }
}

class PresetLinesTest {
    @org.junit.Test fun linesMatchCount() = org.junit.Assert.assertEquals(app.sn62kr.grow.data.PresetLines.COUNT, app.sn62kr.grow.ui.review.LINES.size)
}

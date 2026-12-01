package app.sn62kr.grow

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.sn62kr.grow.data.GrowDb
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 스키마 1 → 2(후기 표를 더함): 주인 폰의 기록이 그대로 남는다. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    @get:Rule val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), GrowDb::class.java)

    @Test fun v1ToV2KeepsRecords() {
        helper.createDatabase("m.db", 1).use { db ->
            db.execSQL("INSERT INTO activity VALUES ('a','기타',0,'instrument',0,0,1)")
            db.execSQL("INSERT INTO session VALUES ('s','a',1,1800,'2026-11-23','timer',1,1)")
        }
        helper.runMigrationsAndValidate("m.db", 2, true).use { db ->
            db.query("SELECT COUNT(*), SUM(durationSec) FROM session").use { c -> c.moveToFirst(); assertEquals(1, c.getInt(0)); assertEquals(1800, c.getInt(1)) }
            db.execSQL("INSERT INTO review VALUES ('r','a','preset',5,1,NULL,NULL,1,2)")
        }
    }

    /** 2 → 3(활동에 "처음 해 봐요" 칸): 기록은 그대로, 새 칸은 0. */
    @Test fun v2ToV3AddsFirstTimeOff() {
        helper.createDatabase("m3.db", 2).use { db ->
            db.execSQL("INSERT INTO activity VALUES ('a','기타',0,'instrument',0,0,1)")
            db.execSQL("INSERT INTO session VALUES ('s','a',1,1800,'2026-11-23','timer',1,1)")
        }
        helper.runMigrationsAndValidate("m3.db", 3, true).use { db ->
            db.query("SELECT firstTime FROM activity WHERE id = 'a'").use { c -> c.moveToFirst(); assertEquals(0, c.getInt(0)) }
            db.query("SELECT COUNT(*) FROM session").use { c -> c.moveToFirst(); assertEquals(1, c.getInt(0)) }
        }
    }

    /** 3 → 4(성장 기록: 작품 표, 세션의 작품·한 줄·느낌·사진 칸): 기록은 그대로, 새 칸은 비어 있다. */
    @Test fun v3ToV4AddsGrowthLog() {
        helper.createDatabase("m4.db", 3).use { db ->
            db.execSQL("INSERT INTO activity VALUES ('a','기타',0,'instrument',0,0,1,1)")
            db.execSQL("INSERT INTO session VALUES ('s','a',1,1800,'2026-11-23','timer',1,1)")
        }
        helper.runMigrationsAndValidate("m4.db", 4, true).use { db ->
            db.query("SELECT workId, note, feel, photo FROM session WHERE id = 's'").use { c -> c.moveToFirst(); (0..3).forEach { assertEquals(true, c.isNull(it)) } }
            db.execSQL("INSERT INTO work VALUES ('w','a','첫 곡',1,NULL)")
        }
    }
}

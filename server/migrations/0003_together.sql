-- 함께하기(재설계 2026-12-02): 친구의 지금 상태, 정해진 응원, 익명 합계. 자유 글이 들어갈 칸은 여전히 없다(D59).

-- 지금 상태: {"s":"doing"|"done"|"idle","icon":"knitting","min":40,"at":ms}. 하루 쓰기 횟수를 센다.
ALTER TABLE device ADD COLUMN status TEXT;
ALTER TABLE device ADD COLUMN status_day TEXT;
ALTER TABLE device ADD COLUMN status_n INTEGER NOT NULL DEFAULT 0;

-- 응원: 친구 한 명에게 하루 한 번, 정해진 번호(0~5)만. 다시 보내면 바뀐다.
CREATE TABLE cheer (
  from_id TEXT NOT NULL,
  to_id TEXT NOT NULL,
  day TEXT NOT NULL,
  kind INTEGER NOT NULL,
  created_at INTEGER NOT NULL,
  PRIMARY KEY (from_id, to_id, day)
);
CREATE INDEX cheer_to ON cheer(to_id, day);

-- 익명 합계: 그날 쓴 활동 아이콘별로 몇 대인지. 기기 키 없음. 등록 한도와 같은 하루짜리 IP 해시로 횟수만 막는다.
CREATE TABLE tally (
  day TEXT NOT NULL,
  icon TEXT NOT NULL,
  n INTEGER NOT NULL,
  PRIMARY KEY (day, icon)
);
CREATE TABLE tally_ip (
  ip_hash TEXT NOT NULL,
  day TEXT NOT NULL,
  n INTEGER NOT NULL,
  PRIMARY KEY (ip_hash, day)
);

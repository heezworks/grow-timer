-- 익명 주간 신호에 예·아니오 칸(flags, 0~255)을 더한다(D63 고침, 2026-12-02).
-- 집계의 키가 바뀌므로 새 표에 쓴다. 기기 키는 여전히 없다.
-- flags: 1 = 처음 해 보는 활동이 있다, 2 = 친구 1명 이상, 4 = 지난주에 돌아보기를 열었다.
CREATE TABLE signal2 (
  install_week TEXT NOT NULL,
  week TEXT NOT NULL,
  days_active INTEGER NOT NULL,
  flags INTEGER NOT NULL,
  n INTEGER NOT NULL,
  PRIMARY KEY (install_week, week, days_active, flags)
);

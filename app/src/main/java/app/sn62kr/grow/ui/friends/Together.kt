package app.sn62kr.grow.ui.friends

import app.sn62kr.grow.R
import app.sn62kr.grow.ui.onboarding.Preset

/** 아이콘 키 → 이 폰의 언어로 쓴 활동 이름. 직접 만든 활동은 이름을 보내지 않으므로 "자기 시간"(D59). */
fun iconLabel(icon: String?): Int = Preset.entries.firstOrNull { it.key == icon }?.label ?: R.string.icon_any

/** 응원 여섯(서버의 번호와 같은 차례). getIdentifier를 쓰지 않는다(M6: 리소스 줄이기가 이름으로만 쓴 글을 지운다). */
val CHEER_TEXT = intArrayOf(R.string.cheer_0, R.string.cheer_1, R.string.cheer_2, R.string.cheer_3, R.string.cheer_4, R.string.cheer_5)

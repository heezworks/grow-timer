package app.sn62kr.grow.core.draw

import app.sn62kr.grow.core.garden.Species

/** "나"의 자세(D57). 지금(또는 그 세션의) 활동을 따른다. 픽셀 그림은 core/pixel(Chibi·Terrace)이 그린다. */
enum class Pose { REST, BOOK, GUITAR, SKETCH, KNIT;

    companion object {
        /** 활동의 아이콘 키(첫 실행 예시 키) → 자세. 모르는 키는 쉬는 자세. */
        fun of(iconKey: String?): Pose = when (iconKey) {
            "reading", "writing", "study", "language" -> BOOK
            "instrument" -> GUITAR
            "drawing", "photo" -> SKETCH
            "knitting" -> KNIT
            else -> REST
        }
    }
}

/** 화분 하나: 종, 씨앗, 자란 정도. */
data class PlantSpot(val species: Species, val seed: Long, val growth: Float)

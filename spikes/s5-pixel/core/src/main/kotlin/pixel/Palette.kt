package pixel

private fun c(hex: Long) = (0xFF000000 or hex).toInt()

/** 한 벌 28색(스파이크 값. 본작업에서 24색 안으로 줄인다). 낮과 저녁이 같은 자리(이름)를 쓴다 — 그림 코드는 하나다. */
class Palette(
    val sky0: Int, val sky1: Int, val sky2: Int, val sun: Int,
    val sea: Int, val seaHi: Int, val seaLo: Int,
    val white: Int, val wallLo: Int,
    val floor: Int, val floorLine: Int, val shadow: Int,
    val wood: Int, val woodLo: Int,
    val skin: Int, val skinLo: Int, val navy: Int,
    val lemon: Int, val lemonLo: Int,
    val terra: Int, val terraLo: Int,
    val leaf: Int, val leafLo: Int, val leafHi: Int,
    val pink: Int, val pinkLo: Int, val blue: Int, val soil: Int,
) {
    companion object {
        val DAY = Palette(
            sky0 = c(0x9FD0EE), sky1 = c(0xBFE0F3), sky2 = c(0xDDEFF8), sun = c(0xF6D353),
            sea = c(0x1F5FA8), seaHi = c(0x6FA6DA), seaLo = c(0x184C8A),
            white = c(0xFDFBF4), wallLo = c(0xE3DCCB),
            floor = c(0xE9D7BA), floorLine = c(0xD6C19E), shadow = c(0xC6B08B),
            wood = c(0x8D6746), woodLo = c(0x62452D),
            skin = c(0xD99C6F), skinLo = c(0xB97D55), navy = c(0x1B2B4A),
            lemon = c(0xF2C94C), lemonLo = c(0xD49F2A),
            terra = c(0xC9633B), terraLo = c(0x9E4829),
            leaf = c(0x6E8B46), leafLo = c(0x4C6431), leafHi = c(0xA9BC84),
            pink = c(0xDB4F97), pinkLo = c(0xA9306F), blue = c(0x2F6FB7), soil = c(0x5B4130),
        )
        val DUSK = Palette(
            sky0 = c(0x3B3F78), sky1 = c(0xB5628C), sky2 = c(0xF4A66B), sun = c(0xFFD98A),
            sea = c(0x243A72), seaHi = c(0xE89A7A), seaLo = c(0x1A2B58),
            white = c(0xE9D9D2), wallLo = c(0xBFA9AE),
            floor = c(0xC9A68E), floorLine = c(0xB08B78), shadow = c(0x8F6F66),
            wood = c(0x6E4B3A), woodLo = c(0x4A3028),
            skin = c(0xC2805F), skinLo = c(0x9C6249), navy = c(0x161F3D),
            lemon = c(0xE6B04A), lemonLo = c(0xB98230),
            terra = c(0xA94E36), terraLo = c(0x7C3728),
            leaf = c(0x4F6A45), leafLo = c(0x344934), leafHi = c(0x8AA07A),
            pink = c(0xC2437F), pinkLo = c(0x8A2B60), blue = c(0x2B4F92), soil = c(0x43302A),
        )
    }
}

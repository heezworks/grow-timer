package app.sn62kr.grow.data

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * 성장 기록의 사진(재설계 2026-12-02). 앱 전용 폴더(files/photos)에만 두고 서버로 보내지 않는다.
 * 고른 사진은 긴 변 1,280픽셀 JPEG로 줄여 복사한다(한 장 약 0.3~0.5MB).
 * 구글 자동 백업(앱당 25MB)에는 넣지 않는다 — 넘으면 기록 DB의 백업까지 멈춘다. 기기 간 옮기기와 내보내기 파일에는 들어간다.
 */
class Photos(val dir: File) {
    fun file(name: String) = File(dir, name)

    /** [uri]의 그림을 줄여 [id].jpg로 저장한다. 실패하면 null. 시스템 사진 선택기로 받으므로 권한이 필요 없다. */
    fun importFrom(resolver: ContentResolver, uri: Uri, id: String): String? = runCatching {
        dir.mkdirs()
        val bmp = decode(resolver, uri) ?: return null
        val name = "$id.jpg"
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 82, it) }
        bmp.recycle()
        name
    }.getOrNull()

    fun delete(name: String?) { if (name != null && SAFE.matches(name)) File(dir, name).delete() }

    /**
     * 어느 세션도 가리키지 않는 사진 파일을 지운다(세션을 지우거나, 사진을 바꾸거나, 가져오기에서 세션이 거절된 뒤 남은 것).
     * 세션을 지운 직후에는 "되돌리기"가 같은 파일을 다시 가리키므로 [graceMs]보다 오래된 파일만. 지운 수를 돌려준다.
     */
    fun sweep(keep: Set<String>, nowMs: Long, graceMs: Long = 24 * 3600_000L): Int {
        val files = dir.listFiles() ?: return 0
        return files.count { f -> f.isFile && f.name !in keep && nowMs - f.lastModified() > graceMs && f.delete() }
    }

    private fun decode(resolver: ContentResolver, uri: Uri): Bitmap? {
        if (Build.VERSION.SDK_INT >= 28) {
            // ImageDecoder는 사진의 회전(EXIF)을 맞춰 준다
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { d, info, _ ->
                val s = info.size; val k = maxOf(s.width, s.height).toFloat() / MAX
                if (k > 1f) d.setTargetSize((s.width / k).toInt(), (s.height / k).toInt())
                d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX) sample *= 2
        val raw = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) } ?: return null
        val k = maxOf(raw.width, raw.height).toFloat() / MAX
        return if (k > 1f) Bitmap.createScaledBitmap(raw, (raw.width / k).toInt(), (raw.height / k).toInt(), true).also { raw.recycle() } else raw
    }

    companion object {
        const val MAX = 1280
        /** 사진 파일 이름의 모양. 백업 파일에서 들어온 이름도 이것만 받는다(폴더 밖으로 쓰지 않게). */
        val SAFE = Regex("[A-Za-z0-9_-]{1,64}\\.jpg")
    }
}

/**
 * 내보내기 파일: 사진이 없으면 JSON 그대로, 있으면 ZIP(backup.json + photos/…).
 * 가져오기는 둘 다 받는다(파일 첫 두 바이트 "PK"로 가른다). 옛 .json 백업도 그대로 읽힌다.
 */
object BackupZip {
    const val JSON = "backup.json"
    private const val MAX_PHOTO = 8L * 1024 * 1024
    private const val MAX_TOTAL = 400L * 1024 * 1024

    fun isZip(head: ByteArray) = head.size >= 2 && head[0] == 'P'.code.toByte() && head[1] == 'K'.code.toByte()

    fun write(out: OutputStream, json: String, photos: Photos, names: List<String>) = ZipOutputStream(out).use { z ->
        z.putNextEntry(ZipEntry(JSON)); z.write(json.toByteArray()); z.closeEntry()
        for (n in names.distinct()) {
            val f = photos.file(n); if (!Photos.SAFE.matches(n) || !f.isFile) continue
            z.putNextEntry(ZipEntry("photos/$n")); f.inputStream().use { it.copyTo(z) }; z.closeEntry()
        }
    }

    /** JSON 글자를 돌려주고, 사진은 [photos] 폴더에 없는 것만 쓴다. 이상한 이름·너무 큰 파일은 건너뛴다. */
    fun read(input: InputStream, photos: Photos): String? {
        var json: String? = null; var total = 0L
        ZipInputStream(input).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                val name = e.name
                when {
                    name == JSON -> json = z.readBytes().decodeToString()
                    name.startsWith("photos/") && Photos.SAFE.matches(name.removePrefix("photos/")) -> {
                        val target = photos.file(name.removePrefix("photos/"))
                        val bytes = readLimited(z, MAX_PHOTO) ?: continue
                        total += bytes.size; if (total > MAX_TOTAL) break
                        if (!target.exists()) { photos.dir.mkdirs(); target.writeBytes(bytes) }
                    }
                }
            }
        }
        return json
    }

    private fun readLimited(z: ZipInputStream, max: Long): ByteArray? {
        val buf = java.io.ByteArrayOutputStream(); val chunk = ByteArray(16 * 1024); var n = 0L
        while (true) { val r = z.read(chunk); if (r < 0) break; n += r; if (n > max) return null; buf.write(chunk, 0, r) }
        return buf.toByteArray()
    }
}

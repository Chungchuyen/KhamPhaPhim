package com.phimhay.khampha.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Lớp lấy dữ liệu cho bản đầu.
 *
 * Nguồn dùng ngay (không cần khóa):
 * - KKPhim/PhimAPI: danh sách phim bộ/phim lẻ mới cập nhật, tìm kiếm, chi tiết.
 * - NguonC: danh sách phim mới cập nhật.
 *
 * Ứng dụng chỉ lấy thông tin phim và tín hiệu cập nhật. Ứng dụng KHÔNG đọc,
 * không lưu và không hiển thị bất kỳ liên kết xem phim nào từ các nguồn này.
 */
object NguonDuLieu {

    private const val KK = "https://phimapi.com"
    private const val NGUONC = "https://phim.nguonc.com/api"
    private const val CDN_ANH = "https://phimimg.com"

    data class KetQuaTai(
        val danhSachPhim: List<Phim>,
        val nguonLoi: List<String>
    )

    suspend fun taiTrangChu(): KetQuaTai = coroutineScope {
        val loi = mutableListOf<String>()

        val kkPhimBo = async { runCatching { layDanhSachKk("phim-bo") } }
        val kkPhimLe = async { runCatching { layDanhSachKk("phim-le") } }
        val nguonC = async { runCatching { layDanhSachNguonC() } }

        val tatCa = mutableListOf<Phim>()
        kkPhimBo.await().onSuccess { tatCa += it }.onFailure { loi += "KKPhim (phim bộ)" }
        kkPhimLe.await().onSuccess { tatCa += it }.onFailure { loi += "KKPhim (phim lẻ)" }
        nguonC.await().onSuccess { tatCa += it }.onFailure { loi += "NguonC" }

        KetQuaTai(gopPhim(tatCa), loi)
    }

    suspend fun timKiem(tuKhoa: String): List<Phim> = withContext(Dispatchers.IO) {
        val maHoa = URLEncoder.encode(tuKhoa.trim(), "UTF-8")
        val json = layJson("$KK/v1/api/tim-kiem?keyword=$maHoa&limit=30")
        val items = json.optJSONObject("data")?.optJSONArray("items") ?: JSONArray()
        gopPhim((0 until items.length()).mapNotNull { docPhimKk(items.optJSONObject(it)) })
    }

    /** Lấy mô tả tiếng Việt, diễn viên, đạo diễn. Bỏ qua hoàn toàn phần tập phim. */
    suspend fun layChiTiet(phim: Phim): Phim = withContext(Dispatchers.IO) {
        if (phim.duongDanKkphim.isBlank()) return@withContext phim
        runCatching {
            val json = layJson("$KK/phim/${phim.duongDanKkphim}")
            val m = json.optJSONObject("movie") ?: return@runCatching phim
            phim.copy(
                moTa = lamSachMoTa(m.optString("content")),
                dienVien = docDanhSachChu(m.optJSONArray("actor")),
                daoDien = docDanhSachChu(m.optJSONArray("director"))
                    .filter { it.isNotBlank() && !it.equals("Đang cập nhật", ignoreCase = true) },
                thoiLuong = m.optString("time").trim(),
                tongSoTap = m.optInt("episode_total", phim.tongSoTap),
                trangThai = when (m.optString("status")) {
                    "ongoing" -> "Đang chiếu"
                    "completed" -> "Đã hoàn thành"
                    else -> phim.trangThai
                },
                luotXemNguon = m.optInt("view", 0)
            )
        }.getOrDefault(phim)
    }

    // ---- KKPhim ----

    private suspend fun layDanhSachKk(loaiDanhSach: String): List<Phim> =
        withContext(Dispatchers.IO) {
            val url = "$KK/v1/api/danh-sach/$loaiDanhSach" +
                "?sort_field=modified.time&sort_type=desc&page=1&limit=36"
            val json = layJson(url)
            val items = json.optJSONObject("data")?.optJSONArray("items") ?: JSONArray()
            (0 until items.length()).mapNotNull { docPhimKk(items.optJSONObject(it)) }
        }

    private fun docPhimKk(o: JSONObject?): Phim? {
        if (o == null) return null
        val ten = o.optString("name").trim()
        if (ten.isBlank()) return null
        val tmdb = o.optJSONObject("tmdb")
        val imdb = o.optJSONObject("imdb")
        val tenGoc = o.optString("origin_name").trim()
        val nam = o.optInt("year", 0)
        val maTmdb = tmdb?.optString("id")?.takeIf { it.isNotBlank() && it != "null" }
        return Phim(
            khoa = khoaGop(maTmdb, tenGoc, ten, nam),
            tenTiengViet = ten,
            tenGoc = tenGoc,
            nam = nam,
            loai = if (o.optString("type") == "series") "Phim bộ" else "Phim lẻ",
            anhBia = duongDanAnh(o.optString("poster_url")),
            anhNen = duongDanAnh(o.optString("thumb_url")),
            tapHienTai = chuanHoaTap(o.optString("episode_current")),
            tongSoTap = 0,
            chatLuong = o.optString("quality").trim(),
            ngonNgu = chuanHoaNgonNgu(o.optString("lang")),
            theLoai = docTenDanhMuc(o.optJSONArray("category")),
            quocGia = docTenDanhMuc(o.optJSONArray("country")),
            diemTmdb = tmdb?.optDouble("vote_average", 0.0) ?: 0.0,
            luotChamTmdb = tmdb?.optInt("vote_count", 0) ?: 0,
            diemImdb = imdb?.optDouble("vote_average", 0.0) ?: 0.0,
            luotChamImdb = imdb?.optInt("vote_count", 0) ?: 0,
            nguon = setOf("KKPhim"),
            capNhatLuc = docThoiGian(o.optJSONObject("modified")?.optString("time")),
            duongDanKkphim = o.optString("slug").trim()
        )
    }

    // ---- NguonC ----

    private suspend fun layDanhSachNguonC(): List<Phim> = withContext(Dispatchers.IO) {
        val json = layJson("$NGUONC/films/phim-moi-cap-nhat?page=1")
        val items = json.optJSONArray("items") ?: JSONArray()
        (0 until items.length()).mapNotNull { i ->
            val o = items.optJSONObject(i) ?: return@mapNotNull null
            val ten = o.optString("name").trim()
            if (ten.isBlank()) return@mapNotNull null
            val tenGoc = o.optString("original_name").trim()
            val nam = o.optString("year").toIntOrNull() ?: o.optInt("year", 0)
            val maTmdb = o.optJSONObject("tmdb")?.optString("id")
                ?.takeIf { it.isNotBlank() && it != "null" }
            val tongTap = o.optInt("total_episodes", 0)
            Phim(
                khoa = khoaGop(maTmdb, tenGoc, ten, nam),
                tenTiengViet = ten,
                tenGoc = tenGoc,
                nam = nam,
                loai = if (tongTap > 1) "Phim bộ" else "Phim lẻ",
                anhBia = duongDanAnh(o.optString("poster_url")),
                anhNen = duongDanAnh(o.optString("thumb_url")),
                tapHienTai = chuanHoaTap(o.optString("current_episode")),
                tongSoTap = tongTap,
                chatLuong = o.optString("quality").trim(),
                ngonNgu = chuanHoaNgonNgu(o.optString("language")),
                theLoai = emptyList(),
                quocGia = emptyList(),
                diemTmdb = 0.0,
                luotChamTmdb = 0,
                diemImdb = 0.0,
                luotChamImdb = 0,
                nguon = setOf("NguonC"),
                capNhatLuc = docThoiGian(o.optString("modified")),
                duongDanKkphim = "",
                moTa = lamSachMoTa(o.optString("description"))
            )
        }
    }

    // ---- Gộp và chuẩn hoá ----

    private fun gopPhim(danhSach: List<Phim>): List<Phim> {
        val theoKhoa = LinkedHashMap<String, Phim>()
        for (phim in danhSach) {
            val cu = theoKhoa[phim.khoa]
            theoKhoa[phim.khoa] = if (cu == null) phim else gopHaiPhim(cu, phim)
        }
        return theoKhoa.values.toList()
    }

    private fun gopHaiPhim(a: Phim, b: Phim): Phim {
        val chinh = if (a.diemTmdb > 0 || a.theLoai.isNotEmpty()) a else b
        val phu = if (chinh === a) b else a
        return chinh.copy(
            nguon = a.nguon + b.nguon,
            capNhatLuc = maxOf(a.capNhatLuc, b.capNhatLuc),
            anhBia = chinh.anhBia.ifBlank { phu.anhBia },
            anhNen = chinh.anhNen.ifBlank { phu.anhNen },
            theLoai = chinh.theLoai.ifEmpty { phu.theLoai },
            quocGia = chinh.quocGia.ifEmpty { phu.quocGia },
            tongSoTap = maxOf(a.tongSoTap, b.tongSoTap),
            moTa = chinh.moTa.ifBlank { phu.moTa },
            duongDanKkphim = chinh.duongDanKkphim.ifBlank { phu.duongDanKkphim }
        )
    }

    private fun khoaGop(maTmdb: String?, tenGoc: String, tenViet: String, nam: Int): String {
        if (!maTmdb.isNullOrBlank()) return "tmdb-$maTmdb"
        val tenChuan = (tenGoc.ifBlank { tenViet }).lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "-").trim('-')
        return "ten-$tenChuan-$nam"
    }

    private fun duongDanAnh(duongDan: String): String {
        val s = duongDan.trim()
        return when {
            s.isBlank() -> ""
            s.startsWith("http") -> s
            else -> "$CDN_ANH/${s.trimStart('/')}"
        }
    }

    private fun chuanHoaTap(tap: String): String {
        val s = tap.trim()
        return when {
            s.isBlank() -> "Đang cập nhật"
            s.equals("Full", ignoreCase = true) -> "Trọn bộ"
            s.startsWith("Hoàn Tất", ignoreCase = true) ->
                s.replace("Hoàn Tất", "Hoàn tất", ignoreCase = true)
            else -> s
        }
    }

    private fun chuanHoaNgonNgu(ngonNgu: String): String =
        ngonNgu.replace("Vietsub", "Phụ đề Việt", ignoreCase = true)
            .replace("Thuyết Minh", "Thuyết minh", ignoreCase = true)
            .replace("Lồng Tiếng", "Lồng tiếng", ignoreCase = true)
            .trim()

    private fun docTenDanhMuc(mang: JSONArray?): List<String> {
        if (mang == null) return emptyList()
        return (0 until mang.length()).mapNotNull {
            mang.optJSONObject(it)?.optString("name")?.trim()?.takeIf { ten -> ten.isNotBlank() }
        }.map { ten ->
            // Một số tên thể loại ở nguồn bị rút gọn, chuẩn hoá lại cho dễ hiểu.
            when (ten) {
                "Khoa Học" -> "Khoa học viễn tưởng"
                "Viễn Tưởng" -> "Viễn tưởng"
                "Hành Động" -> "Hành động"
                "Tình Cảm" -> "Tình cảm"
                "Kinh Dị" -> "Kinh dị"
                "Hài Hước" -> "Hài hước"
                "Chính Kịch" -> "Chính kịch"
                "Tâm Lý" -> "Tâm lý"
                "Lịch Sử" -> "Lịch sử"
                "Bí Ẩn" -> "Bí ẩn"
                "Hình Sự" -> "Hình sự"
                else -> ten
            }
        }.distinct()
    }

    private fun docDanhSachChu(mang: JSONArray?): List<String> {
        if (mang == null) return emptyList()
        return (0 until mang.length()).mapNotNull {
            mang.optString(it).trim().takeIf { s -> s.isNotBlank() }
        }
    }

    private fun lamSachMoTa(moTa: String): String =
        moTa.replace(Regex("<[^>]*>"), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun docThoiGian(chuoi: String?): Long {
        if (chuoi.isNullOrBlank()) return 0L
        val cacDinhDang = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd HH:mm:ss"
        )
        for (dinhDang in cacDinhDang) {
            runCatching {
                val boDoc = SimpleDateFormat(dinhDang, Locale.US)
                boDoc.timeZone = TimeZone.getTimeZone("UTC")
                return boDoc.parse(chuoi)?.time ?: 0L
            }
        }
        return 0L
    }

    private fun layJson(duongDan: String): JSONObject {
        val ketNoi = URL(duongDan).openConnection() as HttpURLConnection
        ketNoi.connectTimeout = 12_000
        ketNoi.readTimeout = 15_000
        ketNoi.setRequestProperty("Accept", "application/json")
        ketNoi.setRequestProperty("User-Agent", "PhimHay/0.1 (Android; ung dung kham pha phim)")
        try {
            val ma = ketNoi.responseCode
            if (ma !in 200..299) error("Máy chủ trả mã $ma")
            val noiDung = ketNoi.inputStream.bufferedReader(Charsets.UTF_8).readText()
            return JSONObject(noiDung)
        } finally {
            ketNoi.disconnect()
        }
    }
}

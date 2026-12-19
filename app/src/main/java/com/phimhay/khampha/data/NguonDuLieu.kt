package com.phimhay.khampha.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Lớp lấy dữ liệu cho bản đầu.
 *
 * Nguồn dùng ngay (không cần khóa):
 * - KKPhim/PhimAPI: danh sách phim bộ/phim lẻ mới cập nhật, tìm kiếm, chi tiết.
 * - NguonC: danh sách phim mới cập nhật.
 * - Moveek: thứ hạng Top tuần (1-5) đọc từ trang chủ công khai.
 * - VieON: thứ hạng Top 10 và điểm khán giả đọc từ trang công khai của VieON.
 * - Galaxy Cinema: phim đang chiếu/sắp chiếu rạp, điểm và lượt chấm khán giả
 *   từ giao diện dữ liệu công khai mà chính trang galaxycine.vn dùng.
 * - Chophim/MotPhim: thứ hạng sôi nổi/thịnh hành từ trang chủ công khai.
 *
 * Moveek và VieON chỉ là tín hiệu quan tâm phụ: tải lỗi thì tự tắt êm,
 * trọng số của nguồn đó chia lại cho nguồn còn lại, ứng dụng vẫn chạy bình thường.
 *
 * Ứng dụng chỉ lấy thông tin phim và tín hiệu cập nhật. Ứng dụng KHÔNG đọc,
 * không lưu và không hiển thị bất kỳ liên kết xem phim nào từ các nguồn này.
 */
object NguonDuLieu {

    private const val KK = "https://phimapi.com"
    private const val NGUONC = "https://phim.nguonc.com/api"
    private const val CDN_ANH = "https://phimimg.com"
    private const val MOVEEK = "https://moveek.com"
    private const val VIEON_TOP = "https://vieon.vn/phim-hay/r/top-view/"
    private const val VIEON = "https://vieon.vn"
    private const val TMDB_API = "https://api.themoviedb.org/3"
    private const val MYMEMORY = "https://api.mymemory.translated.net/get"
    private const val GOOGLE_DICH = "https://translate.googleapis.com/translate_a/single"
    private const val KITSU = "https://kitsu.io/api/edge"
    private const val MOMO = "https://www.momo.vn"
    private const val CHOPHIM = "https://www.chophim.skin"
    private const val MOTPHIM = "https://motphim.beauty"
    private const val GALAXY = "https://www.galaxycine.vn/api/v2/mobile/movies"
    // Mã định danh công khai mà trang galaxycine.vn gửi kèm mọi lượt truy cập
    // của khách (nằm sẵn trong mã trang công khai, không phải khóa cá nhân).
    private const val GALAXY_MA_KHACH = "3da4eba4-94dd-4e74-bc25-38e89a01fe07"

    data class KetQuaTai(
        val danhSachPhim: List<Phim>,
        val nguonLoi: List<String>
    )

    suspend fun taiTrangChu(): KetQuaTai = coroutineScope {
        // Tải song song nhiều trang/danh mục để có nhiều phim hơn hẳn:
        // KKPhim phim bộ 3 trang + phim lẻ 3 trang + hoạt hình 1 trang +
        // chương trình truyền hình 1 trang (64 phim/trang, đã kiểm chứng
        // limit=64 và các danh mục hoat-hinh/tv-shows đều trả dữ liệu thật),
        // NguonC 3 trang. Trang nào lỗi thì bỏ qua êm, chỉ báo lỗi khi
        // toàn bộ một nguồn đều hỏng.
        val cacTrangKk = listOf(
            "phim-bo" to 1, "phim-bo" to 2, "phim-bo" to 3,
            "phim-le" to 1, "phim-le" to 2, "phim-le" to 3,
            "hoat-hinh" to 1, "tv-shows" to 1
        ).map { (loai, trang) -> async { runCatching { layDanhSachKk(loai, trang) } } }
        val cacTrangNguonC = (1..3).map { trang ->
            async { runCatching { layDanhSachNguonC(trang) } }
        }
        // Tín hiệu phụ: lỗi thì tắt êm, không báo lỗi cho người dùng.
        val moveek = async { runCatching { layTinHieuMoveek() } }
        val vieon = async { runCatching { layTinHieuVieon() } }
        val chophim = async { runCatching { layTinHieuChophim() } }
        val motphim = async { runCatching { layTinHieuMotphim() } }
        val galaxy = async { runCatching { layTinHieuGalaxy() } }

        val tatCa = mutableListOf<Phim>()
        var kkThanhCong = 0
        cacTrangKk.forEach { trang ->
            trang.await().onSuccess { tatCa += it; kkThanhCong++ }
        }
        var nguonCThanhCong = 0
        cacTrangNguonC.forEach { trang ->
            trang.await().onSuccess { tatCa += it; nguonCThanhCong++ }
        }
        val loi = mutableListOf<String>()
        if (kkThanhCong == 0) loi += "KKPhim"
        if (nguonCThanhCong == 0) loi += "NguonC"

        val tinHieuMoveek = moveek.await().getOrNull()
        val tinHieuVieon = vieon.await().getOrNull()
        val tinHieuChophim = chophim.await().getOrNull()
        val tinHieuMotphim = motphim.await().getOrNull()
        val tinHieuGalaxy = galaxy.await().getOrNull()
        // Phim trong bảng tín hiệu thường chưa nằm trong danh sách mới
        // cập nhật; tìm bổ sung theo tên để tín hiệu gắn được vào phim thật.
        // Gộp và gắn tín hiệu là việc tính toán, làm ngoài luồng giao diện.
        val danhSachDayDu = boSungPhimTuTinHieu(
            gopPhim(tatCa), tinHieuMoveek, tinHieuVieon, tinHieuChophim,
            tinHieuMotphim, tinHieuGalaxy
        )
        val danhSachGop = withContext(Dispatchers.Default) {
            ganTinHieuQuanTam(
                danhSachDayDu, tinHieuMoveek, tinHieuVieon, tinHieuChophim,
                tinHieuMotphim, tinHieuGalaxy
            )
        }
        KetQuaTai(danhSachGop, loi)
    }

    suspend fun timKiem(tuKhoa: String): List<Phim> = withContext(Dispatchers.IO) {
        val maHoa = URLEncoder.encode(tuKhoa.trim(), "UTF-8")
        val json = layJson("$KK/v1/api/tim-kiem?keyword=$maHoa&limit=50")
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

    // ---- Bình luận / nhận xét của người xem ----

    /**
     * Tải nhận xét người xem cho một phim từ các nguồn hợp lệ:
     * - VieON: bình luận tiếng Việt công khai trên trang phim VieON
     *   (không cần khóa; phim không có trên VieON thì bỏ qua êm).
     * - MoMo Cinema: 3 bình luận nổi bật của khán giả mua vé cho phim
     *   chiếu rạp, đọc từ trang phim công khai (không cần khóa).
     * - TMDB: nhận xét quốc tế qua API chính thức, chỉ khi người dùng
     *   đã nhập khóa TMDB miễn phí của chính họ trong ứng dụng.
     * Nhận xét tiếng Anh được dịch sang tiếng Việt bằng MyMemory
     * (không cần khóa, giới hạn ký tự mỗi ngày theo địa chỉ mạng);
     * dịch không được thì giữ bản gốc, không bịa bản dịch.
     */
    /**
     * Tải bình luận song song từ MoMo, VieON và TMDB. Nguồn nào xong trước
     * thì gọi [khiCapNhat] ngay để giao diện hiện dần, nguồn chậm không
     * chặn nguồn nhanh. Trả về kết quả cuối cùng khi mọi nguồn đã xong.
     */
    suspend fun layNhanXet(
        phim: Phim,
        khoaTmdb: String,
        khiCapNhat: (KetQuaNhanXet) -> Unit = {}
    ): KetQuaNhanXet = coroutineScope {
        val khoa = khoaTmdb.trim()
        val cacPhan = mutableMapOf<String, PhanNhanXet>()
        var soNguonXong = 0
        var soNguonLoi = 0
        val khoaDongBo = Any()

        fun tongHop(dangTaiThem: Boolean): KetQuaNhanXet {
            val danhSach = cacPhan.values.flatMap { it.danhSach }
                .distinctBy { it.khoa }
                .sortedByDescending { it.thoiGian }
            return KetQuaNhanXet(
                danhSach = danhSach,
                daCoKhoaTmdb = khoa.isNotBlank(),
                coLoiMang = soNguonXong > 0 && soNguonLoi >= soNguonXong && cacPhan.isEmpty(),
                tongTheoNguon = cacPhan.mapValues { it.value.tong },
                dangTaiThem = dangTaiThem
            )
        }

        // Kitsu chỉ có nhận xét anime; chỉ gọi khi phim có dấu hiệu anime
        // để không tốn thêm yêu cầu mạng cho phim thường.
        val laAnime = phim.loai == "Hoạt hình" ||
            phim.quocGia.any { it.contains("Nhật", ignoreCase = true) } ||
            phim.theLoai.any {
                it.contains("anime", ignoreCase = true) ||
                    it.contains("hoạt hình", ignoreCase = true)
            }
        val tongSoNguon = if (laAnime) 4 else 3

        suspend fun taiMotNguon(ten: String, tai: suspend () -> PhanNhanXet) {
            val ketQua = runCatching { tai() }
            synchronized(khoaDongBo) {
                soNguonXong++
                ketQua.onSuccess { cacPhan[ten] = it }
                    .onFailure { soNguonLoi++ }
                khiCapNhat(tongHop(dangTaiThem = soNguonXong < tongSoNguon))
            }
        }

        val cacViec = mutableListOf(
            launch { taiMotNguon("VieON") { layBinhLuanVieon(phim) } },
            launch { taiMotNguon("MoMo") { layBinhLuanMomo(phim) } },
            launch { taiMotNguon("TMDB") { layNhanXetTmdb(phim, khoa) } }
        )
        if (laAnime) {
            cacViec += launch { taiMotNguon("Kitsu") { layNhanXetKitsu(phim) } }
        }
        cacViec.joinAll()
        tongHop(dangTaiThem = false)
    }

    /** Một phần bình luận từ một nguồn kèm tổng số nguồn công bố. */
    private data class PhanNhanXet(
        val danhSach: List<NhanXet>,
        val tong: Int
    )

    /**
     * Kiểm chứng khóa TMDB của người dùng bằng một yêu cầu nhẹ tới TMDB.
     * Trả trạng thái tiếng Việt rõ ràng để giao diện hiện ngay sau khi lưu.
     */
    suspend fun kiemTraKhoaTmdb(khoaTmdb: String): KetQuaKiemTraKhoa =
        withContext(Dispatchers.IO) {
            val khoa = khoaTmdb.trim()
            if (khoa.isBlank()) {
                return@withContext KetQuaKiemTraKhoa(false, "Chưa nhập khóa TMDB.")
            }
            val maHoaKhoa = URLEncoder.encode(khoa, "UTF-8")
            val ketNoi = URL("$TMDB_API/configuration?api_key=$maHoaKhoa")
                .openConnection() as HttpURLConnection
            ketNoi.connectTimeout = 6_000
            ketNoi.readTimeout = 8_000
            ketNoi.setRequestProperty("Accept", "application/json")
            ketNoi.setRequestProperty(
                "User-Agent", "PhimHay/0.2 (Android; ung dung kham pha phim)"
            )
            try {
                when (val ma = ketNoi.responseCode) {
                    in 200..299 -> KetQuaKiemTraKhoa(
                        true, "Khóa hợp lệ, đã áp dụng. Mở một bộ phim để xem nhận xét TMDB."
                    )
                    401, 403 -> KetQuaKiemTraKhoa(
                        false,
                        "Khóa không đúng hoặc chưa áp dụng được. Hãy kiểm tra lại " +
                            "khóa API (API Key) trong trang cài đặt TMDB của bạn."
                    )
                    else -> KetQuaKiemTraKhoa(
                        false, "TMDB trả mã $ma, chưa kiểm chứng được khóa. Hãy thử lại sau."
                    )
                }
            } catch (e: Exception) {
                KetQuaKiemTraKhoa(
                    false,
                    "Chưa kiểm chứng được khóa vì lỗi mạng. Khóa đã được lưu, " +
                        "bạn bấm kiểm tra lại khi có mạng nhé."
                )
            } finally {
                ketNoi.disconnect()
            }
        }

    /**
     * Đọc bình luận công khai trên trang phim VieON.
     * Trang phim có dạng vieon.vn/<slug>.html và dữ liệu dựng sẵn trong
     * thẻ __NEXT_DATA__: Detail.GET_CONTENT (thông tin phim) và
     * Detail.GET_LIST_COMMENTS_SUCCESS (danh sách bình luận, mỗi mục có
     * userName, message, createdAt dạng "HH:mm dd/MM/yyyy", pin).
     * Đã kiểm chứng thật ngày 19/12/2026 với phim "Cộng Sự Hoàn Hảo - Phần 2":
     * trả 7 bình luận, gồm bình luận ghim của Admin VieON (được loại ra vì
     * đó là thông báo của nhà phát hành, không phải nhận xét người xem).
     * Chỉ nhận khi tên phim trên trang khớp chắc chắn với phim đang xem.
     */
    private suspend fun layBinhLuanVieon(phim: Phim): PhanNhanXet =
        withContext(Dispatchers.IO) {
            val cacSlug = listOf(
                slugTuTen(phim.tenTiengViet),
                slugTuTen(phim.tenTiengViet.replace(Regex("\\(.*?\\)"), "")),
                slugTuTen(
                    phim.tenTiengViet.replace(Regex("(?i)\\s*-?\\s*phần\\s*\\d+"), "")
                ),
                slugTuTen(phim.tenGoc)
            ).filter { it.isNotBlank() }.distinct()
            for (slug in cacSlug) {
                val html = runCatching { layVanBan("$VIEON/$slug.html") }.getOrNull()
                    ?: continue
                val mau = Regex(
                    "<script id=\"__NEXT_DATA__\"[^>]*>(.*?)</script>",
                    RegexOption.DOT_MATCHES_ALL
                )
                val chuoiJson = mau.find(html)?.groupValues?.get(1) ?: continue
                val chiTiet = runCatching {
                    JSONObject(chuoiJson)
                        .optJSONObject("props")
                        ?.optJSONObject("initialState")
                        ?.optJSONObject("Detail")
                }.getOrNull() ?: continue
                val noiDung = chiTiet.optJSONObject("GET_CONTENT") ?: continue
                val tenTrenTrang = noiDung.optString("title").trim()
                val tenQuocTe = noiDung.optString("knownAs").trim()
                val khopTen = tenKhopNhau(phim.tenTiengViet, tenTrenTrang) ||
                    (tenQuocTe.isNotBlank() && phim.tenGoc.isNotBlank() &&
                        chuanHoaTen(tenQuocTe) == chuanHoaTen(phim.tenGoc))
                if (!khopTen) continue

                val cacBinhLuan = chiTiet.optJSONObject("GET_LIST_COMMENTS_SUCCESS")
                    ?: return@withContext PhanNhanXet(emptyList(), 0)
                val ketQua = mutableListOf<NhanXet>()
                var tongCongBo = 0
                val cacKhoa = cacBinhLuan.keys()
                while (cacKhoa.hasNext()) {
                    val nhom = cacBinhLuan.optJSONObject(cacKhoa.next()) ?: continue
                    // VieON công bố tổng số bình luận trong metadata.total
                    // (kiểm chứng thật: total=7 nhưng trang chỉ nhúng sẵn
                    // một phần), giữ lại để hiện tổng cho người dùng.
                    tongCongBo = maxOf(
                        tongCongBo,
                        nhom.optJSONObject("metadata")?.optInt("total", 0) ?: 0
                    )
                    val items = nhom.optJSONArray("items") ?: continue
                    for (i in 0 until items.length()) {
                        val o = items.optJSONObject(i) ?: continue
                        val ten = o.optString("userName").trim()
                        val noiDungBinhLuan = lamSachMoTa(o.optString("message"))
                        if (noiDungBinhLuan.isBlank()) continue
                        // Bỏ thông báo ghim của nhà phát hành.
                        if (ten.equals("Admin VieON", ignoreCase = true)) continue
                        ketQua += NhanXet(
                            khoa = "vieon-" + o.optString("id").ifBlank {
                                "${ten.hashCode()}-${noiDungBinhLuan.hashCode()}"
                            },
                            tenNguoiNhanXet = ten.ifBlank { "Người xem VieON" },
                            nguon = "VieON",
                            noiDungGoc = noiDungBinhLuan,
                            thoiGian = docThoiGianVieon(o.optString("createdAt"))
                        )
                    }
                }
                return@withContext PhanNhanXet(
                    ketQua.distinctBy { it.khoa },
                    maxOf(tongCongBo, ketQua.size)
                )
            }
            PhanNhanXet(emptyList(), 0)
        }


    // Danh mục trang phim MoMo Cinema đọc từ sitemap công khai, đệm trong phiên.
    private var danhMucMomo: Map<String, String>? = null

    /**
     * Bình luận nổi bật của khán giả mua vé trên MoMo Cinema.
     * Trang phim dạng momo.vn/cinema/<slug>-<id>, dữ liệu dựng sẵn trong
     * __NEXT_DATA__ tại props.pageProps.FilmData.Data.TopComments (desc,
     * creatorName, point thang 10, paid = đã mua vé, createdTime).
     * Đã kiểm chứng thật 19/12/2026 với phim "Ai Thương Ai Mến": 3 bình
     * luận kèm điểm 10/10, 8/10. Khớp phim qua sitemap công khai
     * sitemap-cinema-1.1.xml theo slug tên tiếng Việt, rồi đối chiếu lại
     * tiêu đề trên trang trước khi nhận bình luận.
     */
    private suspend fun layBinhLuanMomo(phim: Phim): PhanNhanXet =
        withContext(Dispatchers.IO) {
            val slug = slugTuTen(phim.tenTiengViet)
            if (slug.isBlank()) return@withContext PhanNhanXet(emptyList(), 0)
            val danhMuc = danhMucMomo ?: run {
                val xml = layVanBan("$MOMO/sitemap-cinema-1.1.xml")
                val mau = Regex("https://www\\.momo\\.vn/cinema/([a-z0-9-]+)-(\\d+)")
                val banDo = mau.findAll(xml).associate { khop ->
                    khop.groupValues[1] to khop.value
                }
                danhMucMomo = banDo
                banDo
            }
            val duongDan = danhMuc[slug] ?: return@withContext PhanNhanXet(emptyList(), 0)
            val html = layVanBan(duongDan)
            val mau = Regex(
                "<script id=\"__NEXT_DATA__\"[^>]*>(.*?)</script>",
                RegexOption.DOT_MATCHES_ALL
            )
            val chuoiJson = mau.find(html)?.groupValues?.get(1)
                ?: return@withContext PhanNhanXet(emptyList(), 0)
            val duLieuPhim = runCatching {
                JSONObject(chuoiJson)
                    .optJSONObject("props")
                    ?.optJSONObject("pageProps")
                    ?.optJSONObject("FilmData")
                    ?.optJSONObject("Data")
            }.getOrNull() ?: return@withContext PhanNhanXet(emptyList(), 0)
            if (!tenKhopNhau(phim.tenTiengViet, duLieuPhim.optString("Title"))) {
                return@withContext PhanNhanXet(emptyList(), 0)
            }
            // MoMo chỉ nhúng sẵn nhóm bình luận nổi bật (TopComments);
            // lấy toàn bộ nhóm này, không cắt bớt.
            val top = duLieuPhim.optJSONArray("TopComments") ?: JSONArray()
            val danhSach = (0 until top.length()).mapNotNull { i ->
                val o = top.optJSONObject(i) ?: return@mapNotNull null
                val noiDung = lamSachMoTa(o.optString("desc"))
                if (noiDung.isBlank()) return@mapNotNull null
                NhanXet(
                    khoa = "momo-" + o.optLong("postId", noiDung.hashCode().toLong()),
                    tenNguoiNhanXet = o.optString("creatorName").trim()
                        .ifBlank { "Khán giả MoMo" } +
                        if (o.optBoolean("paid", false)) " (đã mua vé)" else "",
                    nguon = "MoMo",
                    noiDungGoc = noiDung,
                    diemSao = o.optDouble("point", 0.0),
                    thoiGian = docThoiGianMomo(o.optString("createdTime"))
                )
            }
            PhanNhanXet(danhSach, danhSach.size)
        }

    /** Thời gian bình luận MoMo có dạng "yyyy-MM-dd HH:mm:ss" giờ Việt Nam. */
    private fun docThoiGianMomo(chuoi: String?): Long {
        if (chuoi.isNullOrBlank()) return 0L
        return runCatching {
            val boDoc = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale("vi", "VN"))
            boDoc.timeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
            boDoc.parse(chuoi.trim())?.time ?: 0L
        }.getOrDefault(0L)
    }

    /**
     * Nhận xét quốc tế từ TMDB qua API chính thức.
     * TMDB bắt buộc khóa API (kiểm chứng: không khóa trả mã 401), nên chỉ
     * gọi khi người dùng đã nhập khóa miễn phí của chính họ. Không dùng
     * khóa chia sẻ/lậu, không cào trang web TMDB (điều khoản của họ cấm).
     */
    private suspend fun layNhanXetTmdb(phim: Phim, khoaTmdb: String): PhanNhanXet =
        coroutineScope {
            if (khoaTmdb.isBlank() || phim.maTmdb.isBlank()) {
                return@coroutineScope PhanNhanXet(emptyList(), 0)
            }
            val loai = when (phim.loaiTmdb) {
                "movie", "tv" -> phim.loaiTmdb
                else -> if (phim.loai == "Phim bộ") "tv" else "movie"
            }
            val maHoaKhoa = URLEncoder.encode(khoaTmdb, "UTF-8")
            // Lấy 3 trang đầu song song (mỗi trang tối đa 20 nhận xét),
            // giữ tối đa 40 nhận xét mới nhất để danh sách đủ dài mà vẫn nhẹ.
            val cacTrang = (1..3).map { trang ->
                async(Dispatchers.IO) {
                    runCatching {
                        layJson(
                            "$TMDB_API/$loai/${phim.maTmdb}/reviews" +
                                "?api_key=$maHoaKhoa&language=en-US&page=$trang",
                            thoiGianChoKetNoi = 6_000, thoiGianChoDoc = 8_000
                        )
                    }.getOrNull()
                }
            }.map { it.await() }
            var tongCongBo = 0
            val tho = mutableListOf<NhanXet>()
            for (json in cacTrang) {
                if (json == null) continue
                tongCongBo = maxOf(tongCongBo, json.optInt("total_results", 0))
                val results = json.optJSONArray("results") ?: JSONArray()
                for (i in 0 until results.length()) {
                    val o = results.optJSONObject(i) ?: continue
                    val noiDung = lamSachMoTa(o.optString("content"))
                    if (noiDung.isBlank()) continue
                    tho += NhanXet(
                        khoa = "tmdb-" + o.optString("id")
                            .ifBlank { noiDung.hashCode().toString() },
                        tenNguoiNhanXet = o.optString("author").trim()
                            .ifBlank { "Người xem quốc tế" },
                        nguon = "TMDB",
                        noiDungGoc = noiDung,
                        diemSao = o.optJSONObject("author_details")
                            ?.optDouble("rating", 0.0) ?: 0.0,
                        thoiGian = docThoiGian(o.optString("created_at"))
                    )
                }
            }
            val daLoc = tho.distinctBy { it.khoa }
                .sortedByDescending { it.thoiGian }
                .take(40)
            // Không dịch ở đây để bình luận hiện nhanh; giao diện dịch
            // theo nhu cầu từng bình luận sắp hiển thị (kể cả khi bấm
            // "Xem thêm bình luận") qua dichNhanXet().
            PhanNhanXet(daLoc, maxOf(tongCongBo, daLoc.size))
        }

    // Bộ đệm bản dịch trong phiên dùng, tránh dịch lại cùng một đoạn.
    private val boDemBanDich = mutableMapOf<String, String>()

    /**
     * Dịch một nhận xét quốc tế sang tiếng Việt theo nhu cầu hiển thị.
     * Thử lần lượt Google Dịch (giao diện công khai không cần khóa, đoạn
     * dài tới ~1.200 ký tự) rồi MyMemory làm dự phòng. Trước đây chỉ dùng
     * MyMemory ẩn danh: hạn mức 5.000 ký tự/ngày theo địa chỉ mạng nên
     * dịch vài nhận xét dài là hết hạn mức (kiểm chứng thực tế trả mã 429
     * "YOU USED ALL AVAILABLE FREE TRANSLATIONS FOR TODAY"), khiến nhiều
     * bình luận hiện nguyên tiếng Anh. Nay dịch đủ mọi bình luận hiển thị,
     * không cắt cụt nội dung, có thử lại một lần cho mỗi dịch vụ.
     * Trả null khi cả hai dịch vụ đều không dịch được.
     */
    suspend fun dichNhanXet(noiDungGoc: String): String? = withContext(Dispatchers.IO) {
        val sach = noiDungGoc.replace(Regex("\\s+"), " ").trim()
        if (sach.isBlank()) return@withContext null
        synchronized(boDemBanDich) { boDemBanDich[sach.hashCode().toString()] }
            ?.let { return@withContext it }
        // Giới hạn 6.000 ký tự để một nhận xét quá dài không ngốn mạng;
        // phần hiển thị rút gọn vẫn nằm trong giới hạn này.
        val vanBan = sach.take(6_000)
        val ketQua = dichBangGoogle(vanBan) ?: dichBangMyMemory(vanBan)
        if (!ketQua.isNullOrBlank()) {
            synchronized(boDemBanDich) {
                if (boDemBanDich.size > 200) boDemBanDich.clear()
                boDemBanDich[sach.hashCode().toString()] = ketQua
            }
        }
        ketQua
    }

    /** Dịch bằng Google Dịch, các đoạn dịch song song, thử lại một lần. */
    private suspend fun dichBangGoogle(vanBan: String): String? = coroutineScope {
        val cacDoan = catDoanDeDich(vanBan, 1_100)
        if (cacDoan.isEmpty()) return@coroutineScope null
        val cacBanDich = cacDoan.map { doan ->
            async(Dispatchers.IO) {
                var ketQua: String? = null
                repeat(2) {
                    if (ketQua == null) {
                        ketQua = runCatching {
                            val maHoa = URLEncoder.encode(doan, "UTF-8")
                            val chuoi = layVanBan(
                                "$GOOGLE_DICH?client=gtx&sl=en&tl=vi&dt=t&q=$maHoa",
                                thoiGianChoKetNoi = 5_000, thoiGianChoDoc = 7_000
                            )
                            val mang = JSONArray(chuoi).optJSONArray(0)
                                ?: error("Cấu trúc bản dịch Google đã thay đổi")
                            buildString {
                                for (i in 0 until mang.length()) {
                                    append(mang.optJSONArray(i)?.optString(0) ?: "")
                                }
                            }.trim().takeIf { it.isNotBlank() }
                        }.getOrNull()
                    }
                }
                ketQua
            }
        }.map { it.await() }
        if (cacBanDich.any { it.isNullOrBlank() }) null
        else cacBanDich.joinToString(" ").trim().takeIf { it.isNotBlank() }
    }

    /** Dịch dự phòng bằng MyMemory, đoạn ngắn dưới giới hạn 500 byte. */
    private fun dichBangMyMemory(vanBan: String): String? {
        val cacDoan = catDoanDeDich(vanBan, 320)
        if (cacDoan.isEmpty()) return null
        val cacBanDich = mutableListOf<String>()
        for (doan in cacDoan) {
            var banDich: String? = null
            repeat(2) {
                if (banDich == null) {
                    banDich = runCatching {
                        val maHoa = URLEncoder.encode(doan, "UTF-8")
                        val json = layJson(
                            "$MYMEMORY?q=$maHoa&langpair=en%7Cvi",
                            thoiGianChoKetNoi = 5_000, thoiGianChoDoc = 7_000
                        )
                        val trangThai = json.optInt("responseStatus", 0)
                        val ketQua = json.optJSONObject("responseData")
                            ?.optString("translatedText")?.trim().orEmpty()
                        if (trangThai != 200 || ketQua.isBlank() ||
                            ketQua.contains("MYMEMORY WARNING", ignoreCase = true) ||
                            ketQua.contains("QUERY LENGTH LIMIT", ignoreCase = true)
                        ) null else ketQua
                    }.getOrNull()
                }
            }
            cacBanDich += banDich ?: return null
        }
        return cacBanDich.joinToString(" ").trim().takeIf { it.isNotBlank() }
    }

    /** Cắt văn bản thành đoạn không quá [gioiHan] ký tự, ưu tiên cuối câu. */
    private fun catDoanDeDich(vanBan: String, gioiHan: Int): List<String> {
        val sach = vanBan.replace(Regex("\\s+"), " ").trim()
        if (sach.isBlank()) return emptyList()
        if (sach.length <= gioiHan) return listOf(sach)
        val ketQua = mutableListOf<String>()
        var conLai = sach
        while (conLai.length > gioiHan) {
            val cuaSo = conLai.take(gioiHan)
            var diemCat = cuaSo.lastIndexOfAny(charArrayOf('.', '!', '?'))
            if (diemCat < gioiHan / 2) diemCat = cuaSo.lastIndexOf(' ')
            if (diemCat <= 0) diemCat = gioiHan - 1
            ketQua += conLai.take(diemCat + 1).trim()
            conLai = conLai.drop(diemCat + 1).trim()
        }
        if (conLai.isNotBlank()) ketQua += conLai
        return ketQua.filter { it.isNotBlank() }
    }

    /**
     * Nhận xét anime từ Kitsu qua giao diện dữ liệu công khai không cần
     * khóa (kiểm chứng thật 19/12/2026: tìm "One Piece" ra đúng phim,
     * /anime/12/reviews trả nhận xét kèm meta.count tổng số).
     * Chỉ nhận khi tên khớp chắc chắn; bỏ nhận xét chứa tiết lộ nội dung.
     * Nhận xét tiếng Anh được giao diện dịch theo nhu cầu như TMDB.
     */
    private suspend fun layNhanXetKitsu(phim: Phim): PhanNhanXet =
        withContext(Dispatchers.IO) {
            val tuKhoa = phim.tenGoc.ifBlank { phim.tenTiengViet }
            if (tuKhoa.isBlank()) return@withContext PhanNhanXet(emptyList(), 0)
            val maHoa = URLEncoder.encode(tuKhoa, "UTF-8")
            val timKiem = layJson(
                "$KITSU/anime?filter[text]=$maHoa&page[limit]=5" +
                    "&fields[anime]=canonicalTitle,titles,startDate",
                thoiGianChoKetNoi = 5_000, thoiGianChoDoc = 7_000
            )
            val cacPhim = timKiem.optJSONArray("data") ?: JSONArray()
            var maKitsu = ""
            for (i in 0 until cacPhim.length()) {
                val o = cacPhim.optJSONObject(i) ?: continue
                val thuocTinh = o.optJSONObject("attributes") ?: continue
                val cacTen = mutableListOf(thuocTinh.optString("canonicalTitle"))
                thuocTinh.optJSONObject("titles")?.let { titles ->
                    val cacKhoa = titles.keys()
                    while (cacKhoa.hasNext()) {
                        cacTen += titles.optString(cacKhoa.next())
                    }
                }
                val khopTen = cacTen.any { ten ->
                    ten.isNotBlank() &&
                        (chuanHoaTen(ten) == chuanHoaTen(tuKhoa) ||
                            chuanHoaTen(ten) == chuanHoaTen(phim.tenTiengViet))
                }
                if (khopTen) {
                    maKitsu = o.optString("id")
                    break
                }
            }
            if (maKitsu.isBlank()) return@withContext PhanNhanXet(emptyList(), 0)
            val json = layJson(
                "$KITSU/anime/$maKitsu/reviews?page[limit]=20&include=user" +
                    "&fields[reviews]=content,rating,createdAt,spoiler" +
                    "&fields[users]=name",
                thoiGianChoKetNoi = 5_000, thoiGianChoDoc = 7_000
            )
            val tenNguoiDung = mutableMapOf<String, String>()
            val kemTheo = json.optJSONArray("included") ?: JSONArray()
            for (i in 0 until kemTheo.length()) {
                val o = kemTheo.optJSONObject(i) ?: continue
                if (o.optString("type") == "users") {
                    tenNguoiDung[o.optString("id")] =
                        o.optJSONObject("attributes")?.optString("name")?.trim().orEmpty()
                }
            }
            val items = json.optJSONArray("data") ?: JSONArray()
            val danhSach = (0 until items.length()).mapNotNull { i ->
                val o = items.optJSONObject(i) ?: return@mapNotNull null
                val thuocTinh = o.optJSONObject("attributes") ?: return@mapNotNull null
                if (thuocTinh.optBoolean("spoiler", false)) return@mapNotNull null
                val noiDung = lamSachMoTa(
                    thuocTinh.optString("content")
                        .replace(Regex("\\[([^]]+)]\\([^)]+\\)"), "$1")
                        .replace("**", "")
                )
                if (noiDung.isBlank()) return@mapNotNull null
                val maNguoiDung = o.optJSONObject("relationships")
                    ?.optJSONObject("user")?.optJSONObject("data")
                    ?.optString("id").orEmpty()
                NhanXet(
                    khoa = "kitsu-" + o.optString("id").ifBlank {
                        noiDung.hashCode().toString()
                    },
                    tenNguoiNhanXet = tenNguoiDung[maNguoiDung]
                        ?.takeIf { it.isNotBlank() } ?: "Người xem anime",
                    nguon = "Kitsu",
                    noiDungGoc = noiDung,
                    // Điểm Kitsu thang 20, quy về thang 10.
                    diemSao = thuocTinh.optDouble("rating", 0.0) / 2.0,
                    thoiGian = docThoiGian(thuocTinh.optString("createdAt"))
                )
            }
            val tong = json.optJSONObject("meta")?.optInt("count", 0) ?: 0
            PhanNhanXet(danhSach, maxOf(tong, danhSach.size))
        }

    /** Thời gian bình luận VieON có dạng "HH:mm dd/MM/yyyy" giờ Việt Nam. */
    private fun docThoiGianVieon(chuoi: String?): Long {
        if (chuoi.isNullOrBlank()) return 0L
        return runCatching {
            val boDoc = SimpleDateFormat("HH:mm dd/MM/yyyy", Locale("vi", "VN"))
            boDoc.timeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
            boDoc.parse(chuoi.trim())?.time ?: 0L
        }.getOrDefault(0L)
    }

    // ---- KKPhim ----

    private suspend fun layDanhSachKk(loaiDanhSach: String, trang: Int = 1): List<Phim> =
        withContext(Dispatchers.IO) {
            val url = "$KK/v1/api/danh-sach/$loaiDanhSach" +
                "?sort_field=modified.time&sort_type=desc&page=$trang&limit=64"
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
            loai = when (o.optString("type")) {
                "series", "tvshows" -> "Phim bộ"
                "hoathinh" -> "Hoạt hình"
                else -> "Phim lẻ"
            },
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
            duongDanKkphim = o.optString("slug").trim(),
            maTmdb = maTmdb ?: "",
            loaiTmdb = tmdb?.optString("type")?.trim()?.lowercase(Locale.ROOT) ?: ""
        )
    }

    // ---- NguonC ----

    private suspend fun layDanhSachNguonC(trang: Int = 1): List<Phim> =
        withContext(Dispatchers.IO) {
        val json = layJson("$NGUONC/films/phim-moi-cap-nhat?page=$trang")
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
                moTa = lamSachMoTa(o.optString("description")),
                maTmdb = maTmdb ?: "",
                loaiTmdb = o.optJSONObject("tmdb")?.optString("type")
                    ?.trim()?.lowercase(Locale.ROOT) ?: ""
            )
        }
    }


    // ---- Tín hiệu Moveek và VieON ----

    private data class TinHieuMoveek(val slug: String, val tenTiengViet: String, val hang: Int)

    private data class TinHieuVieon(val tenTiengViet: String, val hang: Int, val diem: Double)

    private data class TinHieuChophim(val slug: String, val hang: Int)

    private data class TinHieuMotphim(
        val slug: String,
        val tenTiengViet: String,
        val nam: Int,
        val hang: Int,
        val anhBia: String,
        val loai: String,
        val tapHienTai: String
    )

    private data class TinHieuGalaxy(
        val slug: String,
        val tenTiengViet: String,
        val trangThai: String,        // "Đang chiếu" hoặc "Sắp chiếu"
        val ngayChieu: Long,          // mili giây, 0 = không rõ
        val nam: Int,
        val anhBia: String,
        val anhNen: String,
        val diem: Double,             // điểm khán giả Galaxy, thang 10
        val luotCham: Int,
        val thoiLuongPhut: Int
    )

    /**
     * Đọc mục "Top tuần này" (hạng 1-5) ở trang chủ Moveek.
     * Cấu trúc đã kiểm chứng ngày 19/12/2026: thẻ section id="top-tuan",
     * mỗi phim có liên kết /phim/<slug>/?ref=home-top-<hạng> và ảnh có
     * thuộc tính alt="<hạng>. <tên tiếng Việt>".
     * Trang chi tiết Moveek chặn truy cập tự động (mã 406) nên không lấy
     * % thích từ đó; hai trường phanTramThichMoveek/luotDanhGiaMoveek để sẵn
     * cho khi có nguồn hợp lệ.
     */
    private suspend fun layTinHieuMoveek(): List<TinHieuMoveek> = withContext(Dispatchers.IO) {
        val html = layVanBan("$MOVEEK/", thoiGianChoKetNoi = 5_000, thoiGianChoDoc = 7_000)
        val batDau = html.indexOf("id=\"top-tuan\"")
        if (batDau < 0) error("Không thấy mục Top tuần trên Moveek")
        val doan = html.substring(batDau, minOf(html.length, batDau + 30_000))
        val mau = Regex(
            "href=\"/phim/([^/\"]+)/\\?ref=home-top-(\\d+)\"[^>]*>\\s*" +
                "<img[^>]*alt=\"\\d+\\.\\s*([^\"]+)\""
        )
        val ketQua = mau.findAll(doan).mapNotNull { khop ->
            val hang = khop.groupValues[2].toIntOrNull() ?: return@mapNotNull null
            TinHieuMoveek(
                slug = khop.groupValues[1].trim(),
                tenTiengViet = giaiMaHtml(khop.groupValues[3]).trim(),
                hang = hang
            )
        }.distinctBy { it.slug }.sortedBy { it.hang }.take(5).toList()
        if (ketQua.isEmpty()) error("Không đọc được Top tuần Moveek")
        ketQua
    }

    /**
     * Đọc bảng Top 10 VieON từ trang công khai /phim-hay/r/top-view/.
     * Dữ liệu nằm trong thẻ script __NEXT_DATA__ (JSON dựng sẵn phía máy chủ),
     * đường dẫn props.initialState.Page.ribbonData, mỗi mục có title,
     * avgRate (điểm khán giả thang 5) và index (thứ tự từ 0).
     * Đã kiểm chứng ngày 19/12/2026: trả đủ 10 phim kèm điểm.
     */
    private suspend fun layTinHieuVieon(): List<TinHieuVieon> = withContext(Dispatchers.IO) {
        val html = layVanBan(VIEON_TOP, thoiGianChoKetNoi = 5_000, thoiGianChoDoc = 7_000)
        val mau = Regex(
            "<script id=\"__NEXT_DATA__\"[^>]*>(.*?)</script>",
            RegexOption.DOT_MATCHES_ALL
        )
        val chuoiJson = mau.find(html)?.groupValues?.get(1)
            ?: error("Không thấy dữ liệu Top 10 VieON")
        val ribbonData = JSONObject(chuoiJson)
            .optJSONObject("props")
            ?.optJSONObject("initialState")
            ?.optJSONObject("Page")
            ?.optJSONObject("ribbonData")
            ?: error("Cấu trúc dữ liệu VieON đã thay đổi")
        val ketQua = mutableListOf<TinHieuVieon>()
        val cacKhoa = ribbonData.keys()
        while (cacKhoa.hasNext()) {
            val items = ribbonData.optJSONObject(cacKhoa.next())?.optJSONArray("items")
                ?: continue
            for (i in 0 until items.length()) {
                val o = items.optJSONObject(i) ?: continue
                val ten = o.optString("title").trim()
                if (ten.isBlank()) continue
                ketQua += TinHieuVieon(
                    tenTiengViet = ten,
                    hang = o.optInt("index", i) + 1,
                    diem = o.optDouble("avgRate", 0.0)
                )
            }
        }
        val daSapXep = ketQua.distinctBy { chuanHoaTen(it.tenTiengViet) }
            .sortedBy { it.hang }.take(10)
        if (daSapXep.isEmpty()) error("Không đọc được Top 10 VieON")
        daSapXep
    }


    /**
     * Đọc khối "Top 10 phim bộ hôm nay" trên trang chủ công khai Chophim.
     * robots.txt của Chophim cho phép trang chủ nhưng chặn /api/, nên chỉ
     * đọc HTML trang chủ, không gọi API nội bộ, không lấy liên kết xem.
     * Đã kiểm chứng thật: sau tiêu đề khối là các thẻ liên kết
     * /phim/<slug> theo đúng thứ hạng 1-10. Chỉ giữ slug + thứ hạng.
     */
    private suspend fun layTinHieuChophim(): List<TinHieuChophim> =
        withContext(Dispatchers.IO) {
            val html = layVanBan("$CHOPHIM/", thoiGianChoKetNoi = 6_000, thoiGianChoDoc = 9_000)
            val batDau = html.indexOf("Top 10 phim bộ hôm nay")
            if (batDau < 0) error("Không thấy khối Top 10 trên Chophim")
            val doan = html.substring(batDau, minOf(html.length, batDau + 160_000))
            val mau = Regex("href=\"/phim/([a-z0-9-]+)\"")
            val ketQua = mau.findAll(doan).map { it.groupValues[1] }
                .distinct().take(10)
                .mapIndexed { viTri, slug -> TinHieuChophim(slug, viTri + 1) }
                .toList()
            if (ketQua.isEmpty()) error("Không đọc được Top 10 Chophim")
            ketQua
        }

    /**
     * Đọc khối "Top Thịnh Hành" (bảng Hôm nay, hạng 01-20) trên trang chủ
     * công khai MotPhim. Chỉ dùng thứ hạng tương đối, bỏ lượt xem tuyệt đối
     * (bị trần quanh 10K). Đã kiểm chứng thật: mỗi mục là thẻ liên kết
     * /intro/<slug>/ kèm title="Tên phim (năm)" và ảnh áp phích phimimg.com.
     * Không lấy liên kết xem.
     */
    private suspend fun layTinHieuMotphim(): List<TinHieuMotphim> =
        withContext(Dispatchers.IO) {
            val html = layVanBan("$MOTPHIM/", thoiGianChoKetNoi = 6_000, thoiGianChoDoc = 9_000)
            val batDau = html.indexOf("topmovie-slider")
            if (batDau < 0) error("Không thấy khối Top thịnh hành trên MotPhim")
            // Bảng đầu tiên là "Phim Đề Xuất", bảng thứ hai là "Hôm nay";
            // ưu tiên bảng Hôm nay vì phản ánh quan tâm thật hơn.
            // data-tab="day" xuất hiện lần đầu ở nút bấm chọn bảng,
            // lần thứ hai mới là bảng nội dung "Hôm nay".
            val nutHomNay = html.indexOf("data-tab=\"day\"")
            val batDauHomNay = if (nutHomNay >= 0) {
                html.indexOf("data-tab=\"day\"", nutHomNay + 1)
            } else -1
            val diemBatDau = if (batDauHomNay >= 0) batDauHomNay else batDau
            val doan = html.substring(diemBatDau, minOf(html.length, diemBatDau + 220_000))
            val mau = Regex(
                "href=\"/intro/([a-z0-9-]+)/\"[^>]*title=\"([^\"]+)\"(.*?)</a>",
                RegexOption.DOT_MATCHES_ALL
            )
            val ketQua = mutableListOf<TinHieuMotphim>()
            for (khop in mau.findAll(doan)) {
                val slug = khop.groupValues[1].trim()
                val tieuDeTho = giaiMaHtml(khop.groupValues[2]).trim()
                val thanThe = khop.groupValues[3]
                val nam = Regex("\\((\\d{4})\\)\\s*$").find(tieuDeTho)
                    ?.groupValues?.get(1)?.toIntOrNull() ?: 0
                val ten = tieuDeTho.replace(Regex("\\s*\\(\\d{4}\\)\\s*$"), "").trim()
                if (ten.isBlank()) continue
                val anhBia = Regex("<img[^>]*src=\"(https://[^\"]+)\"")
                    .find(thanThe)?.groupValues?.get(1)?.let { giaiMaHtml(it) } ?: ""
                val chuTrongThe = thanThe.replace(Regex("<[^>]+>"), " ")
                    .replace(Regex("\\s+"), " ")
                val loai = when {
                    chuTrongThe.contains("Phim bộ") -> "Phim bộ"
                    chuTrongThe.contains("Hoạt hình") -> "Hoạt hình"
                    else -> "Phim lẻ"
                }
                val tap = Regex("(Tập \\d+(?:\\s*/\\s*\\d+)?|Hoàn tất[^·]*)")
                    .find(chuTrongThe)?.groupValues?.get(1)?.trim() ?: "Đang cập nhật"
                ketQua += TinHieuMotphim(
                    slug = slug,
                    tenTiengViet = ten,
                    nam = nam,
                    hang = ketQua.size + 1,
                    anhBia = anhBia,
                    loai = loai,
                    tapHienTai = tap
                )
                if (ketQua.size >= 20) break
            }
            val daLoc = ketQua.distinctBy { it.slug }
                .mapIndexed { viTri, tinHieu -> tinHieu.copy(hang = viTri + 1) }
            if (daLoc.isEmpty()) error("Không đọc được Top thịnh hành MotPhim")
            daLoc
        }

    /**
     * Đọc phim đang chiếu và sắp chiếu tại Galaxy Cinema từ giao diện dữ
     * liệu công khai mà chính trang galaxycine.vn dùng cho khách truy cập
     * (/api/v2/mobile/movies/showing và /comming). robots.txt của Galaxy
     * không chặn đường này; ứng dụng không gọi các đường bị chặn
     * (/book-ticket/, /tai-khoan/, /tim-kiem) và không lấy liên kết đặt vé.
     * Đã kiểm chứng thật ngày 19/12/2026: đang chiếu 9 phim, sắp chiếu 40
     * phim, mỗi phim có tên tiếng Việt, slug, ngày khởi chiếu, áp phích,
     * điểm khán giả (thang 10) và số lượt chấm.
     */
    private suspend fun layTinHieuGalaxy(): List<TinHieuGalaxy> = coroutineScope {
        suspend fun layMotDanhSach(duongDan: String, trangThai: String): List<TinHieuGalaxy> =
            withContext(Dispatchers.IO) {
                val json = JSONObject(
                    layVanBan(
                        "$GALAXY/$duongDan",
                        thoiGianChoKetNoi = 6_000,
                        thoiGianChoDoc = 9_000,
                        tieuDePhu = mapOf("ClientID" to GALAXY_MA_KHACH)
                    )
                )
                val items = json.optJSONObject("data")?.optJSONArray("result")
                    ?: JSONArray()
                (0 until items.length()).mapNotNull { i ->
                    val o = items.optJSONObject(i) ?: return@mapNotNull null
                    // Tên phim Galaxy có thể ở dạng dấu tổ hợp, chuẩn hoá về NFC.
                    val ten = Normalizer.normalize(
                        o.optString("name").trim(), Normalizer.Form.NFC
                    )
                    if (ten.isBlank()) return@mapNotNull null
                    val ngayChieu = docThoiGianGalaxy(o.optString("startDate"))
                    TinHieuGalaxy(
                        slug = o.optString("slug").trim(),
                        tenTiengViet = ten,
                        trangThai = trangThai,
                        ngayChieu = ngayChieu,
                        nam = if (ngayChieu > 0) {
                            java.util.Calendar.getInstance()
                                .apply { timeInMillis = ngayChieu }
                                .get(java.util.Calendar.YEAR)
                        } else 0,
                        anhBia = o.optString("imagePortrait").trim(),
                        anhNen = o.optString("imageLandscape").trim(),
                        diem = o.optDouble("rate", 0.0),
                        luotCham = o.optInt("totalVotes", 0),
                        thoiLuongPhut = o.optInt("duration", 0)
                    )
                }
            }
        val dangChieu = async {
            runCatching { layMotDanhSach("showing", "Đang chiếu") }.getOrDefault(emptyList())
        }
        val sapChieu = async {
            runCatching { layMotDanhSach("comming", "Sắp chiếu") }.getOrDefault(emptyList())
        }
        val ketQua = (dangChieu.await() + sapChieu.await())
            .distinctBy { it.slug.ifBlank { chuanHoaTen(it.tenTiengViet) } }
        if (ketQua.isEmpty()) error("Không đọc được phim Galaxy Cinema")
        ketQua
    }

    /** Ngày khởi chiếu Galaxy dạng "yyyy-MM-dd HH:mm:ss" theo giờ Việt Nam. */
    private fun docThoiGianGalaxy(chuoi: String?): Long {
        if (chuoi.isNullOrBlank()) return 0L
        return runCatching {
            val boDoc = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
            boDoc.timeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
            boDoc.parse(chuoi.trim())?.time ?: 0L
        }.getOrDefault(0L)
    }

    /** Phim Galaxy có khớp một phim trong danh sách chung hay không. */
    private fun galaxyKhopPhim(tinHieu: TinHieuGalaxy, phim: Phim): Boolean {
        if (tinHieu.slug.isNotBlank() && slugKhopNhau(tinHieu.slug, phim)) return true
        return tenKhopNhau(phim.tenTiengViet, tinHieu.tenTiengViet) &&
            (tinHieu.nam == 0 || phim.nam == 0 ||
                kotlin.math.abs(phim.nam - tinHieu.nam) <= 1)
    }

    /** Slug của một phim để khớp tín hiệu Chophim/MotPhim. */
    private fun cacSlugCuaPhim(phim: Phim): Set<String> = setOf(
        phim.duongDanKkphim,
        slugTuTen(phim.tenTiengViet),
        slugTuTen(phim.tenGoc)
    ).filter { it.isNotBlank() }.toSet()

    private fun slugKhopNhau(slugTinHieu: String, phim: Phim): Boolean {
        val cacSlug = cacSlugCuaPhim(phim)
        if (slugTinHieu in cacSlug) return true
        // Chophim hay gắn thêm năm vào slug, ví dụ tantara-2026.
        val slugBoNam = slugTinHieu.replace(Regex("-\\d{4}$"), "")
        return slugBoNam.isNotBlank() && slugBoNam in cacSlug
    }

    /**
     * Tìm bổ sung phim của các bảng tín hiệu trong KKPhim theo tên/slug.
     * Chỉ nhận kết quả khớp chắc chắn (đúng một phim), còn lại bỏ qua.
     * Phim MotPhim không tìm thấy ở KKPhim vẫn được thêm vào danh sách
     * chung bằng thông tin công khai của MotPhim (tên, năm, áp phích),
     * để nguồn mới thật sự bổ sung phim chứ không chỉ gắn nhãn.
     */
    private suspend fun boSungPhimTuTinHieu(
        danhSach: List<Phim>,
        tinHieuMoveek: List<TinHieuMoveek>?,
        tinHieuVieon: List<TinHieuVieon>?,
        tinHieuChophim: List<TinHieuChophim>?,
        tinHieuMotphim: List<TinHieuMotphim>?,
        tinHieuGalaxy: List<TinHieuGalaxy>?
    ): List<Phim> = coroutineScope {
        val tenCanTim = mutableListOf<String>()
        tinHieuMoveek?.forEach { tinHieu ->
            val daCo = danhSach.any { phim ->
                slugTuTen(phim.tenGoc) == tinHieu.slug ||
                    chuanHoaTen(phim.tenTiengViet) == chuanHoaTen(tinHieu.tenTiengViet)
            }
            if (!daCo) tenCanTim += tinHieu.tenTiengViet
        }
        tinHieuVieon?.forEach { tinHieu ->
            val daCo = danhSach.any { phim ->
                tenKhopNhau(phim.tenTiengViet, tinHieu.tenTiengViet)
            }
            if (!daCo) tenCanTim += tinHieu.tenTiengViet
        }
        tinHieuChophim?.forEach { tinHieu ->
            val daCo = danhSach.any { phim -> slugKhopNhau(tinHieu.slug, phim) }
            if (!daCo) tenCanTim += tinHieu.slug.replace('-', ' ')
        }
        val motphimChuaCo = tinHieuMotphim.orEmpty().filter { tinHieu ->
            danhSach.none { phim ->
                slugKhopNhau(tinHieu.slug, phim) ||
                    (tenKhopNhau(phim.tenTiengViet, tinHieu.tenTiengViet) &&
                        (tinHieu.nam == 0 || phim.nam == 0 || phim.nam == tinHieu.nam))
            }
        }
        motphimChuaCo.forEach { tenCanTim += it.tenTiengViet }
        // Phim Galaxy chưa có trong danh sách: tìm bổ sung ở KKPhim cho phim
        // đang chiếu và sắp chiếu trong 45 ngày tới để có thêm thông tin;
        // phim sắp chiếu xa hơn sẽ được thêm trực tiếp ở dưới.
        val bayGio = System.currentTimeMillis()
        val galaxyChuaCo = tinHieuGalaxy.orEmpty().filter { tinHieu ->
            danhSach.none { phim -> galaxyKhopPhim(tinHieu, phim) }
        }
        galaxyChuaCo.filter { tinHieu ->
            tinHieu.trangThai == "Đang chiếu" ||
                (tinHieu.ngayChieu in 1..(bayGio + 45L * 24 * 3_600_000))
        }.forEach { tenCanTim += it.tenTiengViet }

        val ketQuaTim = tenCanTim.distinct().take(24).map { ten ->
            async {
                runCatching {
                    val maHoa = URLEncoder.encode(ten, "UTF-8")
                    val json = withContext(Dispatchers.IO) {
                        layJson("$KK/v1/api/tim-kiem?keyword=$maHoa&limit=10")
                    }
                    val items = json.optJSONObject("data")?.optJSONArray("items") ?: JSONArray()
                    val ungVien = (0 until items.length())
                        .mapNotNull { docPhimKk(items.optJSONObject(it)) }
                        .filter { phim ->
                            chuanHoaTen(phim.tenTiengViet) == chuanHoaTen(ten) ||
                                tenKhopNhau(phim.tenTiengViet, ten) ||
                                slugKhopNhau(ten.replace(' ', '-'), phim)
                        }
                        .distinctBy { it.khoa }
                    if (ungVien.size == 1) ungVien[0] else null
                }.getOrNull()
            }
        }.mapNotNull { it.await() }

        var danhSachMoi = if (ketQuaTim.isEmpty()) danhSach
            else gopPhim(danhSach + ketQuaTim)

        // Phim MotPhim vẫn chưa có sau khi tìm KKPhim: thêm trực tiếp.
        val phimMotphimMoi = motphimChuaCo.filter { tinHieu ->
            danhSachMoi.none { phim ->
                slugKhopNhau(tinHieu.slug, phim) ||
                    (tenKhopNhau(phim.tenTiengViet, tinHieu.tenTiengViet) &&
                        (tinHieu.nam == 0 || phim.nam == 0 || phim.nam == tinHieu.nam))
            }
        }.map { tinHieu ->
            Phim(
                khoa = khoaGop(null, "", tinHieu.tenTiengViet, tinHieu.nam),
                tenTiengViet = tinHieu.tenTiengViet,
                tenGoc = "",
                nam = tinHieu.nam,
                loai = tinHieu.loai,
                anhBia = tinHieu.anhBia,
                anhNen = tinHieu.anhBia,
                tapHienTai = tinHieu.tapHienTai,
                tongSoTap = 0,
                chatLuong = "",
                ngonNgu = "",
                theLoai = emptyList(),
                quocGia = emptyList(),
                diemTmdb = 0.0,
                luotChamTmdb = 0,
                diemImdb = 0.0,
                luotChamImdb = 0,
                nguon = setOf("MotPhim"),
                capNhatLuc = System.currentTimeMillis(),
                duongDanKkphim = ""
            )
        }
        if (phimMotphimMoi.isNotEmpty()) {
            danhSachMoi = gopPhim(danhSachMoi + phimMotphimMoi)
        }

        // Phim Galaxy vẫn chưa có sau khi tìm KKPhim: thêm trực tiếp bằng
        // thông tin công khai của Galaxy (tên tiếng Việt, áp phích, ngày
        // chiếu, điểm khán giả) để hàng Đang chiếu rạp luôn đủ phim.
        val phimGalaxyMoi = galaxyChuaCo.filter { tinHieu ->
            danhSachMoi.none { phim -> galaxyKhopPhim(tinHieu, phim) }
        }.map { tinHieu ->
            Phim(
                khoa = khoaGop(null, "", tinHieu.tenTiengViet, tinHieu.nam),
                tenTiengViet = tinHieu.tenTiengViet,
                tenGoc = "",
                nam = tinHieu.nam,
                loai = "Phim lẻ",
                anhBia = tinHieu.anhBia,
                anhNen = tinHieu.anhNen.ifBlank { tinHieu.anhBia },
                tapHienTai = tinHieu.trangThai,
                tongSoTap = 0,
                chatLuong = "",
                ngonNgu = "",
                theLoai = emptyList(),
                quocGia = emptyList(),
                diemTmdb = 0.0,
                luotChamTmdb = 0,
                diemImdb = 0.0,
                luotChamImdb = 0,
                nguon = setOf("Galaxy Cinema"),
                // Phim sắp chiếu chưa được tính là "vừa cập nhật" để tránh
                // leo top chỉ nhờ mới xuất hiện trong danh sách.
                capNhatLuc = if (tinHieu.trangThai == "Đang chiếu") {
                    bayGio
                } else {
                    bayGio - 72L * 3_600_000
                },
                duongDanKkphim = "",
                thoiLuong = if (tinHieu.thoiLuongPhut > 0) {
                    "${tinHieu.thoiLuongPhut} phút"
                } else "",
                trangThai = tinHieu.trangThai
            )
        }
        if (phimGalaxyMoi.isNotEmpty()) {
            danhSachMoi = gopPhim(danhSachMoi + phimGalaxyMoi)
        }
        danhSachMoi
    }

    /**
     * Gắn tín hiệu Moveek/VieON/Chophim/MotPhim vào danh sách phim đã gộp.
     * Khớp chắc chắn mới gắn; một tín hiệu khớp nhiều phim thì bỏ qua,
     * không đoán.
     */
    private fun ganTinHieuQuanTam(
        danhSach: List<Phim>,
        tinHieuMoveek: List<TinHieuMoveek>?,
        tinHieuVieon: List<TinHieuVieon>?,
        tinHieuChophim: List<TinHieuChophim>?,
        tinHieuMotphim: List<TinHieuMotphim>?,
        tinHieuGalaxy: List<TinHieuGalaxy>?
    ): List<Phim> {
        if (danhSach.isEmpty()) return danhSach

        val moveekTheoPhim = mutableMapOf<String, TinHieuMoveek>()
        tinHieuMoveek?.forEach { tinHieu ->
            val ungVien = danhSach.filter { phim ->
                slugTuTen(phim.tenGoc) == tinHieu.slug ||
                    chuanHoaTen(phim.tenTiengViet) == chuanHoaTen(tinHieu.tenTiengViet)
            }
            if (ungVien.size == 1) moveekTheoPhim[ungVien[0].khoa] = tinHieu
        }

        val vieonTheoPhim = mutableMapOf<String, TinHieuVieon>()
        tinHieuVieon?.forEach { tinHieu ->
            val ungVien = danhSach.filter { phim ->
                tenKhopNhau(phim.tenTiengViet, tinHieu.tenTiengViet)
            }
            if (ungVien.size == 1) vieonTheoPhim[ungVien[0].khoa] = tinHieu
        }

        val chophimTheoPhim = mutableMapOf<String, TinHieuChophim>()
        tinHieuChophim?.forEach { tinHieu ->
            val ungVien = danhSach.filter { phim -> slugKhopNhau(tinHieu.slug, phim) }
            if (ungVien.size == 1) chophimTheoPhim[ungVien[0].khoa] = tinHieu
        }

        val motphimTheoPhim = mutableMapOf<String, TinHieuMotphim>()
        tinHieuMotphim?.forEach { tinHieu ->
            val ungVien = danhSach.filter { phim ->
                slugKhopNhau(tinHieu.slug, phim) ||
                    (tenKhopNhau(phim.tenTiengViet, tinHieu.tenTiengViet) &&
                        (tinHieu.nam == 0 || phim.nam == 0 || phim.nam == tinHieu.nam))
            }
            if (ungVien.size == 1) motphimTheoPhim[ungVien[0].khoa] = tinHieu
        }

        val galaxyTheoPhim = mutableMapOf<String, TinHieuGalaxy>()
        tinHieuGalaxy?.forEach { tinHieu ->
            val ungVien = danhSach.filter { phim -> galaxyKhopPhim(tinHieu, phim) }
            if (ungVien.size == 1) galaxyTheoPhim[ungVien[0].khoa] = tinHieu
        }

        return danhSach.map { phim ->
            val m = moveekTheoPhim[phim.khoa]
            val v = vieonTheoPhim[phim.khoa]
            val c = chophimTheoPhim[phim.khoa]
            val mp = motphimTheoPhim[phim.khoa]
            val g = galaxyTheoPhim[phim.khoa]
            phim.copy(
                hangMoveek = m?.hang ?: 0,
                hangVieon = v?.hang ?: 0,
                diemVieon = v?.diem ?: 0.0,
                hangChophim = c?.hang ?: 0,
                hangMotphim = mp?.hang ?: 0,
                trangThaiGalaxy = g?.trangThai ?: "",
                diemGalaxy = g?.diem ?: 0.0,
                luotChamGalaxy = g?.luotCham ?: 0,
                ngayChieuGalaxy = g?.ngayChieu ?: 0L,
                anhBia = phim.anhBia.ifBlank { g?.anhBia ?: "" },
                anhNen = phim.anhNen.ifBlank { g?.anhNen ?: "" },
                coTinHieuMoveek = tinHieuMoveek != null,
                coTinHieuVieon = tinHieuVieon != null,
                coTinHieuChophim = tinHieuChophim != null,
                coTinHieuMotphim = tinHieuMotphim != null,
                coTinHieuGalaxy = tinHieuGalaxy != null,
                nguon = phim.nguon +
                    listOfNotNull(
                        if (m != null) "Moveek" else null,
                        if (v != null) "VieON" else null,
                        if (c != null) "Chophim" else null,
                        if (mp != null) "MotPhim" else null,
                        if (g != null) "Galaxy Cinema" else null
                    )
            )
        }
    }

    /** Chuẩn hoá tên phim để so khớp: bỏ dấu, chữ thường, gọn khoảng trắng. */
    private fun chuanHoaTen(ten: String): String {
        val khongDau = Normalizer.normalize(ten, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace('đ', 'd').replace('Đ', 'D')
        return khongDau.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")
    }

    private fun slugTuTen(ten: String): String =
        chuanHoaTen(ten).replace(' ', '-')

    /** Khớp tên, cho phép một bên có thêm hậu tố "Phần <số>" hoặc "Mùa <số>". */
    private fun tenKhopNhau(tenPhim: String, tenTinHieu: String): Boolean {
        val a = chuanHoaTen(tenPhim)
        val b = chuanHoaTen(tenTinHieu)
        if (a.isBlank() || b.isBlank()) return false
        if (a == b) return true
        val mauHauTo = Regex("\\s+(phan|mua)\\s+\\d+$")
        val aCoBan = a.replace(mauHauTo, "")
        val bCoBan = b.replace(mauHauTo, "")
        return aCoBan.isNotBlank() && aCoBan == bCoBan &&
            (aCoBan != a || bCoBan != b)
    }

    private fun giaiMaHtml(chuoi: String): String =
        chuoi.replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")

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
            duongDanKkphim = chinh.duongDanKkphim.ifBlank { phu.duongDanKkphim },
            hangMoveek = listOf(a.hangMoveek, b.hangMoveek).filter { it > 0 }.minOrNull() ?: 0,
            phanTramThichMoveek = maxOf(a.phanTramThichMoveek, b.phanTramThichMoveek),
            luotDanhGiaMoveek = maxOf(a.luotDanhGiaMoveek, b.luotDanhGiaMoveek),
            hangVieon = listOf(a.hangVieon, b.hangVieon).filter { it > 0 }.minOrNull() ?: 0,
            diemVieon = maxOf(a.diemVieon, b.diemVieon),
            hangChophim = listOf(a.hangChophim, b.hangChophim).filter { it > 0 }.minOrNull() ?: 0,
            hangMotphim = listOf(a.hangMotphim, b.hangMotphim).filter { it > 0 }.minOrNull() ?: 0,
            trangThaiGalaxy = a.trangThaiGalaxy.ifBlank { b.trangThaiGalaxy },
            diemGalaxy = maxOf(a.diemGalaxy, b.diemGalaxy),
            luotChamGalaxy = maxOf(a.luotChamGalaxy, b.luotChamGalaxy),
            ngayChieuGalaxy = if (a.ngayChieuGalaxy > 0) a.ngayChieuGalaxy else b.ngayChieuGalaxy,
            coTinHieuMoveek = a.coTinHieuMoveek || b.coTinHieuMoveek,
            coTinHieuVieon = a.coTinHieuVieon || b.coTinHieuVieon,
            coTinHieuChophim = a.coTinHieuChophim || b.coTinHieuChophim,
            coTinHieuMotphim = a.coTinHieuMotphim || b.coTinHieuMotphim,
            coTinHieuGalaxy = a.coTinHieuGalaxy || b.coTinHieuGalaxy,
            maTmdb = chinh.maTmdb.ifBlank { phu.maTmdb },
            loaiTmdb = chinh.loaiTmdb.ifBlank { phu.loaiTmdb }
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
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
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

    private fun layJson(
        duongDan: String,
        thoiGianChoKetNoi: Int = 6_000,
        thoiGianChoDoc: Int = 8_000
    ): JSONObject = JSONObject(layVanBan(duongDan, thoiGianChoKetNoi, thoiGianChoDoc))

    private fun layVanBan(
        duongDan: String,
        thoiGianChoKetNoi: Int = 6_000,
        thoiGianChoDoc: Int = 8_000,
        tieuDePhu: Map<String, String> = emptyMap()
    ): String {
        val ketNoi = URL(duongDan).openConnection() as HttpURLConnection
        ketNoi.connectTimeout = thoiGianChoKetNoi
        ketNoi.readTimeout = thoiGianChoDoc
        ketNoi.setRequestProperty(
            "Accept",
            "text/html,application/xhtml+xml,application/json"
        )
        ketNoi.setRequestProperty("Accept-Language", "vi-VN,vi;q=0.9")
        ketNoi.setRequestProperty("User-Agent", "PhimHay/0.2 (Android; ung dung kham pha phim)")
        tieuDePhu.forEach { (ten, giaTri) -> ketNoi.setRequestProperty(ten, giaTri) }
        try {
            val ma = ketNoi.responseCode
            if (ma !in 200..299) error("Máy chủ trả mã $ma")
            // Giới hạn dung lượng đọc (3 MB) để trang nguồn quá lớn
            // không làm hết bộ nhớ và văng ứng dụng.
            val gioiHanByte = 3_000_000
            val boDem = ByteArray(16_384)
            val ketQua = java.io.ByteArrayOutputStream()
            ketNoi.inputStream.use { luong ->
                while (ketQua.size() < gioiHanByte) {
                    val soDoc = luong.read(
                        boDem, 0, minOf(boDem.size, gioiHanByte - ketQua.size())
                    )
                    if (soDoc < 0) break
                    ketQua.write(boDem, 0, soDoc)
                }
            }
            return ketQua.toString(Charsets.UTF_8.name())
        } finally {
            ketNoi.disconnect()
        }
    }
}

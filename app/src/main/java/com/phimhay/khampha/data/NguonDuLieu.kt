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
    private const val MOMO = "https://www.momo.vn"

    data class KetQuaTai(
        val danhSachPhim: List<Phim>,
        val nguonLoi: List<String>
    )

    suspend fun taiTrangChu(): KetQuaTai = coroutineScope {
        val loi = mutableListOf<String>()

        val kkPhimBo = async { runCatching { layDanhSachKk("phim-bo") } }
        val kkPhimLe = async { runCatching { layDanhSachKk("phim-le") } }
        val nguonC = async { runCatching { layDanhSachNguonC() } }
        // Tín hiệu phụ: lỗi thì tắt êm, không báo lỗi cho người dùng.
        val moveek = async { runCatching { layTinHieuMoveek() } }
        val vieon = async { runCatching { layTinHieuVieon() } }

        val tatCa = mutableListOf<Phim>()
        kkPhimBo.await().onSuccess { tatCa += it }.onFailure { loi += "KKPhim (phim bộ)" }
        kkPhimLe.await().onSuccess { tatCa += it }.onFailure { loi += "KKPhim (phim lẻ)" }
        nguonC.await().onSuccess { tatCa += it }.onFailure { loi += "NguonC" }

        val tinHieuMoveek = moveek.await().getOrNull()
        val tinHieuVieon = vieon.await().getOrNull()
        // Phim trong bảng Moveek/VieON thường chưa nằm trong danh sách mới
        // cập nhật; tìm bổ sung theo tên để tín hiệu gắn được vào phim thật.
        // Việc này chạy song song trên luồng IO, lỗi từng phim thì bỏ qua êm.
        // Gộp và gắn tín hiệu là việc tính toán, làm ngoài luồng giao diện.
        val danhSachGop = withContext(Dispatchers.Default) {
            val danhSachDayDu = boSungPhimTuTinHieu(gopPhim(tatCa), tinHieuMoveek, tinHieuVieon)
            ganTinHieuQuanTam(danhSachDayDu, tinHieuMoveek, tinHieuVieon)
        }
        KetQuaTai(danhSachGop, loi)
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
    suspend fun layNhanXet(phim: Phim, khoaTmdb: String): KetQuaNhanXet = coroutineScope {
        val vieon = async { runCatching { layBinhLuanVieon(phim) } }
        val momo = async { runCatching { layBinhLuanMomo(phim) } }
        val tmdb = async {
            runCatching { layNhanXetTmdb(phim, khoaTmdb.trim()) }
        }
        val ketQuaVieon = vieon.await()
        val ketQuaMomo = momo.await()
        val ketQuaTmdb = tmdb.await()
        val danhSach = (ketQuaMomo.getOrNull().orEmpty() +
            ketQuaVieon.getOrNull().orEmpty() +
            ketQuaTmdb.getOrNull().orEmpty())
            .distinctBy { it.khoa }
            .sortedByDescending { it.thoiGian }
        KetQuaNhanXet(
            danhSach = danhSach,
            daCoKhoaTmdb = khoaTmdb.isNotBlank(),
            coLoiMang = ketQuaVieon.isFailure && ketQuaMomo.isFailure && ketQuaTmdb.isFailure
        )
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
    private suspend fun layBinhLuanVieon(phim: Phim): List<NhanXet> =
        withContext(Dispatchers.IO) {
            val cacSlug = listOf(
                slugTuTen(phim.tenTiengViet),
                slugTuTen(phim.tenTiengViet.replace(Regex("\\(.*?\\)"), ""))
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
                    ?: return@withContext emptyList()
                val ketQua = mutableListOf<NhanXet>()
                val cacKhoa = cacBinhLuan.keys()
                while (cacKhoa.hasNext()) {
                    val items = cacBinhLuan.optJSONObject(cacKhoa.next())
                        ?.optJSONArray("items") ?: continue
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
                return@withContext ketQua
            }
            emptyList()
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
    private suspend fun layBinhLuanMomo(phim: Phim): List<NhanXet> =
        withContext(Dispatchers.IO) {
            val slug = slugTuTen(phim.tenTiengViet)
            if (slug.isBlank()) return@withContext emptyList()
            val danhMuc = danhMucMomo ?: run {
                val xml = layVanBan("$MOMO/sitemap-cinema-1.1.xml")
                val mau = Regex("https://www\\.momo\\.vn/cinema/([a-z0-9-]+)-(\\d+)")
                val banDo = mau.findAll(xml).associate { khop ->
                    khop.groupValues[1] to khop.value
                }
                danhMucMomo = banDo
                banDo
            }
            val duongDan = danhMuc[slug] ?: return@withContext emptyList()
            val html = layVanBan(duongDan)
            val mau = Regex(
                "<script id=\"__NEXT_DATA__\"[^>]*>(.*?)</script>",
                RegexOption.DOT_MATCHES_ALL
            )
            val chuoiJson = mau.find(html)?.groupValues?.get(1)
                ?: return@withContext emptyList()
            val duLieuPhim = runCatching {
                JSONObject(chuoiJson)
                    .optJSONObject("props")
                    ?.optJSONObject("pageProps")
                    ?.optJSONObject("FilmData")
                    ?.optJSONObject("Data")
            }.getOrNull() ?: return@withContext emptyList()
            if (!tenKhopNhau(phim.tenTiengViet, duLieuPhim.optString("Title"))) {
                return@withContext emptyList()
            }
            val top = duLieuPhim.optJSONArray("TopComments") ?: JSONArray()
            (0 until top.length()).mapNotNull { i ->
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
    private suspend fun layNhanXetTmdb(phim: Phim, khoaTmdb: String): List<NhanXet> =
        withContext(Dispatchers.IO) {
            if (khoaTmdb.isBlank() || phim.maTmdb.isBlank()) {
                return@withContext emptyList()
            }
            val loai = when (phim.loaiTmdb) {
                "movie", "tv" -> phim.loaiTmdb
                else -> if (phim.loai == "Phim bộ") "tv" else "movie"
            }
            val maHoaKhoa = URLEncoder.encode(khoaTmdb, "UTF-8")
            val json = layJson(
                "$TMDB_API/$loai/${phim.maTmdb}/reviews" +
                    "?api_key=$maHoaKhoa&language=en-US&page=1"
            )
            val results = json.optJSONArray("results") ?: JSONArray()
            val tho = (0 until minOf(results.length(), 8)).mapNotNull { i ->
                val o = results.optJSONObject(i) ?: return@mapNotNull null
                val noiDung = lamSachMoTa(o.optString("content"))
                if (noiDung.isBlank()) return@mapNotNull null
                NhanXet(
                    khoa = "tmdb-" + o.optString("id").ifBlank { noiDung.hashCode().toString() },
                    tenNguoiNhanXet = o.optString("author").trim()
                        .ifBlank { "Người xem quốc tế" },
                    nguon = "TMDB",
                    noiDungGoc = noiDung,
                    diemSao = o.optJSONObject("author_details")
                        ?.optDouble("rating", 0.0) ?: 0.0,
                    thoiGian = docThoiGian(o.optString("created_at"))
                )
            }
            // Dịch tối đa 5 nhận xét đầu để tiết kiệm hạn mức dịch mỗi ngày;
            // nhận xét còn lại hiển thị bản gốc kèm nhãn ngôn ngữ rõ ràng.
            tho.mapIndexed { viTri, nhanXet ->
                if (viTri >= 5) nhanXet else {
                    val banDich = runCatching {
                        dichSangTiengViet(nhanXet.noiDungGoc.take(1_500))
                    }.getOrNull()
                    if (banDich.isNullOrBlank()) nhanXet
                    else nhanXet.copy(noiDungTiengViet = banDich)
                }
            }
        }

    // Bộ đệm bản dịch trong phiên dùng, tránh dịch lại cùng một đoạn.
    private val boDemBanDich = mutableMapOf<String, String>()

    /**
     * Dịch Anh -> Việt bằng MyMemory, dịch vụ công khai không cần khóa.
     * Giới hạn đã kiểm chứng: mỗi yêu cầu tối đa 500 byte, hạn mức ẩn danh
     * 5.000 ký tự/ngày theo địa chỉ mạng (hết hạn mức trả mã 429 kèm cảnh
     * báo trong nội dung). Vì vậy phải cắt đoạn theo câu, kiểm tra kỹ
     * trường responseStatus, và trả null khi không dịch được để giao diện
     * hiển thị bản gốc thay vì bản dịch lỗi.
     */
    private fun dichSangTiengViet(vanBan: String): String? {
        val khoaDem = vanBan.hashCode().toString()
        boDemBanDich[khoaDem]?.let { return it }
        val cacDoan = catDoanDeDich(vanBan)
        if (cacDoan.isEmpty()) return null
        val cacBanDich = mutableListOf<String>()
        for (doan in cacDoan) {
            val maHoa = URLEncoder.encode(doan, "UTF-8")
            val json = runCatching {
                layJson("$MYMEMORY?q=$maHoa&langpair=en%7Cvi")
            }.getOrNull() ?: return null
            val trangThai = json.optInt("responseStatus", 0)
            val banDich = json.optJSONObject("responseData")
                ?.optString("translatedText")?.trim().orEmpty()
            if (trangThai != 200 || banDich.isBlank() ||
                banDich.contains("MYMEMORY WARNING", ignoreCase = true) ||
                banDich.contains("QUERY LENGTH LIMIT", ignoreCase = true)
            ) {
                return null
            }
            cacBanDich += banDich
        }
        val ketQua = cacBanDich.joinToString(" ").trim()
        if (ketQua.isNotBlank()) boDemBanDich[khoaDem] = ketQua
        return ketQua.ifBlank { null }
    }

    /** Cắt văn bản thành các đoạn dưới 400 ký tự, ưu tiên cắt ở cuối câu. */
    private fun catDoanDeDich(vanBan: String): List<String> {
        val sach = vanBan.replace(Regex("\\s+"), " ").trim()
        if (sach.isBlank()) return emptyList()
        if (sach.length <= 400) return listOf(sach)
        val cacCau = sach.split(Regex("(?<=[.!?])\\s+"))
        val ketQua = mutableListOf<String>()
        var hienTai = StringBuilder()
        for (cau in cacCau) {
            if (cau.length > 400) {
                if (hienTai.isNotEmpty()) {
                    ketQua += hienTai.toString().trim()
                    hienTai = StringBuilder()
                }
                ketQua += cau.take(400)
                continue
            }
            if (hienTai.length + cau.length + 1 > 400 && hienTai.isNotEmpty()) {
                ketQua += hienTai.toString().trim()
                hienTai = StringBuilder()
            }
            if (hienTai.isNotEmpty()) hienTai.append(' ')
            hienTai.append(cau)
        }
        if (hienTai.isNotEmpty()) ketQua += hienTai.toString().trim()
        return ketQua.filter { it.isNotBlank() }.take(4)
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
            duongDanKkphim = o.optString("slug").trim(),
            maTmdb = maTmdb ?: "",
            loaiTmdb = tmdb?.optString("type")?.trim()?.lowercase(Locale.ROOT) ?: ""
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
        val html = layVanBan("$MOVEEK/")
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
        val html = layVanBan(VIEON_TOP)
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
     * Tìm bổ sung phim của bảng Moveek/VieON trong KKPhim theo tên tiếng Việt.
     * Chỉ nhận kết quả khớp chắc chắn (đúng một phim), còn lại bỏ qua.
     */
    private suspend fun boSungPhimTuTinHieu(
        danhSach: List<Phim>,
        tinHieuMoveek: List<TinHieuMoveek>?,
        tinHieuVieon: List<TinHieuVieon>?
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
        if (tenCanTim.isEmpty()) return@coroutineScope danhSach

        val ketQuaTim = tenCanTim.distinct().map { ten ->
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
                                tenKhopNhau(phim.tenTiengViet, ten)
                        }
                        .distinctBy { it.khoa }
                    if (ungVien.size == 1) ungVien[0] else null
                }.getOrNull()
            }
        }.mapNotNull { it.await() }

        if (ketQuaTim.isEmpty()) danhSach else gopPhim(danhSach + ketQuaTim)
    }

    /**
     * Gắn tín hiệu Moveek/VieON vào danh sách phim đã gộp.
     * Khớp chắc chắn mới gắn: Moveek khớp theo slug từ tên gốc hoặc tên
     * tiếng Việt chuẩn hoá; VieON khớp theo tên tiếng Việt chuẩn hoá
     * (cho phép lệch hậu tố "Phần/Mùa <số>"). Một tín hiệu khớp nhiều phim
     * thì bỏ qua, không đoán.
     */
    private fun ganTinHieuQuanTam(
        danhSach: List<Phim>,
        tinHieuMoveek: List<TinHieuMoveek>?,
        tinHieuVieon: List<TinHieuVieon>?
    ): List<Phim> {
        if (danhSach.isEmpty()) return danhSach

        val moveekTheoPhim = mutableMapOf<String, TinHieuMoveek>()
        if (tinHieuMoveek != null) {
            for (tinHieu in tinHieuMoveek) {
                val ungVien = danhSach.filter { phim ->
                    slugTuTen(phim.tenGoc) == tinHieu.slug ||
                        chuanHoaTen(phim.tenTiengViet) == chuanHoaTen(tinHieu.tenTiengViet)
                }
                if (ungVien.size == 1) moveekTheoPhim[ungVien[0].khoa] = tinHieu
            }
        }

        val vieonTheoPhim = mutableMapOf<String, TinHieuVieon>()
        if (tinHieuVieon != null) {
            for (tinHieu in tinHieuVieon) {
                val ungVien = danhSach.filter { phim ->
                    tenKhopNhau(phim.tenTiengViet, tinHieu.tenTiengViet)
                }
                if (ungVien.size == 1) vieonTheoPhim[ungVien[0].khoa] = tinHieu
            }
        }

        return danhSach.map { phim ->
            val m = moveekTheoPhim[phim.khoa]
            val v = vieonTheoPhim[phim.khoa]
            phim.copy(
                hangMoveek = m?.hang ?: 0,
                hangVieon = v?.hang ?: 0,
                diemVieon = v?.diem ?: 0.0,
                coTinHieuMoveek = tinHieuMoveek != null,
                coTinHieuVieon = tinHieuVieon != null,
                nguon = phim.nguon +
                    listOfNotNull(
                        if (m != null) "Moveek" else null,
                        if (v != null) "VieON" else null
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
            coTinHieuMoveek = a.coTinHieuMoveek || b.coTinHieuMoveek,
            coTinHieuVieon = a.coTinHieuVieon || b.coTinHieuVieon,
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

    private fun layJson(duongDan: String): JSONObject = JSONObject(layVanBan(duongDan))

    private fun layVanBan(duongDan: String): String {
        val ketNoi = URL(duongDan).openConnection() as HttpURLConnection
        ketNoi.connectTimeout = 12_000
        ketNoi.readTimeout = 15_000
        ketNoi.setRequestProperty(
            "Accept",
            "text/html,application/xhtml+xml,application/json"
        )
        ketNoi.setRequestProperty("Accept-Language", "vi-VN,vi;q=0.9")
        ketNoi.setRequestProperty("User-Agent", "PhimHay/0.1 (Android; ung dung kham pha phim)")
        try {
            val ma = ketNoi.responseCode
            if (ma !in 200..299) error("Máy chủ trả mã $ma")
            return ketNoi.inputStream.bufferedReader(Charsets.UTF_8).readText()
        } finally {
            ketNoi.disconnect()
        }
    }
}

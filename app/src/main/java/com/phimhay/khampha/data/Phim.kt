package com.phimhay.khampha.data

import androidx.compose.runtime.Immutable

/**
 * Một bộ phim đã được gộp từ nhiều nguồn.
 * Mọi chữ hiển thị cho người dùng đều bằng tiếng Việt; tên gốc chỉ hiện phụ.
 */
@Immutable
data class Phim(
    val khoa: String,                 // khóa gộp: ưu tiên mã TMDB, sau đó tên gốc + năm
    val tenTiengViet: String,
    val tenGoc: String,
    val nam: Int,
    val loai: String,                 // "Phim bộ" hoặc "Phim lẻ"
    val anhBia: String,
    val anhNen: String,
    val tapHienTai: String,           // ví dụ "Tập 10", "Hoàn tất (6/6)", "Trọn bộ"
    val tongSoTap: Int,
    val chatLuong: String,            // ví dụ "FHD", "HD"
    val ngonNgu: String,              // ví dụ "Phụ đề Việt", "Thuyết minh"
    val theLoai: List<String>,
    val quocGia: List<String>,
    val diemTmdb: Double,
    val luotChamTmdb: Int,
    val diemImdb: Double,
    val luotChamImdb: Int,
    val nguon: Set<String>,           // nguồn đã thấy phim này
    val capNhatLuc: Long,             // thời điểm cập nhật gần nhất (mili giây)
    val duongDanKkphim: String,       // slug để lấy chi tiết, không dùng để xem phim
    val moTa: String = "",
    val dienVien: List<String> = emptyList(),
    val daoDien: List<String> = emptyList(),
    val thoiLuong: String = "",
    val trangThai: String = "",
    val luotXemNguon: Int = 0,
    // Tín hiệu quan tâm chính thống tại Việt Nam (0 = không có tín hiệu).
    val hangMoveek: Int = 0,              // thứ hạng Top tuần Moveek (1-5)
    val phanTramThichMoveek: Int = 0,     // % khán giả thích trên Moveek, nếu lấy được
    val luotDanhGiaMoveek: Int = 0,       // số lượt đánh giá trên Moveek, nếu lấy được
    val hangVieon: Int = 0,               // thứ hạng Top 10 VieON (1-10)
    val diemVieon: Double = 0.0,          // điểm khán giả VieON, thang 5
    // Nguồn tín hiệu có tải thành công trong lần tải này hay không.
    // Nguồn lỗi thì trọng số của nó tự chia lại cho nguồn còn lại.
    val hangChophim: Int = 0,             // thứ hạng Top 10 phim bộ hôm nay trên Chophim
    val hangMotphim: Int = 0,             // thứ hạng Top thịnh hành trên MotPhim (1-20)
    // Tín hiệu chiếu rạp chính thống từ Galaxy Cinema.
    val trangThaiGalaxy: String = "",     // "Đang chiếu", "Sắp chiếu" hoặc rỗng
    val diemGalaxy: Double = 0.0,         // điểm khán giả Galaxy, thang 10
    val luotChamGalaxy: Int = 0,          // số lượt chấm trên Galaxy
    val ngayChieuGalaxy: Long = 0L,       // ngày khởi chiếu tại Galaxy (mili giây)
    val coTinHieuMoveek: Boolean = false,
    val coTinHieuVieon: Boolean = false,
    val coTinHieuChophim: Boolean = false,
    val coTinHieuMotphim: Boolean = false,
    val coTinHieuGalaxy: Boolean = false,
    val maTmdb: String = "",              // mã TMDB để lấy nhận xét quốc tế
    val loaiTmdb: String = ""             // "movie" hoặc "tv" trên TMDB
) {
    /** Điểm chất lượng quy về thang 100, tính sẵn một lần khi tạo phim
     *  để vẽ danh sách không phải tính lại liên tục. */
    val diemChatLuong: Double = run {
            var tong = 0.0
            var trongSo = 0.0
            if (diemTmdb > 0) {
                val tinCay = luotChamTmdb / (luotChamTmdb + 200.0)
                tong += (diemTmdb * 10 * tinCay + 65.0 * (1 - tinCay)) * 0.45
                trongSo += 0.45
            }
            if (diemImdb > 0) {
                val tinCay = luotChamImdb / (luotChamImdb + 5000.0)
                tong += (diemImdb * 10 * tinCay + 65.0 * (1 - tinCay)) * 0.55
                trongSo += 0.55
            }
            if (trongSo == 0.0) 0.0 else tong / trongSo
    }

    /** Điểm tổng hợp thang 10 đã định dạng sẵn, tránh định dạng lại khi vẽ thẻ. */
    val diemTongHopChuoi: String =
        if (diemChatLuong > 0) {
            String.format(java.util.Locale("vi", "VN"), "%.1f", diemChatLuong / 10)
        } else ""

    /** Dòng thông tin ngắn hiển thị trên thẻ phim, tính sẵn một lần. */
    val thongTinNgan: String = buildList {
        if (nam > 0) add(nam.toString())
        add(loai)
        if (tapHienTai.isNotBlank()) add(tapHienTai)
        if (chatLuong.isNotBlank()) add(chatLuong)
    }.joinToString(" • ")


    /**
     * Điểm quan tâm tại Việt Nam (0-100):
     * Moveek 26%, VieON 20%, KKPhim + NguonC 34%, Galaxy Cinema 12%,
     * Chophim 5%, MotPhim 3%.
     * Nguồn tín hiệu tải lỗi thì trọng số của nó tự chia lại cho nguồn còn lại.
     *
     * Phim cũ mới được thêm lại vào kho nguồn không được leo top chỉ nhờ
     * "mới cập nhật": độ mới của năm phát hành chiếm trọng số lớn trong
     * thành phần tổng hợp, và phim cũ hơn 2 năm bị phạt mạnh trừ khi có
     * tín hiệu thật từ Moveek/VieON/Galaxy Cinema (đang hoặc sắp chiếu rạp).
     * Chophim/MotPhim không miễn phạt này vì bảng của chúng vẫn lẫn nhiều phim cũ.
     */
    fun diemQuanTam(gioHienTai: Long): Double =
        diemQuanTam(gioHienTai, java.time.LocalDate.now().year)

    fun diemQuanTam(gioHienTai: Long, namHienTai: Int): Double {
        val soGioTuLucCapNhat = ((gioHienTai - capNhatLuc) / 3_600_000.0).coerceAtLeast(0.0)
        val diemMoi = (100.0 - soGioTuLucCapNhat * 2.2).coerceIn(0.0, 100.0)
        val soNguonTongHop = nguon.count { it == "KKPhim" || it == "NguonC" }
        val diemNhieuNguon = when {
            soNguonTongHop >= 2 -> 100.0
            soNguonTongHop == 1 -> 55.0
            else -> 0.0
        }
        val diemNam = when {
            nam <= 0 -> 40.0
            nam >= namHienTai -> 100.0
            nam == namHienTai - 1 -> 82.0
            nam == namHienTai - 2 -> 62.0
            nam == namHienTai - 3 -> 42.0
            nam >= namHienTai - 6 -> 25.0
            else -> 10.0
        }
        // Phim bộ đang chiếu có tập mới thật được ưu tiên hơn phim đã trọn bộ.
        val diemTapMoi = when {
            tapHienTai.startsWith("Tập") -> 100.0
            loai == "Phim lẻ" || loai == "Hoạt hình" -> 60.0
            else -> 45.0
        }
        val diemTongHop = diemMoi * 0.30 + diemNhieuNguon * 0.15 +
            diemChatLuong * 0.20 + diemNam * 0.25 + diemTapMoi * 0.10
        val diemMoveek = when (hangMoveek) {
            1 -> 100.0
            2 -> 85.0
            3 -> 70.0
            4 -> 55.0
            5 -> 40.0
            else -> 0.0
        }.let { diemHang ->
            if (diemHang > 0 && phanTramThichMoveek > 0) {
                diemHang * 0.8 + phanTramThichMoveek * 0.2
            } else diemHang
        }
        val diemVieonTheoHang = if (hangVieon in 1..10) 105.0 - hangVieon * 5.0 else 0.0
        val diemChophim = if (hangChophim in 1..10) 105.0 - hangChophim * 5.0 else 0.0
        val diemMotphim = if (hangMotphim in 1..20) 100.0 - hangMotphim * 4.0 else 0.0
        // Đang chiếu rạp là tín hiệu quan tâm thật tại Việt Nam: điểm nền cao,
        // cộng theo lượng khán giả chấm điểm và điểm khán giả Galaxy.
        // Sắp chiếu điểm nền thấp hơn, phim được mong chờ nhiều vẫn nổi lên.
        val diemGalaxyQuanTam = when (trangThaiGalaxy) {
            "Đang chiếu" -> (70.0 +
                minOf(20.0, kotlin.math.log10(luotChamGalaxy + 1.0) * 7.0) +
                ((diemGalaxy - 7.0) * 3.0).coerceIn(-6.0, 9.0)).coerceIn(0.0, 100.0)
            "Sắp chiếu" -> (45.0 +
                minOf(25.0, kotlin.math.log10(luotChamGalaxy + 1.0) * 9.0) +
                ((diemGalaxy - 7.0) * 3.0).coerceIn(-6.0, 9.0)).coerceIn(0.0, 100.0)
            else -> 0.0
        }

        var tong = diemTongHop * 0.34
        var tongTrongSo = 0.34
        if (coTinHieuMoveek) { tong += diemMoveek * 0.26; tongTrongSo += 0.26 }
        if (coTinHieuVieon) { tong += diemVieonTheoHang * 0.20; tongTrongSo += 0.20 }
        if (coTinHieuGalaxy) { tong += diemGalaxyQuanTam * 0.12; tongTrongSo += 0.12 }
        if (coTinHieuChophim) { tong += diemChophim * 0.05; tongTrongSo += 0.05 }
        if (coTinHieuMotphim) { tong += diemMotphim * 0.03; tongTrongSo += 0.03 }
        var diem = tong / tongTrongSo

        // Phạt phim cũ không có tín hiệu chính thống thật.
        val coTinHieuThat = hangMoveek > 0 || hangVieon > 0 || trangThaiGalaxy.isNotBlank()
        if (!coTinHieuThat && nam > 0) {
            diem *= when {
                nam <= namHienTai - 3 -> 0.55
                nam == namHienTai - 2 -> 0.75
                nam == namHienTai - 1 -> 0.90
                else -> 1.0
            }
        }
        return diem
    }

    /** Nhãn minh bạch về tín hiệu quan tâm, hiển thị kèm phim. */
    val nhanTinHieu: List<String> = buildList {
            if (hangMoveek > 0) add("Top tuần Moveek #$hangMoveek")
            if (hangVieon > 0) add("Top 10 VieON #$hangVieon")
            if (trangThaiGalaxy == "Đang chiếu") add("Đang chiếu tại Galaxy Cinema")
            if (trangThaiGalaxy == "Sắp chiếu") add("Sắp chiếu tại Galaxy Cinema")
            if (hangChophim > 0) add("Sôi nổi trên Chophim #$hangChophim")
            if (hangMotphim > 0) add("Thịnh hành trên MotPhim #$hangMotphim")
    }

    /** Nhãn tín hiệu gộp thành một dòng, tính sẵn một lần. */
    val nhanTinHieuChuoi: String = nhanTinHieu.joinToString(" • ")

    val lyDoHot: String = when {
            hangMoveek > 0 && hangVieon > 0 ->
                "Top tuần Moveek #$hangMoveek và Top 10 VieON #$hangVieon"
            hangMoveek > 0 -> "Đang ở vị trí #$hangMoveek Top tuần Moveek"
            hangVieon > 0 -> "Đang hot trên VieON, vị trí #$hangVieon trong Top 10"
            trangThaiGalaxy == "Đang chiếu" -> "Đang chiếu tại rạp Galaxy Cinema"
            trangThaiGalaxy == "Sắp chiếu" -> "Sắp chiếu tại rạp Galaxy Cinema"
            hangChophim > 0 -> "Sôi nổi trên Chophim, vị trí #$hangChophim trong Top 10 phim bộ hôm nay"
            hangMotphim > 0 -> "Thịnh hành trên MotPhim, vị trí #$hangMotphim"
            tapHienTai.startsWith("Tập") -> "Mới cập nhật $tapHienTai"
            nguon.count { it == "KKPhim" || it == "NguonC" } >= 2 ->
                "Đang xuất hiện trên nhiều nguồn Việt Nam"
            else -> "Mới được ghi nhận trên nguồn Việt Nam"
    }
}

/**
 * Một bình luận/nhận xét của người xem về phim.
 * Nhận xét quốc tế giữ cả bản gốc và bản dịch tiếng Việt (nếu dịch được)
 * để người dùng bấm xem qua lại; bản dịch luôn kèm nhãn "Bản dịch tự động".
 */
@Immutable
data class NhanXet(
    val khoa: String,
    val tenNguoiNhanXet: String,
    val nguon: String,                // "VieON" hoặc "TMDB"
    val noiDungGoc: String,
    val noiDungTiengViet: String = "", // rỗng nếu gốc đã là tiếng Việt hoặc chưa dịch được
    val diemSao: Double = 0.0,         // thang 10 nếu nguồn có chấm điểm, 0 = không có
    val thoiGian: Long = 0L            // mili giây, 0 = không rõ
) {
    val laBanDich: Boolean get() = noiDungTiengViet.isNotBlank()
}

/** Kết quả tải nhận xét cho một phim. */
@Immutable
data class KetQuaNhanXet(
    val danhSach: List<NhanXet> = emptyList(),
    val daCoKhoaTmdb: Boolean = false,
    val coLoiMang: Boolean = false,
    // Tổng số bình luận nguồn công bố (có thể lớn hơn số tải về hiển thị).
    val tongTheoNguon: Map<String, Int> = emptyMap(),
    // Còn nguồn đang tải, danh sách sẽ được bổ sung dần.
    val dangTaiThem: Boolean = false
)

/** Kết quả kiểm chứng khóa TMDB của người dùng. */
@Immutable
data class KetQuaKiemTraKhoa(
    val hopLe: Boolean,
    val thongBao: String
)

enum class TrangThaiCaNhan(val nhan: String) {
    YEU_THICH("Yêu thích"),
    MUON_XEM("Muốn xem"),
    DA_XEM("Đã xem")
}

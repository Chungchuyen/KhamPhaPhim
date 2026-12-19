package com.phimhay.khampha.data

/**
 * Một bộ phim đã được gộp từ nhiều nguồn.
 * Mọi chữ hiển thị cho người dùng đều bằng tiếng Việt; tên gốc chỉ hiện phụ.
 */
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
    val coTinHieuMoveek: Boolean = false,
    val coTinHieuVieon: Boolean = false,
    val maTmdb: String = "",              // mã TMDB để lấy nhận xét quốc tế
    val loaiTmdb: String = ""             // "movie" hoặc "tv" trên TMDB
) {
    /** Điểm chất lượng quy về thang 100, có kéo về trung bình khi ít lượt chấm. */
    val diemChatLuong: Double
        get() {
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
            return if (trongSo == 0.0) 0.0 else tong / trongSo
        }

    /**
     * Điểm quan tâm tại Việt Nam (0-100) theo trọng số kế hoạch:
     * Moveek 35%, VieON 25%, KKPhim + NguonC 40%.
     * Nguồn tín hiệu tải lỗi thì trọng số của nó tự chia lại cho nguồn còn lại;
     * phim không xuất hiện trong bảng của một nguồn đang hoạt động thì
     * thành phần của nguồn đó tính 0 điểm.
     */
    fun diemQuanTam(gioHienTai: Long): Double {
        val soGioTuLucCapNhat = ((gioHienTai - capNhatLuc) / 3_600_000.0).coerceAtLeast(0.0)
        val diemMoi = (100.0 - soGioTuLucCapNhat * 1.5).coerceIn(0.0, 100.0)
        val soNguonTongHop = nguon.count { it == "KKPhim" || it == "NguonC" }
        val diemNhieuNguon = when {
            soNguonTongHop >= 2 -> 100.0
            soNguonTongHop == 1 -> 55.0
            else -> 0.0
        }
        val diemNam = when {
            nam >= 2026 -> 100.0
            nam == 2025 -> 90.0
            nam == 2024 -> 75.0
            nam >= 2020 -> 55.0
            else -> 30.0
        }
        // Thành phần KKPhim + NguonC: độ mới, số nguồn cùng đăng, chất lượng, năm.
        val diemTongHop = diemMoi * 0.45 + diemNhieuNguon * 0.25 +
            diemChatLuong * 0.20 + diemNam * 0.10
        // Thành phần Moveek: thứ hạng Top tuần, cộng nhẹ nếu có % thích.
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
        // Thành phần VieON: thứ hạng Top 10.
        val diemVieonTheoHang = if (hangVieon in 1..10) 105.0 - hangVieon * 5.0 else 0.0

        var tong = diemTongHop * 0.40
        var tongTrongSo = 0.40
        if (coTinHieuMoveek) {
            tong += diemMoveek * 0.35
            tongTrongSo += 0.35
        }
        if (coTinHieuVieon) {
            tong += diemVieonTheoHang * 0.25
            tongTrongSo += 0.25
        }
        return tong / tongTrongSo
    }

    /** Nhãn minh bạch về tín hiệu quan tâm, hiển thị kèm phim. */
    val nhanTinHieu: List<String>
        get() = buildList {
            if (hangMoveek > 0) add("Top tuần Moveek #$hangMoveek")
            if (hangVieon > 0) add("Top 10 VieON #$hangVieon")
        }

    val lyDoHot: String
        get() = when {
            hangMoveek > 0 && hangVieon > 0 ->
                "Top tuần Moveek #$hangMoveek và Top 10 VieON #$hangVieon"
            hangMoveek > 0 -> "Đang ở vị trí #$hangMoveek Top tuần Moveek"
            hangVieon > 0 -> "Đang hot trên VieON, vị trí #$hangVieon trong Top 10"
            nguon.count { it == "KKPhim" || it == "NguonC" } >= 2 ->
                "Đang xuất hiện trên nhiều nguồn Việt Nam"
            tapHienTai.startsWith("Tập") -> "Mới cập nhật $tapHienTai"
            else -> "Mới được cập nhật gần đây"
        }
}

/**
 * Một bình luận/nhận xét của người xem về phim.
 * Nhận xét quốc tế giữ cả bản gốc và bản dịch tiếng Việt (nếu dịch được)
 * để người dùng bấm xem qua lại; bản dịch luôn kèm nhãn "Bản dịch tự động".
 */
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
data class KetQuaNhanXet(
    val danhSach: List<NhanXet> = emptyList(),
    val daCoKhoaTmdb: Boolean = false,
    val coLoiMang: Boolean = false
)

enum class TrangThaiCaNhan(val nhan: String) {
    YEU_THICH("Yêu thích"),
    MUON_XEM("Muốn xem"),
    DA_XEM("Đã xem")
}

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
    val luotXemNguon: Int = 0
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

    /** Điểm quan tâm tại Việt Nam (0-100) cho bản đầu. */
    fun diemQuanTam(gioHienTai: Long): Double {
        val soGioTuLucCapNhat = ((gioHienTai - capNhatLuc) / 3_600_000.0).coerceAtLeast(0.0)
        val diemMoi = (100.0 - soGioTuLucCapNhat * 1.5).coerceIn(0.0, 100.0)
        val diemNhieuNguon = when (nguon.size) {
            0 -> 0.0
            1 -> 55.0
            else -> 100.0
        }
        val diemNam = when {
            nam >= 2026 -> 100.0
            nam == 2025 -> 90.0
            nam == 2024 -> 75.0
            nam >= 2020 -> 55.0
            else -> 30.0
        }
        return diemMoi * 0.45 + diemNhieuNguon * 0.25 + diemChatLuong * 0.20 + diemNam * 0.10
    }

    val lyDoHot: String
        get() = when {
            nguon.size >= 2 -> "Đang xuất hiện trên ${nguon.size} nguồn Việt Nam"
            tapHienTai.startsWith("Tập") -> "Mới cập nhật $tapHienTai"
            else -> "Mới được cập nhật gần đây"
        }
}

enum class TrangThaiCaNhan(val nhan: String) {
    YEU_THICH("Yêu thích"),
    MUON_XEM("Muốn xem"),
    DA_XEM("Đã xem")
}

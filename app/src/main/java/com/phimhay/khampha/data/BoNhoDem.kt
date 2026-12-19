package com.phimhay.khampha.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Bộ nhớ đệm trên đĩa để mở ứng dụng là thấy phim ngay, không phải chờ mạng.
 *
 * - Danh sách phim trang chủ/xếp hạng: lưu trong filesDir, mở app hiện ngay
 *   dữ liệu đã lưu rồi làm mới ở nền. Không đặt hạn cứng vì dữ liệu cũ vẫn
 *   tốt hơn màn hình chờ; lần làm mới thành công sẽ ghi đè.
 * - Bình luận theo từng phim: lưu riêng từng tệp, hạn dùng 12 giờ; quá hạn
 *   vẫn hiện trước rồi tải lại ở nền.
 */
object BoNhoDem {

    private const val HAN_BINH_LUAN_MS = 12L * 60 * 60 * 1000
    private const val TOI_DA_PHIM_LUU = 500

    // ---- Danh sách phim ----

    fun luuDanhSachPhim(boiCanh: Context, danhSach: List<Phim>) {
        runCatching {
            val mang = JSONArray()
            danhSach.take(TOI_DA_PHIM_LUU).forEach { mang.put(phimThanhJson(it)) }
            val goc = JSONObject()
            goc.put("luuLuc", System.currentTimeMillis())
            goc.put("phim", mang)
            tepDanhSach(boiCanh).writeText(goc.toString(), Charsets.UTF_8)
        }
    }

    /** Trả danh sách phim đã lưu, hoặc rỗng nếu chưa có/lỗi đọc. */
    fun docDanhSachPhim(boiCanh: Context): List<Phim> {
        val tep = tepDanhSach(boiCanh)
        return runCatching {
            if (!tep.exists()) return emptyList()
            val mang = JSONObject(tep.readText(Charsets.UTF_8)).optJSONArray("phim")
                ?: return emptyList()
            (0 until mang.length()).mapNotNull { jsonThanhPhim(mang.optJSONObject(it)) }
                .distinctBy { it.khoa }
        }.getOrElse {
            // Bộ nhớ đệm hỏng thì xóa bỏ, lần tải sau ghi lại từ đầu,
            // không để dữ liệu hỏng làm văng ứng dụng.
            runCatching { tep.delete() }
            emptyList()
        }
    }

    private fun tepDanhSach(boiCanh: Context) =
        File(boiCanh.filesDir, "bo-nho-dem-danh-sach-phim.json")

    // ---- Bình luận theo phim ----

    fun luuNhanXet(boiCanh: Context, khoaPhim: String, ketQua: KetQuaNhanXet) {
        if (ketQua.danhSach.isEmpty()) return
        runCatching {
            val mang = JSONArray()
            ketQua.danhSach.forEach { nx ->
                val o = JSONObject()
                o.put("khoa", nx.khoa)
                o.put("ten", nx.tenNguoiNhanXet)
                o.put("nguon", nx.nguon)
                o.put("goc", nx.noiDungGoc)
                o.put("tiengViet", nx.noiDungTiengViet)
                o.put("diemSao", nx.diemSao)
                o.put("thoiGian", nx.thoiGian)
                mang.put(o)
            }
            val tong = JSONObject()
            ketQua.tongTheoNguon.forEach { (nguon, so) -> tong.put(nguon, so) }
            val goc = JSONObject()
            goc.put("luuLuc", System.currentTimeMillis())
            goc.put("daCoKhoaTmdb", ketQua.daCoKhoaTmdb)
            goc.put("tongTheoNguon", tong)
            goc.put("nhanXet", mang)
            val tep = tepNhanXet(boiCanh, khoaPhim)
            tep.parentFile?.mkdirs()
            tep.writeText(goc.toString(), Charsets.UTF_8)
        }
    }

    /** Bình luận đã lưu của phim; null nếu chưa có. Quá hạn vẫn trả để hiện trước. */
    fun docNhanXet(boiCanh: Context, khoaPhim: String): KetQuaNhanXet? {
        val tep = tepNhanXet(boiCanh, khoaPhim)
        return runCatching {
        if (!tep.exists()) return null
        val goc = JSONObject(tep.readText(Charsets.UTF_8))
        val mang = goc.optJSONArray("nhanXet") ?: return null
        val danhSach = (0 until mang.length()).mapNotNull { i ->
            val o = mang.optJSONObject(i) ?: return@mapNotNull null
            val noiDung = o.optString("goc")
            if (noiDung.isBlank()) return@mapNotNull null
            NhanXet(
                khoa = o.optString("khoa"),
                tenNguoiNhanXet = o.optString("ten"),
                nguon = o.optString("nguon"),
                noiDungGoc = noiDung,
                noiDungTiengViet = o.optString("tiengViet"),
                diemSao = o.optDouble("diemSao", 0.0),
                thoiGian = o.optLong("thoiGian", 0L)
            )
        }
        if (danhSach.isEmpty()) return null
        val tong = mutableMapOf<String, Int>()
        goc.optJSONObject("tongTheoNguon")?.let { o ->
            val cacKhoa = o.keys()
            while (cacKhoa.hasNext()) {
                val k = cacKhoa.next()
                tong[k] = o.optInt(k, 0)
            }
        }
        KetQuaNhanXet(
            danhSach = danhSach.distinctBy { it.khoa },
            daCoKhoaTmdb = goc.optBoolean("daCoKhoaTmdb", false),
            tongTheoNguon = tong,
            dangTaiThem = true
        )
        }.getOrElse {
            runCatching { tep.delete() }
            null
        }
    }

    // ---- Bản dịch bình luận ----

    private val khoaBanDich = Any()

    /** Bản dịch đã lưu của một bình luận, null nếu chưa dịch. */
    fun docBanDich(boiCanh: Context, khoaBinhLuan: String): String? =
        synchronized(khoaBanDich) {
            runCatching {
                val tep = tepBanDich(boiCanh)
                if (!tep.exists()) return null
                val mang = JSONArray(tep.readText(Charsets.UTF_8))
                for (i in 0 until mang.length()) {
                    val o = mang.optJSONObject(i) ?: continue
                    if (o.optString("khoa") == khoaBinhLuan) {
                        return o.optString("banDich").takeIf { it.isNotBlank() }
                    }
                }
                null
            }.getOrNull()
        }

    /** Lưu bản dịch để lần sau mở phim hiện ngay tiếng Việt. */
    fun luuBanDich(boiCanh: Context, khoaBinhLuan: String, banDich: String) {
        if (banDich.isBlank()) return
        synchronized(khoaBanDich) {
            runCatching {
                val tep = tepBanDich(boiCanh)
                val cu = if (tep.exists()) {
                    runCatching { JSONArray(tep.readText(Charsets.UTF_8)) }
                        .getOrDefault(JSONArray())
                } else JSONArray()
                val mang = JSONArray()
                // Giữ tối đa 300 bản dịch gần nhất.
                val batDau = maxOf(0, cu.length() - 299)
                for (i in batDau until cu.length()) {
                    val o = cu.optJSONObject(i) ?: continue
                    if (o.optString("khoa") != khoaBinhLuan) mang.put(o)
                }
                mang.put(
                    JSONObject()
                        .put("khoa", khoaBinhLuan)
                        .put("banDich", banDich)
                )
                tep.writeText(mang.toString(), Charsets.UTF_8)
            }
        }
    }

    private fun tepBanDich(boiCanh: Context) =
        File(boiCanh.filesDir, "bo-nho-dem-ban-dich.json")

    /** Bình luận đã lưu còn trong hạn 12 giờ hay không. */
    fun nhanXetConHan(boiCanh: Context, khoaPhim: String): Boolean = runCatching {
        val tep = tepNhanXet(boiCanh, khoaPhim)
        tep.exists() && System.currentTimeMillis() - tep.lastModified() < HAN_BINH_LUAN_MS
    }.getOrDefault(false)

    private fun tepNhanXet(boiCanh: Context, khoaPhim: String): File {
        val tenTep = khoaPhim.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".json"
        return File(File(boiCanh.filesDir, "bo-nho-dem-binh-luan"), tenTep)
    }

    // ---- Chuyển đổi Phim <-> JSON ----

    private fun phimThanhJson(phim: Phim): JSONObject {
        val o = JSONObject()
        o.put("khoa", phim.khoa)
        o.put("tenTiengViet", phim.tenTiengViet)
        o.put("tenGoc", phim.tenGoc)
        o.put("nam", phim.nam)
        o.put("loai", phim.loai)
        o.put("anhBia", phim.anhBia)
        o.put("anhNen", phim.anhNen)
        o.put("tapHienTai", phim.tapHienTai)
        o.put("tongSoTap", phim.tongSoTap)
        o.put("chatLuong", phim.chatLuong)
        o.put("ngonNgu", phim.ngonNgu)
        o.put("theLoai", JSONArray(phim.theLoai))
        o.put("quocGia", JSONArray(phim.quocGia))
        o.put("diemTmdb", phim.diemTmdb)
        o.put("luotChamTmdb", phim.luotChamTmdb)
        o.put("diemImdb", phim.diemImdb)
        o.put("luotChamImdb", phim.luotChamImdb)
        o.put("nguon", JSONArray(phim.nguon.toList()))
        o.put("capNhatLuc", phim.capNhatLuc)
        o.put("duongDanKkphim", phim.duongDanKkphim)
        o.put("moTa", phim.moTa)
        o.put("dienVien", JSONArray(phim.dienVien))
        o.put("daoDien", JSONArray(phim.daoDien))
        o.put("thoiLuong", phim.thoiLuong)
        o.put("trangThai", phim.trangThai)
        o.put("luotXemNguon", phim.luotXemNguon)
        o.put("hangMoveek", phim.hangMoveek)
        o.put("phanTramThichMoveek", phim.phanTramThichMoveek)
        o.put("luotDanhGiaMoveek", phim.luotDanhGiaMoveek)
        o.put("hangVieon", phim.hangVieon)
        o.put("diemVieon", phim.diemVieon)
        o.put("hangChophim", phim.hangChophim)
        o.put("hangMotphim", phim.hangMotphim)
        o.put("trangThaiGalaxy", phim.trangThaiGalaxy)
        o.put("diemGalaxy", phim.diemGalaxy)
        o.put("luotChamGalaxy", phim.luotChamGalaxy)
        o.put("ngayChieuGalaxy", phim.ngayChieuGalaxy)
        o.put("coTinHieuMoveek", phim.coTinHieuMoveek)
        o.put("coTinHieuVieon", phim.coTinHieuVieon)
        o.put("coTinHieuChophim", phim.coTinHieuChophim)
        o.put("coTinHieuMotphim", phim.coTinHieuMotphim)
        o.put("coTinHieuGalaxy", phim.coTinHieuGalaxy)
        o.put("maTmdb", phim.maTmdb)
        o.put("loaiTmdb", phim.loaiTmdb)
        return o
    }

    private fun jsonThanhPhim(o: JSONObject?): Phim? {
        if (o == null) return null
        val khoa = o.optString("khoa")
        val ten = o.optString("tenTiengViet")
        if (khoa.isBlank() || ten.isBlank()) return null
        fun danhSachChu(tenTruong: String): List<String> {
            val mang = o.optJSONArray(tenTruong) ?: return emptyList()
            return (0 until mang.length()).mapNotNull {
                mang.optString(it).trim().takeIf { s -> s.isNotBlank() }
            }
        }
        return Phim(
            khoa = khoa,
            tenTiengViet = ten,
            tenGoc = o.optString("tenGoc"),
            nam = o.optInt("nam", 0),
            loai = o.optString("loai", "Phim lẻ"),
            anhBia = o.optString("anhBia"),
            anhNen = o.optString("anhNen"),
            tapHienTai = o.optString("tapHienTai"),
            tongSoTap = o.optInt("tongSoTap", 0),
            chatLuong = o.optString("chatLuong"),
            ngonNgu = o.optString("ngonNgu"),
            theLoai = danhSachChu("theLoai"),
            quocGia = danhSachChu("quocGia"),
            diemTmdb = o.optDouble("diemTmdb", 0.0),
            luotChamTmdb = o.optInt("luotChamTmdb", 0),
            diemImdb = o.optDouble("diemImdb", 0.0),
            luotChamImdb = o.optInt("luotChamImdb", 0),
            nguon = danhSachChu("nguon").toSet(),
            capNhatLuc = o.optLong("capNhatLuc", 0L),
            duongDanKkphim = o.optString("duongDanKkphim"),
            moTa = o.optString("moTa"),
            dienVien = danhSachChu("dienVien"),
            daoDien = danhSachChu("daoDien"),
            thoiLuong = o.optString("thoiLuong"),
            trangThai = o.optString("trangThai"),
            luotXemNguon = o.optInt("luotXemNguon", 0),
            hangMoveek = o.optInt("hangMoveek", 0),
            phanTramThichMoveek = o.optInt("phanTramThichMoveek", 0),
            luotDanhGiaMoveek = o.optInt("luotDanhGiaMoveek", 0),
            hangVieon = o.optInt("hangVieon", 0),
            diemVieon = o.optDouble("diemVieon", 0.0),
            hangChophim = o.optInt("hangChophim", 0),
            hangMotphim = o.optInt("hangMotphim", 0),
            trangThaiGalaxy = o.optString("trangThaiGalaxy"),
            diemGalaxy = o.optDouble("diemGalaxy", 0.0),
            luotChamGalaxy = o.optInt("luotChamGalaxy", 0),
            ngayChieuGalaxy = o.optLong("ngayChieuGalaxy", 0L),
            coTinHieuMoveek = o.optBoolean("coTinHieuMoveek", false),
            coTinHieuVieon = o.optBoolean("coTinHieuVieon", false),
            coTinHieuChophim = o.optBoolean("coTinHieuChophim", false),
            coTinHieuMotphim = o.optBoolean("coTinHieuMotphim", false),
            coTinHieuGalaxy = o.optBoolean("coTinHieuGalaxy", false),
            maTmdb = o.optString("maTmdb"),
            loaiTmdb = o.optString("loaiTmdb")
        )
    }
}

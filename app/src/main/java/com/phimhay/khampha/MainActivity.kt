package com.phimhay.khampha

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.phimhay.khampha.data.NguonDuLieu
import com.phimhay.khampha.data.Phim
import com.phimhay.khampha.data.TrangThaiCaNhan
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

private val NenToi = Color(0xFF0E1116)
private val TheToi = Color(0xFF1A1F27)
private val Vang = Color(0xFFFFC53D)
private val ChuPhu = Color(0xFFB8C0CC)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Vang,
                    background = NenToi,
                    surface = TheToi,
                    onBackground = Color.White,
                    onSurface = Color.White
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = NenToi) {
                    UngDungPhimHay()
                }
            }
        }
    }
}

private enum class ManHinh(val nhan: String) {
    TRANG_CHU("Trang chủ"),
    XEP_HANG("Xếp hạng"),
    TIM_KIEM("Tìm kiếm"),
    CUA_TOI("Của tôi")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UngDungPhimHay() {
    val boiCanh = LocalContext.current
    val phamVi = rememberCoroutineScope()

    var manHinh by remember { mutableStateOf(ManHinh.TRANG_CHU) }
    var dangTai by remember { mutableStateOf(true) }
    var loiTai by remember { mutableStateOf("") }
    var danhSachPhim by remember { mutableStateOf<List<Phim>>(emptyList()) }
    var phimDangXem by remember { mutableStateOf<Phim?>(null) }

    val trangThaiCaNhan = remember { mutableStateMapOf<String, TrangThaiCaNhan>() }
    val diemCaNhan = remember { mutableStateMapOf<String, Int>() }
    val phimDaLuu = remember { mutableStateMapOf<String, Phim>() }

    LaunchedEffect(Unit) {
        docDuLieuCaNhan(boiCanh, trangThaiCaNhan, diemCaNhan, phimDaLuu)
    }

    fun taiDuLieu() {
        phamVi.launch {
            dangTai = true
            loiTai = ""
            runCatching { NguonDuLieu.taiTrangChu() }
                .onSuccess { ketQua ->
                    danhSachPhim = ketQua.danhSachPhim
                    if (ketQua.danhSachPhim.isEmpty()) {
                        loiTai = "Chưa lấy được dữ liệu phim. Hãy kiểm tra mạng rồi thử lại."
                    } else if (ketQua.nguonLoi.isNotEmpty()) {
                        loiTai = "Một số nguồn đang lỗi (${ketQua.nguonLoi.joinToString(", ")}), " +
                            "ứng dụng vẫn hiển thị dữ liệu từ nguồn còn lại."
                    }
                }
                .onFailure {
                    loiTai = "Không tải được dữ liệu. Hãy kiểm tra mạng rồi thử lại."
                }
            dangTai = false
        }
    }

    LaunchedEffect(Unit) { taiDuLieu() }

    fun doiTrangThai(phim: Phim, trangThai: TrangThaiCaNhan) {
        if (trangThaiCaNhan[phim.khoa] == trangThai) {
            trangThaiCaNhan.remove(phim.khoa)
        } else {
            trangThaiCaNhan[phim.khoa] = trangThai
            phimDaLuu[phim.khoa] = phim
        }
        luuDuLieuCaNhan(boiCanh, trangThaiCaNhan, diemCaNhan, phimDaLuu)
    }

    fun chamDiem(phim: Phim, diem: Int) {
        diemCaNhan[phim.khoa] = diem
        phimDaLuu[phim.khoa] = phim
        luuDuLieuCaNhan(boiCanh, trangThaiCaNhan, diemCaNhan, phimDaLuu)
    }

    val phimChiTiet = phimDangXem
    if (phimChiTiet != null) {
        ManHinhChiTiet(
            phimBanDau = phimChiTiet,
            trangThai = trangThaiCaNhan[phimChiTiet.khoa],
            diemCuaToi = diemCaNhan[phimChiTiet.khoa] ?: 0,
            khiQuayLai = { phimDangXem = null },
            khiDoiTrangThai = { doiTrangThai(phimChiTiet, it) },
            khiChamDiem = { chamDiem(phimChiTiet, it) }
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Phim Hay", fontWeight = FontWeight.Bold, fontSize = 22.sp)
                        Text(
                            "Phim nào đang được quan tâm tại Việt Nam?",
                            color = ChuPhu,
                            fontSize = 12.sp
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { taiDuLieu() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Tải lại dữ liệu")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NenToi)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = TheToi) {
                NavigationBarItem(
                    selected = manHinh == ManHinh.TRANG_CHU,
                    onClick = { manHinh = ManHinh.TRANG_CHU },
                    icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                    label = { Text(ManHinh.TRANG_CHU.nhan) }
                )
                NavigationBarItem(
                    selected = manHinh == ManHinh.XEP_HANG,
                    onClick = { manHinh = ManHinh.XEP_HANG },
                    icon = { Icon(Icons.Filled.Star, contentDescription = null) },
                    label = { Text(ManHinh.XEP_HANG.nhan) }
                )
                NavigationBarItem(
                    selected = manHinh == ManHinh.TIM_KIEM,
                    onClick = { manHinh = ManHinh.TIM_KIEM },
                    icon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    label = { Text(ManHinh.TIM_KIEM.nhan) }
                )
                NavigationBarItem(
                    selected = manHinh == ManHinh.CUA_TOI,
                    onClick = { manHinh = ManHinh.CUA_TOI },
                    icon = { Icon(Icons.Filled.Person, contentDescription = null) },
                    label = { Text(ManHinh.CUA_TOI.nhan) }
                )
            }
        },
        containerColor = NenToi
    ) { leTrong ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(leTrong)
        ) {
            when {
                dangTai && danhSachPhim.isEmpty() -> TrangThaiDangTai()
                danhSachPhim.isEmpty() && manHinh != ManHinh.CUA_TOI -> TrangThaiLoi(
                    thongBao = loiTai.ifBlank { "Chưa có dữ liệu phim." },
                    khiThuLai = { taiDuLieu() }
                )
                else -> when (manHinh) {
                    ManHinh.TRANG_CHU -> ManHinhTrangChu(
                        danhSachPhim = danhSachPhim,
                        thongBao = loiTai,
                        khiChonPhim = { phimDangXem = it }
                    )
                    ManHinh.XEP_HANG -> ManHinhXepHang(
                        danhSachPhim = danhSachPhim,
                        khiChonPhim = { phimDangXem = it }
                    )
                    ManHinh.TIM_KIEM -> ManHinhTimKiem(
                        phimGoiY = danhSachPhim,
                        khiChonPhim = { phimDangXem = it }
                    )
                    ManHinh.CUA_TOI -> ManHinhCuaToi(
                        phimDaLuu = phimDaLuu.values.toList(),
                        trangThaiCaNhan = trangThaiCaNhan,
                        diemCaNhan = diemCaNhan,
                        khiChonPhim = { phimDangXem = it }
                    )
                }
            }
        }
    }
}

@Composable
private fun TrangThaiDangTai() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(color = Vang)
        Spacer(Modifier.height(16.dp))
        Text("Đang tổng hợp phim từ nhiều nguồn…", color = ChuPhu)
    }
}

@Composable
private fun TrangThaiLoi(thongBao: String, khiThuLai: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Chưa tải được dữ liệu", fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Spacer(Modifier.height(8.dp))
        Text(thongBao, color = ChuPhu)
        Spacer(Modifier.height(16.dp))
        Button(onClick = khiThuLai) { Text("Thử lại") }
    }
}

@Composable
private fun ManHinhTrangChu(
    danhSachPhim: List<Phim>,
    thongBao: String,
    khiChonPhim: (Phim) -> Unit
) {
    val bayGio = System.currentTimeMillis()
    val quanTam = remember(danhSachPhim) {
        danhSachPhim.sortedByDescending { it.diemQuanTam(bayGio) }
    }
    val danhGiaCao = remember(danhSachPhim) {
        danhSachPhim.filter { it.diemChatLuong > 0 }
            .sortedByDescending { it.diemChatLuong }
    }
    val phimBo = remember(danhSachPhim) {
        danhSachPhim.filter { it.loai == "Phim bộ" }
            .sortedByDescending { it.capNhatLuc }
    }
    val phimLe = remember(danhSachPhim) {
        danhSachPhim.filter { it.loai == "Phim lẻ" }
            .sortedByDescending { it.capNhatLuc }
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        if (thongBao.isNotBlank()) {
            item {
                Text(
                    thongBao,
                    color = Vang,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
        }
        quanTam.firstOrNull()?.let { phimNoiBat ->
            item { ThePhimNoiBat(phimNoiBat) { khiChonPhim(phimNoiBat) } }
        }
        item { HangPhim("Đang được quan tâm tại Việt Nam", quanTam.take(15), khiChonPhim) }
        item { HangPhim("Đánh giá cao từ nhiều nguồn", danhGiaCao.take(15), khiChonPhim) }
        item { HangPhim("Phim bộ mới cập nhật tập", phimBo.take(15), khiChonPhim) }
        item { HangPhim("Phim lẻ mới cập nhật", phimLe.take(15), khiChonPhim) }
    }
}

@Composable
private fun ThePhimNoiBat(phim: Phim, khiBam: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10f)
            .clickable { khiBam() }
    ) {
        AsyncImage(
            model = phim.anhNen.ifBlank { phim.anhBia },
            contentDescription = "Ảnh phim ${phim.tenTiengViet}",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, NenToi.copy(alpha = 0.95f))
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
        ) {
            NhanNho("Đang được quan tâm nhất")
            Spacer(Modifier.height(6.dp))
            Text(
                phim.tenTiengViet,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                thongTinNgan(phim),
                color = ChuPhu,
                fontSize = 14.sp
            )
            Text(phim.lyDoHot, color = Vang, fontSize = 13.sp)
        }
    }
}

@Composable
private fun HangPhim(tieuDe: String, danhSach: List<Phim>, khiChonPhim: (Phim) -> Unit) {
    if (danhSach.isEmpty()) return
    Column {
        Text(
            tieuDe,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(danhSach, key = { it.khoa }) { phim ->
                ThePhimNho(phim) { khiChonPhim(phim) }
            }
        }
    }
}

@Composable
private fun ThePhimNho(phim: Phim, khiBam: () -> Unit) {
    Column(
        modifier = Modifier
            .width(128.dp)
            .clickable { khiBam() }
    ) {
        AsyncImage(
            model = phim.anhBia,
            contentDescription = "Áp phích phim ${phim.tenTiengViet}",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(128.dp)
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(10.dp))
                .background(TheToi)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            phim.tenTiengViet,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            "${phim.nam} • ${phim.tapHienTai}",
            color = ChuPhu,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (phim.diemChatLuong > 0) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Star,
                    contentDescription = null,
                    tint = Vang,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    "Điểm tổng hợp ${dinhDangDiem(phim.diemChatLuong / 10)}",
                    color = Vang,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun ManHinhXepHang(danhSachPhim: List<Phim>, khiChonPhim: (Phim) -> Unit) {
    var bangDangChon by remember { mutableStateOf(0) }
    val cacBang = listOf("Quan tâm tại Việt Nam", "Đánh giá cao", "Phim bộ", "Phim lẻ")
    val bayGio = System.currentTimeMillis()
    val danhSach = remember(danhSachPhim, bangDangChon) {
        when (bangDangChon) {
            0 -> danhSachPhim.sortedByDescending { it.diemQuanTam(bayGio) }
            1 -> danhSachPhim.filter { it.diemChatLuong > 0 }
                .sortedByDescending { it.diemChatLuong }
            2 -> danhSachPhim.filter { it.loai == "Phim bộ" }
                .sortedByDescending { it.diemQuanTam(bayGio) }
            else -> danhSachPhim.filter { it.loai == "Phim lẻ" }
                .sortedByDescending { it.diemQuanTam(bayGio) }
        }.take(50)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            cacBang.forEachIndexed { viTri, nhan ->
                FilterChip(
                    selected = bangDangChon == viTri,
                    onClick = { bangDangChon = viTri },
                    label = { Text(nhan) }
                )
            }
        }
        Text(
            "Xếp hạng dựa trên độ mới cập nhật, số nguồn Việt Nam cùng xuất hiện, " +
                "điểm TMDB và IMDb. Đây là tín hiệu tham khảo, không phải lượt xem chính thức.",
            color = ChuPhu,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(10.dp))
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(danhSach, key = { _, phim -> phim.khoa }) { viTri, phim ->
                DongXepHang(viTri + 1, phim) { khiChonPhim(phim) }
            }
        }
    }
}

@Composable
private fun DongXepHang(thuHang: Int, phim: Phim, khiBam: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { khiBam() },
        colors = CardDefaults.cardColors(containerColor = TheToi),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                thuHang.toString(),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = if (thuHang <= 3) Vang else ChuPhu,
                modifier = Modifier.width(40.dp)
            )
            AsyncImage(
                model = phim.anhBia,
                contentDescription = "Áp phích phim ${phim.tenTiengViet}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(52.dp)
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(NenToi)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    phim.tenTiengViet,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(thongTinNgan(phim), color = ChuPhu, fontSize = 13.sp)
                Text(phim.lyDoHot, color = Vang, fontSize = 12.sp)
            }
            if (phim.diemChatLuong > 0) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = Vang)
                    Text(dinhDangDiem(phim.diemChatLuong / 10), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ManHinhTimKiem(phimGoiY: List<Phim>, khiChonPhim: (Phim) -> Unit) {
    var tuKhoa by remember { mutableStateOf("") }
    var dangTim by remember { mutableStateOf(false) }
    var ketQua by remember { mutableStateOf<List<Phim>>(emptyList()) }
    var thongBao by remember { mutableStateOf("") }
    val phamVi = rememberCoroutineScope()

    fun thucHienTimKiem() {
        if (tuKhoa.isBlank()) return
        phamVi.launch {
            dangTim = true
            thongBao = ""
            runCatching { NguonDuLieu.timKiem(tuKhoa) }
                .onSuccess {
                    ketQua = it
                    if (it.isEmpty()) thongBao = "Không tìm thấy phim nào khớp với từ khóa này."
                }
                .onFailure { thongBao = "Tìm kiếm bị lỗi. Hãy kiểm tra mạng rồi thử lại." }
            dangTim = false
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = tuKhoa,
                onValueChange = { tuKhoa = it },
                label = { Text("Nhập tên phim tiếng Việt hoặc tên gốc") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(10.dp))
            Button(onClick = { thucHienTimKiem() }, enabled = !dangTim) {
                Text("Tìm")
            }
        }
        when {
            dangTim -> TrangThaiDangTai()
            thongBao.isNotBlank() -> Text(
                thongBao,
                color = ChuPhu,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            ketQua.isNotEmpty() -> LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(ketQua, key = { _, phim -> phim.khoa }) { viTri, phim ->
                    DongXepHang(viTri + 1, phim) { khiChonPhim(phim) }
                }
            }
            else -> Column {
                Text(
                    "Gợi ý đang được quan tâm",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(phimGoiY.take(15), key = { it.khoa }) { phim ->
                        DongXepHang(phimGoiY.indexOf(phim) + 1, phim) { khiChonPhim(phim) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ManHinhCuaToi(
    phimDaLuu: List<Phim>,
    trangThaiCaNhan: Map<String, TrangThaiCaNhan>,
    diemCaNhan: Map<String, Int>,
    khiChonPhim: (Phim) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Danh sách của tôi", fontWeight = FontWeight.Bold, fontSize = 22.sp)
            Text(
                "Dữ liệu cá nhân chỉ lưu trên máy này.",
                color = ChuPhu,
                fontSize = 13.sp
            )
        }
        if (phimDaLuu.isEmpty()) {
            item {
                Text(
                    "Bạn chưa lưu phim nào. Hãy mở một bộ phim rồi chọn Yêu thích, " +
                        "Muốn xem hoặc Đã xem.",
                    color = ChuPhu
                )
            }
        }
        items(phimDaLuu, key = { it.khoa }) { phim ->
            Column {
                DongXepHang(0, phim) { khiChonPhim(phim) }
                val trangThai = trangThaiCaNhan[phim.khoa]?.nhan
                val diem = diemCaNhan[phim.khoa]
                val chuThich = listOfNotNull(
                    trangThai,
                    diem?.let { "Điểm của tôi: $it/5 sao" }
                ).joinToString(" • ")
                if (chuThich.isNotBlank()) {
                    Text(chuThich, color = Vang, fontSize = 13.sp)
                }
            }
        }
        item {
            Spacer(Modifier.height(12.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = TheToi),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Nguồn dữ liệu", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Thông tin phim và tín hiệu cập nhật được tổng hợp từ KKPhim và NguonC. " +
                            "Điểm đánh giá lấy từ dữ liệu TMDB và IMDb đi kèm từng phim. " +
                            "Ứng dụng chỉ giúp khám phá và xếp hạng phim, không phát phim " +
                            "và không dẫn tới nơi xem không chính thức.",
                        color = ChuPhu,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "This product uses the TMDB API but is not endorsed or certified by TMDB.",
                        color = ChuPhu,
                        fontSize = 12.sp
                    )
                    Text(
                        "(Sản phẩm này sử dụng giao diện lập trình của TMDB nhưng không được " +
                            "TMDB chứng thực hay phê duyệt.)",
                        color = ChuPhu,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManHinhChiTiet(
    phimBanDau: Phim,
    trangThai: TrangThaiCaNhan?,
    diemCuaToi: Int,
    khiQuayLai: () -> Unit,
    khiDoiTrangThai: (TrangThaiCaNhan) -> Unit,
    khiChamDiem: (Int) -> Unit
) {
    var phim by remember(phimBanDau.khoa) { mutableStateOf(phimBanDau) }
    var dangTaiChiTiet by remember(phimBanDau.khoa) { mutableStateOf(true) }

    LaunchedEffect(phimBanDau.khoa) {
        phim = NguonDuLieu.layChiTiet(phimBanDau)
        dangTaiChiTiet = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Chi tiết phim", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = khiQuayLai) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Quay lại"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NenToi)
            )
        },
        containerColor = NenToi
    ) { leTrong ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(leTrong)
                .verticalScroll(rememberScrollState())
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                AsyncImage(
                    model = phim.anhNen.ifBlank { phim.anhBia },
                    contentDescription = "Ảnh phim ${phim.tenTiengViet}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, NenToi.copy(alpha = 0.92f))
                            )
                        )
                )
            }
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row {
                    AsyncImage(
                        model = phim.anhBia,
                        contentDescription = "Áp phích phim ${phim.tenTiengViet}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(104.dp)
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(TheToi)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            phim.tenTiengViet,
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (phim.tenGoc.isNotBlank() &&
                            !phim.tenGoc.equals(phim.tenTiengViet, ignoreCase = true)
                        ) {
                            Text("Tên gốc: ${phim.tenGoc}", color = ChuPhu, fontSize = 14.sp)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(thongTinNgan(phim), color = ChuPhu, fontSize = 14.sp)
                        if (phim.theLoai.isNotEmpty()) {
                            Text(
                                "Thể loại: ${phim.theLoai.joinToString(", ")}",
                                color = ChuPhu,
                                fontSize = 14.sp
                            )
                        }
                        if (phim.quocGia.isNotEmpty()) {
                            Text(
                                "Quốc gia: ${phim.quocGia.joinToString(", ")}",
                                color = ChuPhu,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
                Text("Điểm đánh giá", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (phim.diemChatLuong > 0) {
                        TheDiem("Điểm tổng hợp", dinhDangDiem(phim.diemChatLuong / 10), "Thang 10")
                    }
                    if (phim.diemTmdb > 0) {
                        TheDiem(
                            "Điểm TMDB",
                            dinhDangDiem(phim.diemTmdb),
                            "${dinhDangSo(phim.luotChamTmdb)} lượt chấm"
                        )
                    }
                    if (phim.diemImdb > 0) {
                        TheDiem(
                            "Điểm IMDb",
                            dinhDangDiem(phim.diemImdb),
                            "${dinhDangSo(phim.luotChamImdb)} lượt chấm"
                        )
                    }
                    if (phim.diemChatLuong == 0.0) {
                        Text("Chưa có đủ điểm đánh giá cho phim này.", color = ChuPhu)
                    }
                }

                Spacer(Modifier.height(18.dp))
                Text("Vì sao phim này đang được quan tâm?", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(6.dp))
                Text("• ${phim.lyDoHot}", color = ChuPhu)
                Text("• Nguồn đã ghi nhận: ${phim.nguon.joinToString(", ")}", color = ChuPhu)
                Text("• Tình trạng tập: ${phim.tapHienTai}" +
                    if (phim.tongSoTap > 0) " trên tổng ${phim.tongSoTap} tập" else "",
                    color = ChuPhu
                )
                if (phim.trangThai.isNotBlank()) {
                    Text("• Trạng thái: ${phim.trangThai}", color = ChuPhu)
                }
                if (phim.ngonNgu.isNotBlank()) {
                    Text("• Ngôn ngữ bản phát hành tại Việt Nam: ${phim.ngonNgu}", color = ChuPhu)
                }

                Spacer(Modifier.height(18.dp))
                Text("Nội dung phim", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(6.dp))
                when {
                    dangTaiChiTiet -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = Vang, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Đang tải nội dung tiếng Việt…", color = ChuPhu)
                    }
                    phim.moTa.isNotBlank() -> Text(phim.moTa, color = ChuPhu, lineHeight = 22.sp)
                    else -> Text("Chưa có mô tả tiếng Việt cho phim này.", color = ChuPhu)
                }

                if (phim.dienVien.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    Text("Diễn viên", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(phim.dienVien.joinToString(", "), color = ChuPhu)
                }
                if (phim.daoDien.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("Đạo diễn", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(phim.daoDien.joinToString(", "), color = ChuPhu)
                }

                Spacer(Modifier.height(20.dp))
                Text("Danh sách của tôi", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TrangThaiCaNhan.entries.forEach { muc ->
                        FilterChip(
                            selected = trangThai == muc,
                            onClick = { khiDoiTrangThai(muc) },
                            label = { Text(muc.nhan) },
                            leadingIcon = if (muc == TrangThaiCaNhan.YEU_THICH) {
                                {
                                    Icon(
                                        Icons.Filled.Favorite,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text("Điểm của tôi", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Row {
                    for (sao in 1..5) {
                        IconButton(onClick = { khiChamDiem(sao) }) {
                            Icon(
                                if (sao <= diemCuaToi) Icons.Filled.Star
                                else Icons.Filled.StarBorder,
                                contentDescription = "Chấm $sao sao",
                                tint = Vang,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }
                if (diemCuaToi > 0) {
                    Text("Bạn đã chấm phim này $diemCuaToi/5 sao.", color = ChuPhu)
                }
                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun TheDiem(nhan: String, diem: String, chuThich: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = TheToi),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(nhan, color = ChuPhu, fontSize = 12.sp)
            Text(diem, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Vang)
            Text(chuThich, color = ChuPhu, fontSize = 12.sp)
        }
    }
}

@Composable
private fun NhanNho(chu: String) {
    Surface(color = Vang, shape = RoundedCornerShape(999.dp)) {
        Text(
            chu,
            color = Color.Black,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

private fun thongTinNgan(phim: Phim): String {
    val cacMuc = mutableListOf<String>()
    if (phim.nam > 0) cacMuc += phim.nam.toString()
    cacMuc += phim.loai
    if (phim.tapHienTai.isNotBlank()) cacMuc += phim.tapHienTai
    if (phim.chatLuong.isNotBlank()) cacMuc += phim.chatLuong
    return cacMuc.joinToString(" • ")
}

private fun dinhDangDiem(diem: Double): String =
    String.format(Locale("vi", "VN"), "%.1f", diem)

private fun dinhDangSo(so: Int): String =
    String.format(Locale("vi", "VN"), "%,d", so)

// ---- Lưu dữ liệu cá nhân trên máy ----

private const val TEN_TEP_LUU = "du_lieu_ca_nhan"
private const val KHOA_DU_LIEU = "danh_sach_cua_toi"

private fun luuDuLieuCaNhan(
    boiCanh: Context,
    trangThaiCaNhan: Map<String, TrangThaiCaNhan>,
    diemCaNhan: Map<String, Int>,
    phimDaLuu: Map<String, Phim>
) {
    val mang = JSONArray()
    for ((khoa, phim) in phimDaLuu) {
        val o = JSONObject()
        o.put("khoa", khoa)
        o.put("tenTiengViet", phim.tenTiengViet)
        o.put("tenGoc", phim.tenGoc)
        o.put("nam", phim.nam)
        o.put("loai", phim.loai)
        o.put("anhBia", phim.anhBia)
        o.put("anhNen", phim.anhNen)
        o.put("tapHienTai", phim.tapHienTai)
        o.put("chatLuong", phim.chatLuong)
        o.put("ngonNgu", phim.ngonNgu)
        o.put("diemTmdb", phim.diemTmdb)
        o.put("luotChamTmdb", phim.luotChamTmdb)
        o.put("diemImdb", phim.diemImdb)
        o.put("luotChamImdb", phim.luotChamImdb)
        o.put("duongDanKkphim", phim.duongDanKkphim)
        o.put("trangThai", trangThaiCaNhan[khoa]?.name ?: "")
        o.put("diemCuaToi", diemCaNhan[khoa] ?: 0)
        mang.put(o)
    }
    boiCanh.getSharedPreferences(TEN_TEP_LUU, Context.MODE_PRIVATE)
        .edit()
        .putString(KHOA_DU_LIEU, mang.toString())
        .apply()
}

private fun docDuLieuCaNhan(
    boiCanh: Context,
    trangThaiCaNhan: MutableMap<String, TrangThaiCaNhan>,
    diemCaNhan: MutableMap<String, Int>,
    phimDaLuu: MutableMap<String, Phim>
) {
    val chuoi = boiCanh.getSharedPreferences(TEN_TEP_LUU, Context.MODE_PRIVATE)
        .getString(KHOA_DU_LIEU, null) ?: return
    runCatching {
        val mang = JSONArray(chuoi)
        for (i in 0 until mang.length()) {
            val o = mang.optJSONObject(i) ?: continue
            val khoa = o.optString("khoa")
            if (khoa.isBlank()) continue
            phimDaLuu[khoa] = Phim(
                khoa = khoa,
                tenTiengViet = o.optString("tenTiengViet"),
                tenGoc = o.optString("tenGoc"),
                nam = o.optInt("nam", 0),
                loai = o.optString("loai", "Phim lẻ"),
                anhBia = o.optString("anhBia"),
                anhNen = o.optString("anhNen"),
                tapHienTai = o.optString("tapHienTai"),
                tongSoTap = 0,
                chatLuong = o.optString("chatLuong"),
                ngonNgu = o.optString("ngonNgu"),
                theLoai = emptyList(),
                quocGia = emptyList(),
                diemTmdb = o.optDouble("diemTmdb", 0.0),
                luotChamTmdb = o.optInt("luotChamTmdb", 0),
                diemImdb = o.optDouble("diemImdb", 0.0),
                luotChamImdb = o.optInt("luotChamImdb", 0),
                nguon = setOf("Danh sách của tôi"),
                capNhatLuc = 0L,
                duongDanKkphim = o.optString("duongDanKkphim")
            )
            val tenTrangThai = o.optString("trangThai")
            TrangThaiCaNhan.entries.firstOrNull { it.name == tenTrangThai }
                ?.let { trangThaiCaNhan[khoa] = it }
            val diem = o.optInt("diemCuaToi", 0)
            if (diem > 0) diemCaNhan[khoa] = diem
        }
    }
}

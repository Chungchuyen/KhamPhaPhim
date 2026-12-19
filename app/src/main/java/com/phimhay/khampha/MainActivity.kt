package com.phimhay.khampha

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.ScrollState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.Coil
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.ImageRequest
import android.graphics.Bitmap
import com.phimhay.khampha.data.BoNhoDem
import com.phimhay.khampha.data.KetQuaNhanXet
import com.phimhay.khampha.data.NguonDuLieu
import com.phimhay.khampha.data.NhanXet
import com.phimhay.khampha.data.Phim
import com.phimhay.khampha.data.TrangThaiCaNhan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val NenToi = Color(0xFF0E1116)
private val HinhThe = RoundedCornerShape(12.dp)
private val HinhAnhLon = RoundedCornerShape(10.dp)
private val HinhAnhNho = RoundedCornerShape(8.dp)
private val HinhNhan = RoundedCornerShape(999.dp)
private val DoBongNoiBat = Brush.verticalGradient(
    listOf(Color.Transparent, Color(0xFF0E1116).copy(alpha = 0.95f))
)
private val DoBongChiTiet = Brush.verticalGradient(
    listOf(Color.Transparent, Color(0xFF0E1116).copy(alpha = 0.92f))
)
private val TheToi = Color(0xFF1A1F27)
private val Vang = Color(0xFFFFC53D)
private val ChuPhu = Color(0xFFB8C0CC)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Bộ nhớ đệm áp phích: RAM 25% + đĩa 128 MB để mở lại app
        // ảnh hiện ngay, cuộn danh sách không phải tải lại.
        Coil.setImageLoader(
            ImageLoader.Builder(this)
                .memoryCache {
                    MemoryCache.Builder(this)
                        .maxSizePercent(0.25)
                        .build()
                }
                .diskCache {
                    DiskCache.Builder()
                        .directory(cacheDir.resolve("bo-nho-dem-anh"))
                        .maxSizeBytes(128L * 1024 * 1024)
                        .build()
                }
                .crossfade(false)
                .build()
        )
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

/**
 * Toàn bộ danh sách hiển thị đã sắp xếp sẵn ở luồng nền.
 * Giao diện chỉ việc vẽ, không sắp xếp/tính điểm trên luồng chính nữa
 * (trước đây mỗi lần dữ liệu đổi là sắp xếp lại khoảng mười danh sách
 * ngay trong lúc vẽ, gây khựng rõ rệt).
 */
@Immutable
private class DuLieuHienThi(
    val phimNoiBat: Phim?,
    val nhanPhimNoiBat: String,
    val quanTam: List<Phim>,
    val topPhimLe: List<Phim>,
    val dangChieuRap: List<Phim>,
    val sapChieuRap: List<Phim>,
    val soiNoiChophim: List<Phim>,
    val thinhHanhMotphim: List<Phim>,
    val danhGiaCao: List<Phim>,
    val phimBoMoi: List<Phim>,
    val phimLeMoi: List<Phim>,
    val hoatHinhMoi: List<Phim>,
    val cacBangXepHang: List<List<Phim>>,
    val goiYTimKiem: List<Phim>
)

private fun tinhDuLieuHienThi(danhSachPhim: List<Phim>): DuLieuHienThi {
    val bayGio = System.currentTimeMillis()
    val namHienTai = java.time.LocalDate.now().year
    // Tính điểm quan tâm đúng một lần cho mỗi phim rồi mới sắp xếp,
    // thay vì tính lại trong từng phép so sánh.
    val diemTheoKhoa = HashMap<String, Double>(danhSachPhim.size)
    for (phim in danhSachPhim) {
        diemTheoKhoa[phim.khoa] = phim.diemQuanTam(bayGio, namHienTai)
    }
    fun sapTheoQuanTam(ds: List<Phim>): List<Phim> =
        ds.sortedByDescending { diemTheoKhoa[it.khoa] ?: 0.0 }
    val quanTam = sapTheoQuanTam(danhSachPhim)
    val phimLe = danhSachPhim.filter { it.loai == "Phim lẻ" }
    val phimBo = danhSachPhim.filter { it.loai == "Phim bộ" }
    val topPhimLe = sapTheoQuanTam(phimLe)
    val dauBang = quanTam.firstOrNull()
    val phimLeDau = topPhimLe.firstOrNull()
    val phimNoiBat = if (dauBang != null && phimLeDau != null &&
        dauBang.loai != "Phim lẻ" &&
        (diemTheoKhoa[phimLeDau.khoa] ?: 0.0) >= (diemTheoKhoa[dauBang.khoa] ?: 0.0) * 0.92
    ) phimLeDau else dauBang
    val danhGiaCao = danhSachPhim.filter { it.diemChatLuong > 0 }
        .sortedByDescending { it.diemChatLuong }
    return DuLieuHienThi(
        phimNoiBat = phimNoiBat,
        nhanPhimNoiBat = if (phimNoiBat?.khoa == dauBang?.khoa) {
            "Đang được quan tâm nhất"
        } else {
            "Phim lẻ đang được quan tâm nhất"
        },
        quanTam = quanTam.take(30),
        topPhimLe = topPhimLe.take(30),
        dangChieuRap = danhSachPhim.filter { it.trangThaiGalaxy == "Đang chiếu" }
            .sortedByDescending { it.luotChamGalaxy },
        sapChieuRap = danhSachPhim.filter { it.trangThaiGalaxy == "Sắp chiếu" }
            .sortedBy { if (it.ngayChieuGalaxy > 0) it.ngayChieuGalaxy else Long.MAX_VALUE }
            .take(30),
        soiNoiChophim = danhSachPhim.filter { it.hangChophim > 0 }
            .sortedBy { it.hangChophim },
        thinhHanhMotphim = danhSachPhim.filter { it.hangMotphim > 0 }
            .sortedBy { it.hangMotphim },
        danhGiaCao = danhGiaCao.take(30),
        phimBoMoi = phimBo.sortedByDescending { it.capNhatLuc }.take(30),
        phimLeMoi = phimLe.sortedByDescending { it.capNhatLuc }.take(30),
        hoatHinhMoi = danhSachPhim.filter { it.loai == "Hoạt hình" }
            .sortedByDescending { it.capNhatLuc }.take(30),
        cacBangXepHang = listOf(
            quanTam.take(100),
            topPhimLe.take(100),
            sapTheoQuanTam(phimBo).take(100),
            danhGiaCao.take(100)
        ),
        goiYTimKiem = quanTam.take(30)
    )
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

    // Vuốt ngang chuyển tab, đồng bộ với thanh điều hướng dưới.
    // derivedStateOf để việc vuốt trang không kéo theo vẽ lại toàn bộ
    // khung ứng dụng theo từng khung hình.
    val trangThaiTrang = rememberPagerState(pageCount = { ManHinh.entries.size })
    val manHinh by remember {
        derivedStateOf { ManHinh.entries[trangThaiTrang.currentPage] }
    }
    // Danh sách phim thô + dữ liệu hiển thị đã sắp xếp sẵn ở luồng nền.
    // Hiện ngay dữ liệu đã lưu trên máy (nếu có) rồi làm mới ở nền;
    // chỉ hiện màn hình chờ khi chưa có dữ liệu lưu nào.
    var danhSachPhim by remember { mutableStateOf<List<Phim>>(emptyList()) }
    var duLieuHienThi by remember { mutableStateOf<DuLieuHienThi?>(null) }
    var dangTai by remember { mutableStateOf(true) }
    var dangLamMoi by remember { mutableStateOf(false) }
    val thongBaoNgan = remember { SnackbarHostState() }
    var viecTaiDuLieu by remember { mutableStateOf<Job?>(null) }
    var loiTai by remember { mutableStateOf("") }
    val phimDangXem = remember { mutableStateOf<Phim?>(null) }
    // Hàm chọn phim cố định suốt đời ứng dụng: các màn hình con không
    // bị vẽ lại chỉ vì hàm xử lý bị tạo mới mỗi lần vẽ.
    val khiChonPhim: (Phim) -> Unit = remember { { phim -> phimDangXem.value = phim } }

    // Mọi trạng thái cuộn giữ ở cấp gốc ứng dụng: mở chi tiết phim
    // (màn hình danh sách tạm rời khỏi giao diện) rồi quay lại vẫn
    // đúng vị trí cuộn dọc từng tab và cuộn ngang từng hàng phim,
    // đồng thời không phải vẽ hai lớp màn hình chồng nhau như trước.
    val cuonTrangChu = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    val cuonTimKiem = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    val cuonCuaToi = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    val cuonHangPhim = remember { mutableMapOf<String, LazyListState>() }
    val cuonCacBang = remember { List(4) { LazyListState() } }
    var bangXepHangDangChon by rememberSaveable { mutableStateOf(0) }
    var tuKhoaTimKiem by rememberSaveable { mutableStateOf("") }
    val ketQuaTimKiem = remember { mutableStateOf<List<Phim>>(emptyList()) }
    val thongBaoTimKiem = remember { mutableStateOf("") }

    var khoaTmdb by remember {
        mutableStateOf(
            boiCanh.getSharedPreferences(TEN_TEP_LUU, Context.MODE_PRIVATE)
                .getString(KHOA_TMDB, "") ?: ""
        )
    }
    val trangThaiCaNhan = remember { mutableStateMapOf<String, TrangThaiCaNhan>() }
    val diemCaNhan = remember { mutableStateMapOf<String, Int>() }
    val phimDaLuu = remember { mutableStateMapOf<String, Phim>() }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            runCatching {
                docDuLieuCaNhan(boiCanh, trangThaiCaNhan, diemCaNhan, phimDaLuu)
                // Ghi lại ngay để dọn các phim cũ không còn trạng thái/điểm
                // cá nhân còn sót trong dữ liệu lưu của bản trước.
                luuDuLieuCaNhan(boiCanh, trangThaiCaNhan, diemCaNhan, phimDaLuu)
            }
        }
    }

    // Nhận danh sách phim mới: sắp xếp/tính điểm ở luồng nền rồi mới
    // đưa lên giao diện trong một lần cập nhật duy nhất.
    suspend fun nhanDanhSachPhimMoi(ds: List<Phim>) {
        val daTinh = withContext(Dispatchers.Default) { tinhDuLieuHienThi(ds) }
        danhSachPhim = ds
        duLieuHienThi = daTinh
    }

    fun taiDuLieu(laLamMoiThuCong: Boolean = false) {
        // Đang tải thì không chồng thêm yêu cầu; bấm nút tải lại vẫn
        // thấy phản hồi ngay bằng thông báo ngắn.
        if (viecTaiDuLieu?.isActive == true) {
            if (laLamMoiThuCong) {
                phamVi.launch {
                    thongBaoNgan.showSnackbar("Đang tải lại dữ liệu…")
                }
            }
            return
        }
        viecTaiDuLieu = phamVi.launch {
            if (laLamMoiThuCong) {
                dangLamMoi = true
                launch { thongBaoNgan.showSnackbar("Đang tải lại dữ liệu…") }
            }
            // Đã có dữ liệu lưu thì giữ nguyên màn hình, chỉ làm mới ở nền.
            if (danhSachPhim.isEmpty()) dangTai = true
            var thanhCong = false
            runCatching { NguonDuLieu.taiTrangChu() }
                .onSuccess { ketQua ->
                    if (ketQua.danhSachPhim.isNotEmpty()) {
                        thanhCong = true
                        nhanDanhSachPhimMoi(ketQua.danhSachPhim)
                        launch(Dispatchers.IO) {
                            BoNhoDem.luuDanhSachPhim(boiCanh, ketQua.danhSachPhim)
                        }
                        loiTai = if (ketQua.nguonLoi.isNotEmpty()) {
                            "Một số nguồn đang lỗi (${ketQua.nguonLoi.joinToString(", ")}), " +
                                "ứng dụng vẫn hiển thị dữ liệu từ nguồn còn lại."
                        } else ""
                    } else if (danhSachPhim.isEmpty()) {
                        loiTai = "Chưa lấy được dữ liệu phim. Hãy kiểm tra mạng rồi thử lại."
                    } else {
                        loiTai = "Chưa làm mới được dữ liệu, đang hiển thị dữ liệu đã lưu trên máy."
                    }
                }
                .onFailure {
                    loiTai = if (danhSachPhim.isEmpty()) {
                        "Không tải được dữ liệu. Hãy kiểm tra mạng rồi thử lại."
                    } else {
                        "Chưa làm mới được dữ liệu, đang hiển thị dữ liệu đã lưu trên máy."
                    }
                }
            dangTai = false
            if (laLamMoiThuCong) {
                dangLamMoi = false
                val gio = SimpleDateFormat("HH:mm", Locale("vi", "VN")).format(Date())
                thongBaoNgan.showSnackbar(
                    if (thanhCong) "Đã cập nhật lúc $gio"
                    else "Chưa tải lại được, đang giữ dữ liệu cũ. Hãy kiểm tra mạng."
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        // Hiện ngay dữ liệu đã lưu trên máy rồi mới làm mới ở nền.
        val duLieuLuu = withContext(Dispatchers.IO) {
            runCatching { BoNhoDem.docDanhSachPhim(boiCanh) }
                .getOrDefault(emptyList())
        }
        if (duLieuLuu.isNotEmpty() && danhSachPhim.isEmpty()) {
            nhanDanhSachPhimMoi(duLieuLuu)
            dangTai = false
        }
        taiDuLieu()
    }

    // Phim chỉ ở lại "Danh sách của tôi" khi còn trạng thái cá nhân
    // hoặc còn điểm cá nhân. Bỏ hết cả hai thì xóa khỏi danh sách đã lưu
    // ngay lập tức, và dữ liệu lưu trên máy cũng được dọn theo.
    fun donPhimNeuKhongConCaNhan(phim: Phim) {
        if (trangThaiCaNhan[phim.khoa] == null && (diemCaNhan[phim.khoa] ?: 0) <= 0) {
            phimDaLuu.remove(phim.khoa)
        }
    }

    fun luuCaNhanONen() {
        // Ghi tệp ở luồng nền, không chặn giao diện khi bấm yêu thích/chấm sao.
        val banTrangThai = HashMap(trangThaiCaNhan)
        val banDiem = HashMap(diemCaNhan)
        val banPhim = HashMap(phimDaLuu)
        phamVi.launch(Dispatchers.IO) {
            runCatching { luuDuLieuCaNhan(boiCanh, banTrangThai, banDiem, banPhim) }
        }
    }

    fun doiTrangThai(phim: Phim, trangThai: TrangThaiCaNhan) {
        if (trangThaiCaNhan[phim.khoa] == trangThai) {
            trangThaiCaNhan.remove(phim.khoa)
            donPhimNeuKhongConCaNhan(phim)
        } else {
            trangThaiCaNhan[phim.khoa] = trangThai
            phimDaLuu[phim.khoa] = phim
        }
        luuCaNhanONen()
    }

    fun chamDiem(phim: Phim, diem: Int) {
        if (diemCaNhan[phim.khoa] == diem) {
            // Bấm lại đúng số sao đang chấm là xóa điểm cá nhân.
            diemCaNhan.remove(phim.khoa)
            donPhimNeuKhongConCaNhan(phim)
        } else {
            diemCaNhan[phim.khoa] = diem
            phimDaLuu[phim.khoa] = phim
        }
        luuCaNhanONen()
    }

    // Vuốt từ cạnh màn hình hoặc bấm nút quay lại:
    // đang xem chi tiết phim thì trở về danh sách trước đó,
    // đang ở mục khác thì trở về Trang chủ,
    // chỉ khi đang ở Trang chủ mới thoát ứng dụng.
    BackHandler(enabled = phimDangXem.value != null) {
        phimDangXem.value = null
    }
    BackHandler(enabled = phimDangXem.value == null && manHinh != ManHinh.TRANG_CHU) {
        phamVi.launch { trangThaiTrang.animateScrollToPage(0) }
    }

    val phimChiTiet = phimDangXem.value
    if (phimChiTiet != null) {
        // Chi tiết phim thay thế hẳn màn hình danh sách (không phủ hai
        // lớp vẽ chồng nhau gây giật khi cuộn chi tiết). Vị trí cuộn
        // của danh sách vẫn được giữ ở cấp gốc nên quay lại đúng chỗ cũ.
        Surface(modifier = Modifier.fillMaxSize(), color = NenToi) {
            ManHinhChiTiet(
                phimBanDau = phimChiTiet,
                trangThai = trangThaiCaNhan[phimChiTiet.khoa],
                diemCuaToi = diemCaNhan[phimChiTiet.khoa] ?: 0,
                khiQuayLai = { phimDangXem.value = null },
                khiDoiTrangThai = { doiTrangThai(phimChiTiet, it) },
                khiChamDiem = { chamDiem(phimChiTiet, it) },
                khoaTmdb = khoaTmdb
            )
        }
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
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    NutTaiLai(
                        dangXoay = dangLamMoi || (dangTai && danhSachPhim.isNotEmpty()),
                        khiBam = { taiDuLieu(laLamMoiThuCong = true) }
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NenToi)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = TheToi) {
                NavigationBarItem(
                    selected = manHinh == ManHinh.TRANG_CHU,
                    onClick = { phamVi.launch { trangThaiTrang.animateScrollToPage(0) } },
                    icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                    label = { Text(ManHinh.TRANG_CHU.nhan) }
                )
                NavigationBarItem(
                    selected = manHinh == ManHinh.XEP_HANG,
                    onClick = { phamVi.launch { trangThaiTrang.animateScrollToPage(1) } },
                    icon = { Icon(Icons.Filled.Star, contentDescription = null) },
                    label = { Text(ManHinh.XEP_HANG.nhan) }
                )
                NavigationBarItem(
                    selected = manHinh == ManHinh.TIM_KIEM,
                    onClick = { phamVi.launch { trangThaiTrang.animateScrollToPage(2) } },
                    icon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    label = { Text(ManHinh.TIM_KIEM.nhan) }
                )
                NavigationBarItem(
                    selected = manHinh == ManHinh.CUA_TOI,
                    onClick = { phamVi.launch { trangThaiTrang.animateScrollToPage(3) } },
                    icon = { Icon(Icons.Filled.Person, contentDescription = null) },
                    label = { Text(ManHinh.CUA_TOI.nhan) }
                )
            }
        },
        snackbarHost = { SnackbarHost(thongBaoNgan) },
        containerColor = NenToi
    ) { leTrong ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(leTrong)
        ) {
            val duLieu = duLieuHienThi
            when {
                dangTai && duLieu == null -> TrangThaiDangTai()
                duLieu == null && manHinh != ManHinh.CUA_TOI -> TrangThaiLoi(
                    thongBao = loiTai.ifBlank { "Chưa có dữ liệu phim." },
                    khiThuLai = { taiDuLieu(laLamMoiThuCong = true) }
                )
                else -> HorizontalPager(
                    state = trangThaiTrang,
                    beyondViewportPageCount = 0,
                    modifier = Modifier.fillMaxSize()
                ) { trang ->
                    when (ManHinh.entries[trang]) {
                        ManHinh.TRANG_CHU -> if (duLieu != null) ManHinhTrangChu(
                            duLieu = duLieu,
                            thongBao = loiTai,
                            trangThaiCuon = cuonTrangChu,
                            cuonHangPhim = cuonHangPhim,
                            khiChonPhim = khiChonPhim
                        )
                        ManHinh.XEP_HANG -> if (duLieu != null) ManHinhXepHang(
                            cacBang = duLieu.cacBangXepHang,
                            bangDangChon = bangXepHangDangChon,
                            khiChonBang = { bangXepHangDangChon = it },
                            cuonCacBang = cuonCacBang,
                            khiChonPhim = khiChonPhim
                        )
                        ManHinh.TIM_KIEM -> ManHinhTimKiem(
                            phimGoiY = duLieu?.goiYTimKiem ?: emptyList(),
                            tuKhoa = tuKhoaTimKiem,
                            khiDoiTuKhoa = { tuKhoaTimKiem = it },
                            ketQua = ketQuaTimKiem.value,
                            khiCoKetQua = { ketQuaTimKiem.value = it },
                            thongBao = thongBaoTimKiem.value,
                            khiDoiThongBao = { thongBaoTimKiem.value = it },
                            trangThaiCuon = cuonTimKiem,
                            khiChonPhim = khiChonPhim
                        )
                        ManHinh.CUA_TOI -> ManHinhCuaToi(
                            phimDaLuu = phimDaLuu.values.toList(),
                            trangThaiCaNhan = trangThaiCaNhan,
                            diemCaNhan = diemCaNhan,
                            trangThaiCuon = cuonCuaToi,
                            khoaTmdb = khoaTmdb,
                            khiLuuKhoaTmdb = { khoaMoi ->
                                khoaTmdb = khoaMoi.trim()
                                boiCanh.getSharedPreferences(TEN_TEP_LUU, Context.MODE_PRIVATE)
                                    .edit()
                                    .putString(KHOA_TMDB, khoaTmdb)
                                    .apply()
                            },
                            khiChonPhim = khiChonPhim
                        )
                    }
                }
            }
        }
    }
}

/** Nút tải lại tách riêng: biểu tượng xoay không kéo theo vẽ lại cả màn hình. */
@Composable
private fun NutTaiLai(dangXoay: Boolean, khiBam: () -> Unit) {
    IconButton(onClick = khiBam) {
        if (dangXoay) {
            val chuyenDong = rememberInfiniteTransition(label = "xoayTaiLai")
            val gocXoay by chuyenDong.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(900, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "gocXoayTaiLai"
            )
            Icon(
                Icons.Filled.Refresh,
                contentDescription = "Đang tải lại dữ liệu",
                tint = Vang,
                modifier = Modifier.graphicsLayer { rotationZ = gocXoay }
            )
        } else {
            Icon(
                Icons.Filled.Refresh,
                contentDescription = "Tải lại dữ liệu"
            )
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
    duLieu: DuLieuHienThi,
    thongBao: String,
    trangThaiCuon: LazyListState,
    cuonHangPhim: MutableMap<String, LazyListState>,
    khiChonPhim: (Phim) -> Unit
) {
    // Mọi danh sách đã sắp xếp sẵn ở luồng nền, ở đây chỉ vẽ.
    LazyColumn(
        state = trangThaiCuon,
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        if (thongBao.isNotBlank()) {
            item(key = "thong-bao-nguon", contentType = "thong-bao") {
                Text(
                    thongBao,
                    color = Vang,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
        }
        duLieu.phimNoiBat?.let { phim ->
            item(key = "phim-noi-bat", contentType = "noi-bat") {
                ThePhimNoiBat(phim, nhanChinh = duLieu.nhanPhimNoiBat) {
                    khiChonPhim(phim)
                }
            }
        }
        // Khóa ổn định cho từng hàng: dữ liệu làm mới ở nền hoặc hàng
        // chiếu rạp xuất hiện/biến mất cũng không làm các hàng khác
        // mất vị trí cuộn ngang.
        item(key = "hang-quan-tam", contentType = "hang-phim") {
            HangPhim("Đang được quan tâm tại Việt Nam", duLieu.quanTam, cuonHangPhim, khiChonPhim)
        }
        item(key = "hang-top-phim-le", contentType = "hang-phim") {
            HangPhim("Top phim lẻ đang được quan tâm", duLieu.topPhimLe, cuonHangPhim, khiChonPhim)
        }
        if (duLieu.dangChieuRap.isNotEmpty()) {
            item(key = "hang-dang-chieu-rap", contentType = "hang-phim") {
                HangPhim("Đang chiếu rạp", duLieu.dangChieuRap, cuonHangPhim, khiChonPhim)
            }
        }
        if (duLieu.sapChieuRap.isNotEmpty()) {
            item(key = "hang-sap-chieu-rap", contentType = "hang-phim") {
                HangPhim("Sắp chiếu rạp", duLieu.sapChieuRap, cuonHangPhim, khiChonPhim)
            }
        }
        item(key = "hang-chophim", contentType = "hang-phim") {
            HangPhim("Sôi nổi trên Chophim", duLieu.soiNoiChophim, cuonHangPhim, khiChonPhim)
        }
        item(key = "hang-motphim", contentType = "hang-phim") {
            HangPhim("Thịnh hành trên MotPhim", duLieu.thinhHanhMotphim, cuonHangPhim, khiChonPhim)
        }
        item(key = "hang-danh-gia-cao", contentType = "hang-phim") {
            HangPhim("Đánh giá cao từ nhiều nguồn", duLieu.danhGiaCao, cuonHangPhim, khiChonPhim)
        }
        item(key = "hang-phim-bo", contentType = "hang-phim") {
            HangPhim("Phim bộ mới cập nhật tập", duLieu.phimBoMoi, cuonHangPhim, khiChonPhim)
        }
        item(key = "hang-phim-le-moi", contentType = "hang-phim") {
            HangPhim("Phim lẻ mới cập nhật", duLieu.phimLeMoi, cuonHangPhim, khiChonPhim)
        }
        item(key = "hang-hoat-hinh", contentType = "hang-phim") {
            HangPhim("Hoạt hình mới cập nhật", duLieu.hoatHinhMoi, cuonHangPhim, khiChonPhim)
        }
    }
}

/**
 * Ảnh phim tải bằng Coil với kích thước giải mã giới hạn đúng khung
 * hiển thị. Ảnh nhỏ dùng định dạng màu nhẹ để giảm bộ nhớ và tăng tốc
 * vẽ khi cuộn; ảnh lớn giữ chất lượng đầy đủ.
 */
@Composable
private fun AnhPhim(
    duongDan: String,
    moTa: String,
    modifier: Modifier = Modifier,
    rongPx: Int,
    caoPx: Int
) {
    val boiCanh = LocalContext.current
    val yeuCau = remember(duongDan, rongPx, caoPx) {
        ImageRequest.Builder(boiCanh)
            .data(duongDan)
            .size(rongPx, caoPx)
            .crossfade(false)
            .apply {
                if (rongPx <= 260) bitmapConfig(Bitmap.Config.RGB_565)
            }
            .build()
    }
    AsyncImage(
        model = yeuCau,
        contentDescription = moTa,
        contentScale = ContentScale.Crop,
        modifier = modifier.background(TheToi)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThePhimNoiBat(
    phim: Phim,
    nhanChinh: String = "Đang được quan tâm nhất",
    khiBam: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10f)
            .clickable { khiBam() }
    ) {
        AnhPhim(
            duongDan = phim.anhNen.ifBlank { phim.anhBia },
            moTa = "Ảnh phim ${phim.tenTiengViet}",
            modifier = Modifier.fillMaxSize(),
            rongPx = 640,
            caoPx = 400
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DoBongNoiBat)
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                maxItemsInEachRow = 2
            ) {
                NhanNho(nhanChinh)
                // Tối đa 2 nhãn tín hiệu quan trọng nhất, tránh nhãn bị
                // ép bề rộng phình to che mất ảnh nền.
                phim.nhanTinHieu.take(2).forEach { nhan -> NhanNho(nhan) }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                phim.tenTiengViet,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                phim.thongTinNgan,
                color = ChuPhu,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                phim.lyDoHot,
                color = Vang,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HangPhim(
    tieuDe: String,
    danhSach: List<Phim>,
    cuonHangPhim: MutableMap<String, LazyListState>,
    khiChonPhim: (Phim) -> Unit
) {
    if (danhSach.isEmpty()) return
    // Vị trí cuộn ngang từng hàng giữ ở cấp gốc ứng dụng theo tên hàng:
    // mở chi tiết rồi quay lại hay chuyển tab đều không về đầu hàng.
    val trangThaiCuonHang = remember(tieuDe) {
        cuonHangPhim.getOrPut(tieuDe) { LazyListState() }
    }
    Column {
        Text(
            tieuDe,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(10.dp))
        LazyRow(
            state = trangThaiCuonHang,
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                danhSach,
                key = { it.khoa },
                contentType = { "the-phim-nho" }
            ) { phim ->
                ThePhimNho(phim, khiChonPhim)
            }
        }
    }
}

@Composable
private fun ThePhimNho(phim: Phim, khiChonPhim: (Phim) -> Unit) {
    Column(
        modifier = Modifier
            .width(128.dp)
            .clickable { khiChonPhim(phim) }
    ) {
        AnhPhim(
            duongDan = phim.anhBia,
            moTa = "Áp phích phim ${phim.tenTiengViet}",
            modifier = Modifier
                .width(128.dp)
                .aspectRatio(2f / 3f)
                .clip(HinhAnhLon),
            rongPx = 192,
            caoPx = 288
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
                    "Điểm tổng hợp ${phim.diemTongHopChuoi}",
                    color = Vang,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
        }
        if (phim.nhanTinHieuChuoi.isNotEmpty()) {
            Text(
                phim.nhanTinHieuChuoi,
                color = Vang,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ManHinhXepHang(
    cacBang: List<List<Phim>>,
    bangDangChon: Int,
    khiChonBang: (Int) -> Unit,
    cuonCacBang: List<LazyListState>,
    khiChonPhim: (Phim) -> Unit
) {
    // Phim lẻ đặt ngay sau bảng quan tâm chung cho dễ thấy, dễ chọn.
    val tenCacBang = listOf("Quan tâm tại Việt Nam", "Phim lẻ", "Phim bộ", "Đánh giá cao")
    val danhSach = cacBang.getOrElse(bangDangChon) { emptyList() }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .horizontalScroll(
                    rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tenCacBang.forEachIndexed { viTri, nhan ->
                FilterChip(
                    selected = bangDangChon == viTri,
                    onClick = { khiChonBang(viTri) },
                    label = { Text(nhan) }
                )
            }
        }
        var moGhiChuDiem by rememberSaveable { mutableStateOf(false) }
        LazyColumn(
            state = cuonCacBang.getOrElse(bangDangChon) { cuonCacBang.first() },
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "ghi-chu-cach-tinh-diem", contentType = "ghi-chu") {
                // Ghi chú cách tính điểm thu gọn một dòng, nằm trong nội
                // dung cuộn nên kéo xuống là trôi đi, không cố định vướng mắt.
                Column {
                    FilterChip(
                        selected = moGhiChuDiem,
                        onClick = { moGhiChuDiem = !moGhiChuDiem },
                        label = {
                            Text(if (moGhiChuDiem) "Ẩn cách tính điểm" else "Cách tính điểm")
                        }
                    )
                    if (moGhiChuDiem) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Điểm quan tâm tại Việt Nam gồm: Moveek 26% (Top tuần), " +
                                "VieON 20% (Top 10), KKPhim và NguonC 34% (độ mới của năm " +
                                "phát hành, tập mới, độ mới cập nhật, số nguồn cùng xuất " +
                                "hiện, điểm TMDB/IMDb), Galaxy Cinema 12% (đang/sắp chiếu " +
                                "rạp, điểm và lượt chấm khán giả), Chophim 5% (Top 10 phim " +
                                "bộ hôm nay), MotPhim 3% (Top thịnh hành). Phim cũ bị trừ " +
                                "điểm mạnh trừ khi có tín hiệu thật từ Moveek/VieON/Galaxy " +
                                "Cinema. Nguồn nào lỗi thì " +
                                "trọng số tự chia lại. Đây là tín hiệu tham khảo, không phải " +
                                "lượt xem chính thức.",
                            color = ChuPhu,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                }
            }
            itemsIndexed(
                danhSach,
                key = { _, phim -> phim.khoa },
                contentType = { _, _ -> "dong-xep-hang" }
            ) { viTri, phim ->
                DongXepHang(viTri + 1, phim, khiChonPhim = khiChonPhim)
            }
        }
    }
}

@Composable
private fun DongXepHang(
    thuHang: Int,
    phim: Phim,
    chuThichCaNhan: String = "",
    khiChonPhim: (Phim) -> Unit
) {
    // Khung nhẹ thay cho Card nhiều lớp: cuộn danh sách dài mượt hơn.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HinhThe)
            .background(TheToi)
            .clickable { khiChonPhim(phim) }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (thuHang > 0) {
            Text(
                thuHang.toString(),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = if (thuHang <= 3) Vang else ChuPhu,
                modifier = Modifier.width(40.dp)
            )
        }
        AnhPhim(
            duongDan = phim.anhBia,
            moTa = "Áp phích phim ${phim.tenTiengViet}",
            modifier = Modifier
                .width(52.dp)
                .aspectRatio(2f / 3f)
                .clip(HinhAnhNho),
            rongPx = 120,
            caoPx = 180
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                phim.tenTiengViet,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                phim.thongTinNgan,
                color = ChuPhu,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (chuThichCaNhan.isNotBlank()) {
                Text(
                    chuThichCaNhan,
                    color = Vang,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                phim.lyDoHot,
                color = Vang,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (phim.nhanTinHieuChuoi.isNotEmpty()) {
                Text(
                    phim.nhanTinHieuChuoi,
                    color = Vang,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (phim.diemChatLuong > 0) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.Star, contentDescription = null, tint = Vang)
                Text(phim.diemTongHopChuoi, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ManHinhTimKiem(
    phimGoiY: List<Phim>,
    tuKhoa: String,
    khiDoiTuKhoa: (String) -> Unit,
    ketQua: List<Phim>,
    khiCoKetQua: (List<Phim>) -> Unit,
    thongBao: String,
    khiDoiThongBao: (String) -> Unit,
    trangThaiCuon: LazyListState,
    khiChonPhim: (Phim) -> Unit
) {
    var dangTim by remember { mutableStateOf(false) }
    val phamVi = rememberCoroutineScope()

    fun thucHienTimKiem() {
        if (tuKhoa.isBlank()) return
        phamVi.launch {
            dangTim = true
            khiDoiThongBao("")
            runCatching { NguonDuLieu.timKiem(tuKhoa) }
                .onSuccess {
                    khiCoKetQua(it)
                    if (it.isEmpty()) {
                        khiDoiThongBao("Không tìm thấy phim nào khớp với từ khóa này.")
                    }
                }
                .onFailure {
                    khiDoiThongBao("Tìm kiếm bị lỗi. Hãy kiểm tra mạng rồi thử lại.")
                }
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
                onValueChange = khiDoiTuKhoa,
                label = {
                    Text(
                        "Nhập tên phim",
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                placeholder = {
                    Text(
                        "Tên tiếng Việt hoặc tên gốc",
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                textStyle = TextStyle(fontSize = 15.sp),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(10.dp))
            Button(onClick = { thucHienTimKiem() }, enabled = !dangTim) {
                Text("Tìm", fontSize = 14.sp, maxLines = 1)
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
                state = trangThaiCuon,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(
                    ketQua,
                    key = { _, phim -> phim.khoa },
                    contentType = { _, _ -> "dong-xep-hang" }
                ) { viTri, phim ->
                    DongXepHang(viTri + 1, phim, khiChonPhim = khiChonPhim)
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
                    state = trangThaiCuon,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(
                        phimGoiY,
                        key = { _, phim -> phim.khoa },
                        contentType = { _, _ -> "dong-xep-hang" }
                    ) { viTri, phim ->
                        DongXepHang(viTri + 1, phim, khiChonPhim = khiChonPhim)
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
    trangThaiCuon: LazyListState,
    khoaTmdb: String,
    khiLuuKhoaTmdb: (String) -> Unit,
    khiChonPhim: (Phim) -> Unit
) {
    // Chỉ hiện phim còn trạng thái cá nhân hoặc còn điểm cá nhân.
    // Lớp lọc này cũng dọn luôn dữ liệu cũ từ bản trước còn sót lại.
    val phimConCaNhan = phimDaLuu.filter { phim ->
        trangThaiCaNhan[phim.khoa] != null || (diemCaNhan[phim.khoa] ?: 0) > 0
    }
    LazyColumn(
        state = trangThaiCuon,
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
        if (phimConCaNhan.isEmpty()) {
            item {
                Text(
                    "Bạn chưa lưu phim nào. Hãy mở một bộ phim rồi chọn Yêu thích, " +
                        "Muốn xem hoặc Đã xem.",
                    color = ChuPhu
                )
            }
        }
        items(phimConCaNhan, key = { it.khoa }, contentType = { "dong-xep-hang" }) { phim ->
            val trangThai = trangThaiCaNhan[phim.khoa]?.nhan
            val diem = diemCaNhan[phim.khoa]?.takeIf { it > 0 }
            val chuThich = listOfNotNull(
                trangThai,
                diem?.let { "Điểm của tôi: $it/5 sao" }
            ).joinToString(" • ")
            // Nhãn cá nhân nằm ngay trong thẻ, dưới tên phim của chính phim đó.
            DongXepHang(0, phim, chuThichCaNhan = chuThich, khiChonPhim = khiChonPhim)
        }
        item {
            Spacer(Modifier.height(12.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = TheToi),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = HinhThe
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Nhận xét quốc tế từ TMDB",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Bình luận tiếng Việt từ VieON và MoMo luôn hiển thị sẵn. " +
                            "Để xem thêm nhận xét của người xem quốc tế trên TMDB " +
                            "(dịch tự động sang tiếng Việt), hãy dán khóa TMDB " +
                            "miễn phí của bạn vào đây. Lấy khóa tại " +
                            "themoviedb.org/settings/api sau khi tạo tài khoản TMDB. " +
                            "Khóa chỉ lưu trên máy này, không gửi đi nơi khác " +
                            "ngoài TMDB khi tải nhận xét.",
                        color = ChuPhu,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    val boiCanhCuaToi = LocalContext.current
                    val phamViCuaToi = rememberCoroutineScope()
                    val tepLuu = remember {
                        boiCanhCuaToi.getSharedPreferences(TEN_TEP_LUU, Context.MODE_PRIVATE)
                    }
                    var khoaDangNhap by remember(khoaTmdb) { mutableStateOf(khoaTmdb) }
                    var dangKiemTraKhoa by remember { mutableStateOf(false) }
                    var trangThaiKhoa by remember {
                        mutableStateOf(tepLuu.getString(KHOA_TRANG_THAI_TMDB, "") ?: "")
                    }
                    var thongBaoKhoa by remember {
                        mutableStateOf(tepLuu.getString(KHOA_THONG_BAO_TMDB, "") ?: "")
                    }

                    fun ghiTrangThaiKhoa(trangThai: String, thongBao: String) {
                        trangThaiKhoa = trangThai
                        thongBaoKhoa = thongBao
                        tepLuu.edit()
                            .putString(KHOA_TRANG_THAI_TMDB, trangThai)
                            .putString(KHOA_THONG_BAO_TMDB, thongBao)
                            .apply()
                    }

                    fun kiemTraVaLuuKhoa(khoa: String) {
                        val khoaSach = khoa.trim()
                        khiLuuKhoaTmdb(khoaSach)
                        if (khoaSach.isBlank()) {
                            ghiTrangThaiKhoa("", "Đã xóa khóa TMDB.")
                            return
                        }
                        dangKiemTraKhoa = true
                        ghiTrangThaiKhoa("dang_kiem_tra", "Đang kiểm tra khóa với TMDB…")
                        phamViCuaToi.launch {
                            val ketQua = NguonDuLieu.kiemTraKhoaTmdb(khoaSach)
                            dangKiemTraKhoa = false
                            ghiTrangThaiKhoa(
                                if (ketQua.hopLe) "hop_le" else "khong_hop_le",
                                ketQua.thongBao
                            )
                        }
                    }

                    // Khóa đã lưu từ bản trước mà chưa từng kiểm chứng:
                    // tự kiểm tra một lần khi mở mục này.
                    LaunchedEffect(khoaTmdb) {
                        if (khoaTmdb.isNotBlank() && trangThaiKhoa.isBlank() &&
                            !dangKiemTraKhoa
                        ) {
                            kiemTraVaLuuKhoa(khoaTmdb)
                        }
                    }

                    if (khoaTmdb.isNotBlank()) {
                        Text(
                            "Khóa đã lưu: " + cheKhoa(khoaTmdb),
                            color = ChuPhu,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    OutlinedTextField(
                        value = khoaDangNhap,
                        onValueChange = { khoaDangNhap = it },
                        label = {
                            Text(
                                "Khóa TMDB của bạn",
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        placeholder = {
                            Text(
                                "Dán khóa vào đây",
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        textStyle = TextStyle(fontSize = 14.sp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { kiemTraVaLuuKhoa(khoaDangNhap) },
                        enabled = !dangKiemTraKhoa,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (dangKiemTraKhoa) {
                            CircularProgressIndicator(
                                color = Color.Black,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            when {
                                dangKiemTraKhoa -> "Đang kiểm tra khóa…"
                                khoaTmdb.isNotBlank() -> "Lưu và kiểm tra lại khóa"
                                else -> "Lưu và kiểm tra khóa"
                            },
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (khoaTmdb.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                khoaDangNhap = ""
                                kiemTraVaLuuKhoa("")
                            },
                            enabled = !dangKiemTraKhoa,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Xóa khóa TMDB", fontSize = 14.sp)
                        }
                    }
                    if (thongBaoKhoa.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            thongBaoKhoa,
                            color = when (trangThaiKhoa) {
                                "hop_le" -> Color(0xFF7BD88F)
                                "khong_hop_le" -> Color(0xFFFF8A80)
                                else -> Vang
                            },
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(12.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = TheToi),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = HinhThe
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Nguồn dữ liệu", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Thông tin phim và tín hiệu cập nhật được tổng hợp từ KKPhim " +
                            "(phim bộ, phim lẻ, hoạt hình, chương trình truyền hình) và NguonC. " +
                            "Tín hiệu quan tâm chính thống lấy từ bảng Top tuần của Moveek, " +
                            "Top 10 của VieON và danh sách phim đang chiếu/sắp chiếu rạp của " +
                            "Galaxy Cinema; tín hiệu bổ sung lấy từ Top 10 phim bộ hôm nay " +
                            "của Chophim và Top thịnh hành của MotPhim (chỉ dùng thứ hạng, " +
                            "không lấy liên kết xem hay đặt vé). Điểm đánh giá lấy từ dữ liệu " +
                            "TMDB và IMDb đi kèm từng phim, cùng điểm khán giả VieON và " +
                            "Galaxy Cinema khi có. " +
                            "Bình luận người xem lấy từ trang phim công khai của VieON và MoMo Cinema; " +
                            "nhận xét quốc tế lấy từ TMDB khi bạn nhập khóa của mình và từ Kitsu " +
                            "đối với phim hoạt hình Nhật Bản, bản dịch tự động sang tiếng Việt " +
                            "kèm nhãn rõ ràng và nút xem bản gốc. " +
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ManHinhChiTiet(
    phimBanDau: Phim,
    trangThai: TrangThaiCaNhan?,
    diemCuaToi: Int,
    khiQuayLai: () -> Unit,
    khiDoiTrangThai: (TrangThaiCaNhan) -> Unit,
    khiChamDiem: (Int) -> Unit,
    khoaTmdb: String
) {
    var phim by remember(phimBanDau.khoa) { mutableStateOf(phimBanDau) }
    var dangTaiChiTiet by remember(phimBanDau.khoa) { mutableStateOf(true) }
    val boiCanhChiTiet = LocalContext.current
    // Hiện ngay bình luận đã lưu trên máy (nếu có), tải mới ở nền.
    // Đọc tệp trên luồng nền để mở chi tiết không bị giật.
    var ketQuaNhanXet by remember(phimBanDau.khoa) {
        mutableStateOf<KetQuaNhanXet?>(null)
    }

    LaunchedEffect(phimBanDau.khoa) {
        phim = runCatching { NguonDuLieu.layChiTiet(phimBanDau) }
            .getOrDefault(phimBanDau)
        dangTaiChiTiet = false
    }
    // Nhận xét tải lười riêng, hiện dần theo từng nguồn, không chặn
    // phần chi tiết còn lại. Có bản lưu còn hạn 12 giờ và khóa TMDB
    // không đổi thì dùng luôn, khỏi tải lại.
    LaunchedEffect(phimBanDau.khoa, khoaTmdb) {
        val banLuu = withContext(Dispatchers.IO) {
            runCatching { BoNhoDem.docNhanXet(boiCanhChiTiet, phimBanDau.khoa) }
                .getOrNull()
        }
        if (banLuu != null && ketQuaNhanXet == null) {
            ketQuaNhanXet = banLuu
        }
        val conHan = withContext(Dispatchers.IO) {
            BoNhoDem.nhanXetConHan(boiCanhChiTiet, phimBanDau.khoa)
        }
        if (banLuu != null && conHan &&
            banLuu.daCoKhoaTmdb == khoaTmdb.isNotBlank()
        ) {
            ketQuaNhanXet = banLuu.copy(dangTaiThem = false)
            return@LaunchedEffect
        }
        val ketQuaCuoi = runCatching {
            NguonDuLieu.layNhanXet(phimBanDau, khoaTmdb) { ketQuaDan ->
                // Giữ bình luận đã lưu nếu lần tải này chưa có gì mới.
                if (ketQuaDan.danhSach.isNotEmpty() || banLuu == null) {
                    ketQuaNhanXet = ketQuaDan
                }
            }
        }.getOrElse {
            KetQuaNhanXet(daCoKhoaTmdb = khoaTmdb.isNotBlank(), coLoiMang = true)
        }
        if (ketQuaCuoi.danhSach.isNotEmpty()) {
            ketQuaNhanXet = ketQuaCuoi
            withContext(Dispatchers.IO) {
                BoNhoDem.luuNhanXet(boiCanhChiTiet, phimBanDau.khoa, ketQuaCuoi)
            }
        } else if (banLuu != null) {
            ketQuaNhanXet = banLuu.copy(dangTaiThem = false)
        } else {
            ketQuaNhanXet = ketQuaCuoi
        }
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
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = leTrong
        ) {
          item(key = "anh-nen-chi-tiet", contentType = "anh-nen") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                AnhPhim(
                    duongDan = phim.anhNen.ifBlank { phim.anhBia },
                    moTa = "Ảnh phim ${phim.tenTiengViet}",
                    modifier = Modifier.fillMaxSize(),
                    rongPx = 640,
                    caoPx = 360
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(DoBongChiTiet)
                )
            }
          }
          item(key = "thong-tin-chi-tiet", contentType = "thong-tin") {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row {
                    AnhPhim(
                        duongDan = phim.anhBia,
                        moTa = "Áp phích phim ${phim.tenTiengViet}",
                        modifier = Modifier
                            .width(104.dp)
                            .aspectRatio(2f / 3f)
                            .clip(HinhAnhLon),
                        rongPx = 240,
                        caoPx = 360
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
                        Text(phim.thongTinNgan, color = ChuPhu, fontSize = 14.sp)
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
                        if (phim.thoiLuong.isNotBlank()) {
                            Text(
                                "Thời lượng: ${phim.thoiLuong}",
                                color = ChuPhu,
                                fontSize = 14.sp
                            )
                        }
                        if (phim.nhanTinHieu.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                maxItemsInEachRow = 2
                            ) {
                                phim.nhanTinHieu.forEach { nhan -> NhanNho(nhan) }
                            }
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
                        TheDiem("Điểm tổng hợp", phim.diemTongHopChuoi, "Thang 10")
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
                    if (phim.hangMoveek > 0) {
                        if (phim.phanTramThichMoveek > 0) {
                            TheDiem(
                                "Khán giả Moveek thích",
                                "${phim.phanTramThichMoveek}%",
                                if (phim.luotDanhGiaMoveek > 0) {
                                    "${dinhDangSo(phim.luotDanhGiaMoveek)} lượt đánh giá"
                                } else {
                                    "Top tuần Moveek #${phim.hangMoveek}"
                                }
                            )
                        } else {
                            TheDiem(
                                "Moveek",
                                "#${phim.hangMoveek}",
                                "Top tuần này"
                            )
                        }
                    }
                    if (phim.diemVieon > 0 || phim.hangVieon > 0) {
                        TheDiem(
                            "Điểm VieON",
                            if (phim.diemVieon > 0) dinhDangDiem(phim.diemVieon) else "#${phim.hangVieon}",
                            when {
                                phim.diemVieon > 0 && phim.hangVieon > 0 ->
                                    "Thang 5 • Top 10 VieON #${phim.hangVieon}"
                                phim.diemVieon > 0 -> "Thang 5"
                                else -> "Top 10 VieON"
                            }
                        )
                    }
                    if (phim.diemGalaxy > 0 || phim.trangThaiGalaxy.isNotBlank()) {
                        TheDiem(
                            "Điểm Galaxy Cinema",
                            if (phim.diemGalaxy > 0) {
                                dinhDangDiem(phim.diemGalaxy)
                            } else {
                                phim.trangThaiGalaxy
                            },
                            when {
                                phim.diemGalaxy > 0 && phim.luotChamGalaxy > 0 ->
                                    "${dinhDangSo(phim.luotChamGalaxy)} lượt chấm • " +
                                        "${phim.trangThaiGalaxy} tại rạp"
                                phim.diemGalaxy > 0 -> "Thang 10 • ${phim.trangThaiGalaxy} tại rạp"
                                else -> "Tại rạp Galaxy Cinema"
                            }
                        )
                    }
                    if (phim.diemChatLuong == 0.0 && phim.hangMoveek == 0 &&
                        phim.hangVieon == 0 && phim.diemVieon == 0.0 &&
                        phim.diemGalaxy == 0.0 && phim.trangThaiGalaxy.isBlank()
                    ) {
                        Text("Chưa có đủ điểm đánh giá cho phim này.", color = ChuPhu)
                    }
                }

                Spacer(Modifier.height(20.dp))
            }
          }
          item(key = "binh-luan-chi-tiet", contentType = "binh-luan") {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                MucNhanXetNguoiXem(phim = phim, ketQua = ketQuaNhanXet)
            }
          }
          item(key = "phan-con-lai-chi-tiet", contentType = "thong-tin") {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(18.dp))
                Text("Vì sao phim này đang được quan tâm?", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(6.dp))
                Text("• ${phim.lyDoHot}", color = ChuPhu)
                phim.nhanTinHieu.forEach { nhan ->
                    Text("• $nhan", color = ChuPhu)
                }
                Text(
                    "• Điểm quan tâm tại Việt Nam: " +
                        "${dinhDangDiem(phim.diemQuanTam(System.currentTimeMillis()))}/100",
                    color = ChuPhu
                )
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
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                                Icons.Filled.Star,
                                contentDescription = "Chấm $sao sao",
                                tint = if (sao <= diemCuaToi) {
                                    Vang
                                } else {
                                    ChuPhu.copy(alpha = 0.35f)
                                },
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }
                if (diemCuaToi > 0) {
                    Text(
                        "Bạn đã chấm phim này $diemCuaToi/5 sao. " +
                            "Bấm lại đúng số sao đó để xóa điểm.",
                        color = ChuPhu
                    )
                }
                Spacer(Modifier.height(32.dp))
            }
          }
        }
    }
}

@Composable
private fun MucNhanXetNguoiXem(phim: Phim, ketQua: KetQuaNhanXet?) {
    var soHienThi by remember(phim.khoa) { mutableStateOf(5) }
    val boiCanhNhanXet = LocalContext.current
    val phamViNhanXet = rememberCoroutineScope()
    // Bản dịch theo mã bình luận, trạng thái đang dịch và dịch lỗi.
    val banDichTheoKhoa = remember(phim.khoa) {
        mutableStateMapOf<String, String>()
    }
    val dangDichTheoKhoa = remember(phim.khoa) {
        mutableStateMapOf<String, Boolean>()
    }
    val loiDichTheoKhoa = remember(phim.khoa) {
        mutableStateMapOf<String, Boolean>()
    }

    fun canDich(nhanXet: NhanXet): Boolean =
        (nhanXet.nguon == "TMDB" || nhanXet.nguon == "Kitsu") &&
            !nhanXet.laBanDich

    fun dichMotBinhLuan(nhanXet: NhanXet) {
        if (!canDich(nhanXet) || banDichTheoKhoa.containsKey(nhanXet.khoa) ||
            dangDichTheoKhoa[nhanXet.khoa] == true
        ) return
        dangDichTheoKhoa[nhanXet.khoa] = true
        loiDichTheoKhoa.remove(nhanXet.khoa)
        phamViNhanXet.launch {
            val daLuu = withContext(Dispatchers.IO) {
                runCatching { BoNhoDem.docBanDich(boiCanhNhanXet, nhanXet.khoa) }
                    .getOrNull()
            }
            val banDich = daLuu ?: runCatching {
                NguonDuLieu.dichNhanXet(nhanXet.noiDungGoc)
            }.getOrNull()
            if (!banDich.isNullOrBlank()) {
                banDichTheoKhoa[nhanXet.khoa] = banDich
                withContext(Dispatchers.IO) {
                    BoNhoDem.luuBanDich(boiCanhNhanXet, nhanXet.khoa, banDich)
                }
            } else {
                loiDichTheoKhoa[nhanXet.khoa] = true
            }
            dangDichTheoKhoa.remove(nhanXet.khoa)
        }
    }

    // Dịch mọi bình luận quốc tế sắp hiển thị, kể cả khi bấm
    // "Xem thêm bình luận" (soHienThi tăng thì hiệu ứng chạy lại).
    val cacKhoaHienThi = ketQua?.danhSach?.take(soHienThi)
        ?.map { it.khoa }?.joinToString(",") ?: ""
    LaunchedEffect(cacKhoaHienThi) {
        ketQua?.danhSach?.take(soHienThi)?.forEach { dichMotBinhLuan(it) }
    }
    Text(
        "Người xem nói gì về phim này?",
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp
    )
    Spacer(Modifier.height(8.dp))
    when {
        ketQua == null -> Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(color = Vang, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Đang tải bình luận của người xem…", color = ChuPhu)
        }
        ketQua.danhSach.isEmpty() && ketQua.dangTaiThem -> Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(color = Vang, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Đang tải bình luận của người xem…", color = ChuPhu)
        }
        ketQua.danhSach.isEmpty() -> {
            Card(
                colors = CardDefaults.cardColors(containerColor = TheToi),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = HinhThe,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        if (ketQua.coLoiMang) {
                            "Chưa tải được bình luận lúc này. Bạn kiểm tra mạng " +
                                "rồi mở lại phim sau nhé."
                        } else {
                            "Chưa có bình luận nào cho phim này trên các " +
                                "nguồn bình luận hiện có."
                        },
                        color = ChuPhu,
                        lineHeight = 20.sp
                    )
                    val goiY = when {
                        phim.diemChatLuong >= 80 ->
                            "Điểm tổng hợp đang rất cao, nhiều khả năng đây là phim đáng xem."
                        phim.diemChatLuong >= 70 ->
                            "Điểm tổng hợp khá tốt, bạn có thể cân nhắc xem thử."
                        phim.diemChatLuong > 0 ->
                            "Điểm tổng hợp ở mức trung bình, hãy xem thêm thể loại " +
                                "và nội dung trước khi quyết định."
                        phim.hangMoveek > 0 || phim.hangVieon > 0 ->
                            "Phim đang được nhiều người quan tâm tại Việt Nam " +
                                "dù chưa có bình luận chi tiết."
                        else ->
                            "Phim còn mới nên chưa có nhiều ý kiến từ người xem."
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(goiY, color = ChuPhu, lineHeight = 20.sp)
                    if (!ketQua.daCoKhoaTmdb) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Mẹo: thêm khóa TMDB miễn phí của bạn ở mục Của tôi " +
                                "để xem thêm nhận xét của người xem quốc tế, " +
                                "được dịch tự động sang tiếng Việt.",
                            color = Vang,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                }
            }
        }
        else -> {
            val soDaTaiTheoNguon = ketQua.danhSach.groupingBy { it.nguon }.eachCount()
            val tongTatCa = ketQua.tongTheoNguon.values.sum()
                .coerceAtLeast(ketQua.danhSach.size)
            val tomTatNguon = listOf("MoMo", "VieON", "TMDB", "Kitsu")
                .filter { (ketQua.tongTheoNguon[it] ?: 0) > 0 || (soDaTaiTheoNguon[it] ?: 0) > 0 }
                .joinToString(" • ") { nguon ->
                    val tong = ketQua.tongTheoNguon[nguon] ?: soDaTaiTheoNguon[nguon] ?: 0
                    "$nguon $tong"
                }
            Text(
                "Tổng $tongTatCa bình luận" +
                    if (tomTatNguon.isNotBlank()) " • $tomTatNguon" else "",
                color = ChuPhu,
                fontSize = 13.sp
            )
            if (ketQua.dangTaiThem) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = Vang, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Đang tải thêm bình luận từ nguồn còn lại…", color = ChuPhu, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            ketQua.danhSach.take(soHienThi).forEach { nhanXet ->
                TheNhanXet(
                    nhanXet = nhanXet,
                    banDich = banDichTheoKhoa[nhanXet.khoa],
                    dangDich = dangDichTheoKhoa[nhanXet.khoa] == true ||
                        (canDich(nhanXet) &&
                            !banDichTheoKhoa.containsKey(nhanXet.khoa) &&
                            loiDichTheoKhoa[nhanXet.khoa] != true),
                    loiDich = loiDichTheoKhoa[nhanXet.khoa] == true,
                    khiDichLai = { dichMotBinhLuan(nhanXet) }
                )
                Spacer(Modifier.height(10.dp))
            }
            if (soHienThi < ketQua.danhSach.size) {
                Button(
                    onClick = { soHienThi += 10 },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Xem thêm bình luận " +
                            "(còn ${ketQua.danhSach.size - soHienThi})",
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!ketQua.daCoKhoaTmdb &&
                ketQua.danhSach.none { it.nguon == "TMDB" }
            ) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "Thêm khóa TMDB miễn phí ở mục Của tôi để xem thêm " +
                        "nhận xét quốc tế đã dịch sang tiếng Việt.",
                    color = ChuPhu,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            }
        }
    }
}

@Composable
private fun TheNhanXet(
    nhanXet: NhanXet,
    banDich: String? = null,
    dangDich: Boolean = false,
    loiDich: Boolean = false,
    khiDichLai: () -> Unit = {}
) {
    var xemBanGoc by rememberSaveable(nhanXet.khoa) { mutableStateOf(false) }
    var moRong by rememberSaveable(nhanXet.khoa) { mutableStateOf(false) }
    val banDichHieuLuc = banDich?.takeIf { it.isNotBlank() }
        ?: nhanXet.noiDungTiengViet.takeIf { it.isNotBlank() }
    val coBanDich = banDichHieuLuc != null
    val noiDung = if (coBanDich && !xemBanGoc) {
        banDichHieuLuc.orEmpty()
    } else {
        nhanXet.noiDungGoc
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HinhThe)
            .background(TheToi)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    nhanXet.tenNguoiNhanXet,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                NhanNho(nhanXet.nguon)
            }
            val dongPhu = listOfNotNull(
                if (nhanXet.diemSao > 0) {
                    "Chấm ${dinhDangDiem(nhanXet.diemSao)}/10"
                } else null,
                thoiGianTuongDoi(nhanXet.thoiGian)
            ).joinToString(" • ")
            if (dongPhu.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(dongPhu, color = ChuPhu, fontSize = 12.sp)
            }
            Spacer(Modifier.height(6.dp))
            if (dangDich && !coBanDich) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = Vang, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Đang dịch bình luận sang tiếng Việt…",
                        color = ChuPhu,
                        fontSize = 13.sp
                    )
                }
            } else {
                Text(
                    noiDung,
                    color = ChuPhu,
                    lineHeight = 21.sp,
                    maxLines = if (moRong) Int.MAX_VALUE else 6,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (noiDung.length > 320) {
                    Text(
                        if (moRong) "Thu gọn" else "Đọc tiếp",
                        color = Vang,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clickable { moRong = !moRong }
                            .padding(vertical = 6.dp)
                    )
                }
                if (coBanDich) {
                    Text(
                        if (xemBanGoc) "Xem bản dịch" else "Xem bản gốc",
                        color = Vang,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clickable { xemBanGoc = !xemBanGoc }
                            .padding(vertical = 6.dp)
                    )
                }
            }
            when {
                coBanDich && !xemBanGoc -> Text(
                    "Bản dịch tự động từ tiếng Anh",
                    color = ChuPhu,
                    fontSize = 11.sp
                )
                loiDich && !coBanDich -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Chưa dịch được, đang hiện bản gốc tiếng Anh",
                        color = ChuPhu,
                        fontSize = 11.sp
                    )
                    Text(
                        "Dịch lại",
                        color = Vang,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clickable { khiDichLai() }
                            .padding(vertical = 4.dp)
                    )
                }
                coBanDich && xemBanGoc -> Text(
                    "Bản gốc tiếng Anh",
                    color = ChuPhu,
                    fontSize = 11.sp
                )
            }
        }
    }
}

/** Thời gian tương đối tiếng Việt, ví dụ "3 ngày trước". */
private fun thoiGianTuongDoi(thoiGian: Long): String? {
    if (thoiGian <= 0L) return null
    val chenhLech = System.currentTimeMillis() - thoiGian
    if (chenhLech < 0L) return null
    val phut = chenhLech / 60_000L
    val gio = phut / 60L
    val ngay = gio / 24L
    val thang = ngay / 30L
    val nam = ngay / 365L
    return when {
        phut < 1L -> "Vừa xong"
        phut < 60L -> "$phut phút trước"
        gio < 24L -> "$gio giờ trước"
        ngay < 30L -> "$ngay ngày trước"
        thang < 12L -> "$thang tháng trước"
        else -> "$nam năm trước"
    }
}

@Composable
private fun TheDiem(nhan: String, diem: String, chuThich: String) {
    Box(
        modifier = Modifier
            .clip(HinhThe)
            .background(TheToi)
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
    Box(modifier = Modifier.clip(HinhNhan).background(Vang)) {
        Text(
            chu,
            color = Color.Black,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            // Nhãn luôn một dòng, bề rộng tối đa rõ ràng: không bị ép
            // thành hình tròn khổng lồ khi thiếu chỗ như bản trước.
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .widthIn(max = 230.dp)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

private fun dinhDangDiem(diem: Double): String =
    String.format(Locale("vi", "VN"), "%.1f", diem)

private fun dinhDangSo(so: Int): String =
    String.format(Locale("vi", "VN"), "%,d", so)

// ---- Lưu dữ liệu cá nhân trên máy ----

private const val TEN_TEP_LUU = "du_lieu_ca_nhan"
private const val KHOA_DU_LIEU = "danh_sach_cua_toi"
private const val KHOA_TMDB = "khoa_tmdb_cua_nguoi_dung"
private const val KHOA_TRANG_THAI_TMDB = "trang_thai_khoa_tmdb"
private const val KHOA_THONG_BAO_TMDB = "thong_bao_khoa_tmdb"

/** Hiện khóa đã lưu dạng che một phần, ví dụ abcd••••wxyz. */
private fun cheKhoa(khoa: String): String {
    val sach = khoa.trim()
    return if (sach.length <= 8) "••••••••"
    else sach.take(4) + "••••••••" + sach.takeLast(4)
}

private fun luuDuLieuCaNhan(
    boiCanh: Context,
    trangThaiCaNhan: Map<String, TrangThaiCaNhan>,
    diemCaNhan: Map<String, Int>,
    phimDaLuu: Map<String, Phim>
) {
    val mang = JSONArray()
    for ((khoa, phim) in phimDaLuu) {
        // Không lưu phim đã bỏ hết trạng thái và điểm cá nhân.
        if (trangThaiCaNhan[khoa] == null && (diemCaNhan[khoa] ?: 0) <= 0) continue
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
        o.put("trangThaiGalaxy", phim.trangThaiGalaxy)
        o.put("diemGalaxy", phim.diemGalaxy)
        o.put("luotChamGalaxy", phim.luotChamGalaxy)
        o.put("ngayChieuGalaxy", phim.ngayChieuGalaxy)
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
            val tenTrangThai = o.optString("trangThai")
            val trangThai = TrangThaiCaNhan.entries.firstOrNull { it.name == tenTrangThai }
            val diem = o.optInt("diemCuaToi", 0)
            // Bỏ qua phim cũ không còn trạng thái và không còn điểm cá nhân
            // (dữ liệu sót từ bản trước khi bỏ Yêu thích).
            if (trangThai == null && diem <= 0) continue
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
                duongDanKkphim = o.optString("duongDanKkphim"),
                trangThaiGalaxy = o.optString("trangThaiGalaxy"),
                diemGalaxy = o.optDouble("diemGalaxy", 0.0),
                luotChamGalaxy = o.optInt("luotChamGalaxy", 0),
                ngayChieuGalaxy = o.optLong("ngayChieuGalaxy", 0L)
            )
            trangThai?.let { trangThaiCaNhan[khoa] = it }
            if (diem > 0) diemCaNhan[khoa] = diem
        }
    }
}

# Khám Phá Phim

Ứng dụng Android giúp bạn trả lời ba câu hỏi:

1. Phim nào đang được quan tâm nhất lúc này, ở Việt Nam và trên thế giới?
2. Phim này có đáng xem không, theo điểm và nhận xét từ nhiều nguồn?
3. Phim này xem ở đâu hợp pháp, khi nào có tập mới?

Mọi thông tin hiển thị trong ứng dụng đều bằng **tiếng Việt** — giao diện,
tên phim, mô tả, thể loại và cả nhận xét từ nguồn quốc tế (được dịch tự
động, kèm dấu "Bản dịch tự động" và nút xem bản gốc).

## Tính năng dự kiến (MVP)

- Trang chủ: phim đang được quan tâm tại Việt Nam, đang thịnh hành trên
  thế giới, đánh giá cao, phim rạp đang chiếu, sắp chiếu, mới cập nhật tập.
- Bảng xếp hạng theo phim lẻ/phim bộ, theo ngày/tuần/tháng.
- Chi tiết phim: điểm từ từng nguồn, biểu đồ phân phối điểm, nhận xét đã
  dịch, diễn viên, phim tương tự, nơi xem hợp pháp, lịch tập mới.
- Tìm kiếm và lọc theo thể loại, quốc gia, năm, điểm tối thiểu.
- Mục Của tôi: yêu thích, muốn xem, đã xem, điểm và nhận xét cá nhân.

Ứng dụng **không phát phim trực tiếp** — đây là ứng dụng khám phá và tổng
hợp thông tin phim.

## Nguồn dữ liệu

- **Xương sống quốc tế:** TMDB, Trakt, OMDb (điểm IMDb, Rotten Tomatoes,
  Metacritic).
- **Tín hiệu quan tâm tại Việt Nam:** Moveek, VieON, KKPhim, NguonC,
  Chophim, MotPhim (chỉ lấy thứ hạng/tín hiệu, không lấy liên kết xem).

## Công nghệ

- Kotlin + Jetpack Compose cho ứng dụng Android.
- Máy chủ tổng hợp nhỏ để giữ khóa API, gom dữ liệu các nguồn Việt Nam và
  lưu đệm bản dịch nhận xét.

## Kế hoạch

Xem [kế hoạch MVP chi tiết](docs/ke-hoach-mvp-chi-tiet.md).

## Ghi nguồn

This product uses the TMDB API but is not endorsed or certified by TMDB.

*(Sản phẩm này sử dụng TMDB API nhưng không được TMDB chứng thực hay
chứng nhận.)*

## Mã nguồn

Khung ứng dụng Android (Kotlin + Jetpack Compose) nằm ngay ở thư mục gốc
của repository này: mô-đun `app`, mã nguồn trong
`app/src/main/java/com/phimhay/khampha/`.

Bản đầu gồm: Trang chủ, Bảng xếp hạng, Chi tiết phim, Tìm kiếm và Danh
sách của tôi; dữ liệu thật từ KKPhim/PhimAPI và NguonC được gộp theo mã
TMDB để tính điểm quan tâm tại Việt Nam.

Dựng ứng dụng (cần JDK 17 trở lên và Android SDK 35):

```bash
./gradlew assembleDebug
```

Tệp cài đặt nằm ở `app/build/outputs/apk/debug/app-debug.apk`.

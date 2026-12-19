# Kế hoạch MVP chi tiết — Ứng dụng khám phá phim tổng hợp

## 1. Nguyên tắc ngôn ngữ: mọi thông tin hiển thị bằng tiếng Việt

Đây là yêu cầu bắt buộc của sản phẩm, áp dụng cho toàn bộ ứng dụng:

- Toàn bộ giao diện, nút bấm, thông báo lỗi, trạng thái rỗng, hướng dẫn
  đều bằng tiếng Việt.
- Tên phim hiển thị ưu tiên tên tiếng Việt; tên gốc chỉ hiện phụ bên dưới
  khi cần phân biệt. Nếu chưa có tên tiếng Việt thì hiện tên gốc kèm nhãn
  "Chưa có tên tiếng Việt" thay vì để trống.
- Mô tả phim lấy bản tiếng Việt trước. Nếu nguồn chưa có bản tiếng Việt,
  hệ thống dịch tự động ở máy chủ, lưu bản dịch kèm dấu "Bản dịch tự động"
  và nút xem bản gốc.
- Nhận xét của người xem từ nguồn quốc tế (vốn bằng tiếng Anh) được dịch
  sang tiếng Việt trước khi hiển thị, kèm dấu "Bản dịch tự động" và nút
  xem bản gốc. Không hiển thị nguyên văn tiếng Anh làm nội dung chính.
- Thể loại, quốc gia, trạng thái phim, trạng thái tập đều dùng bảng thuật
  ngữ tiếng Việt thống nhất (ví dụ: Hành động, Tình cảm, Đang chiếu,
  Hoàn thành, Sắp chiếu), không để lẫn tiếng Anh.
- Ngày tháng, số, phần trăm hiển thị theo định dạng Việt Nam
  (ví dụ: 19/12/2026, 1.234 lượt đánh giá, 92%).
- Tên riêng của nguồn dữ liệu (TMDB, Trakt, Moveek, VieON...) giữ nguyên
  vì là tên thương hiệu, nhưng mọi nhãn đi kèm đều tiếng Việt
  (ví dụ: "Điểm TMDB", "Top tuần trên Moveek").
- Nội dung ghi nguồn bắt buộc theo điều khoản của TMDB giữ nguyên văn
  tiếng Anh theo yêu cầu của họ, đặt ở màn hình Giới thiệu kèm bản dịch
  tiếng Việt bên dưới.

## 2. Sản phẩm MVP là gì

Ứng dụng Android giúp người dùng trả lời ba câu hỏi:

1. Phim nào đang được quan tâm nhất lúc này, ở Việt Nam và trên thế giới?
2. Phim này có đáng xem không, theo điểm và nhận xét từ nhiều nguồn?
3. Phim này xem ở đâu hợp pháp, khi nào có tập mới?

### Trong phạm vi MVP
- Trang chủ với các mục: Đang được quan tâm tại Việt Nam, Đang thịnh hành
  trên thế giới, Đánh giá cao, Phim rạp đang chiếu, Sắp chiếu đáng chờ,
  Mới cập nhật tập.
- Bảng xếp hạng lọc theo phim lẻ/phim bộ, theo ngày/tuần/tháng.
- Trang chi tiết phim: tên tiếng Việt, mô tả tiếng Việt, poster, điểm từ
  từng nguồn, biểu đồ phân phối điểm, nhận xét đã dịch, diễn viên,
  phim tương tự, nơi xem hợp pháp, lịch tập mới.
- Tìm kiếm và lọc theo thể loại, quốc gia, năm, điểm tối thiểu.
- Mục Của tôi: yêu thích, muốn xem, đã xem, điểm cá nhân, nhận xét của
  chính người dùng (lưu trên máy ở MVP).
- Thông báo khi phim trong danh sách muốn xem có tập mới hoặc ra rạp
  (giai đoạn cuối MVP, nếu kịp).

### Ngoài phạm vi MVP
- Xem phim trực tiếp trong ứng dụng, tải phim.
- Tài khoản, đồng bộ giữa thiết bị, bình luận công khai trong ứng dụng.
- Anime chuyên sâu, phim tài liệu, chương trình truyền hình thực tế.
- Bản iOS, bản web.
- Kiếm tiền, quảng cáo (cũng vì điều khoản TMDB: dùng miễn phí chỉ cho
  mục đích phi thương mại kèm ghi nguồn; muốn thương mại phải có thỏa
  thuận riêng với TMDB).

## 3. Bộ nguồn đã chốt

### Nguồn xương sống quốc tế
- **TMDB**: thông tin phim tiếng Việt, poster, thịnh hành ngày/tuần,
  phổ biến, đánh giá cao, nhận xét, nơi xem, diễn viên, phim tương tự.
- **Trakt**: đang được xem nhiều nhất lúc này, phổ biến, đáng chờ,
  phân phối điểm, bình luận, số người xem.
- **OMDb**: điểm IMDb, Rotten Tomatoes, Metacritic tra theo mã IMDb.
  Gói miễn phí giới hạn lượt gọi mỗi ngày nên chỉ gọi khi mở chi tiết
  và lưu đệm dài hạn ở máy chủ.

### Nguồn tín hiệu Việt Nam
- **Moveek** (35% điểm quan tâm tại Việt Nam): top tuần, phần trăm thích
  kèm số đánh giá, nhận xét cộng đồng phim rạp.
- **VieON** (25%): thịnh hành, hot nhất, top 10, lượt xem, số bình luận.
- **KKPhim + NguonC** (25%): phim mới xuất hiện, mới cập nhật tập, số
  nguồn cùng đăng; có sẵn mã TMDB/IMDb để khớp phim.
- **Chophim + MotPhim** (15%): thứ hạng top sôi nổi/yêu thích/thịnh hành.
  Chỉ lấy thứ hạng và tên phim, không lấy liên kết xem, không lấy poster
  hay mô tả từ các nguồn này.

### Quy tắc an toàn cho mọi nguồn Việt Nam
- Chỉ là tín hiệu phụ dạng mô-đun tháo lắp được; nguồn hỏng thì tự tắt,
  điểm tổng hợp chia lại trọng số cho nguồn còn lại, ứng dụng không sập.
- Tôn trọng tập tin robots.txt của từng trang; không cào phần họ đã chặn
  (ví dụ phần giao diện lập trình nội bộ của Chophim).
- Chỉ lưu thông tin tối thiểu: tên phim, năm, thứ hạng, thời điểm quan sát.
- Tần suất lấy dữ liệu thấp, có lưu đệm, có thời gian chờ tăng dần khi bị
  giới hạn tốc độ.
- Không hiển thị liên kết tới nơi xem không chính thức. Mục "Xem ở đâu"
  chỉ lấy từ dữ liệu nhà cung cấp hợp pháp của TMDB.

## 4. Kiến trúc tổng thể

Quyết định quan trọng: **MVP có máy chủ tổng hợp nhỏ**, không để ứng dụng
gọi thẳng mọi nguồn. Lý do: khóa giao diện lập trình không lộ trong ứng
dụng, việc cào nguồn Việt Nam tập trung một chỗ dễ sửa khi họ đổi cấu
trúc, tính điểm xếp hạng một lần cho mọi người dùng, dịch nhận xét một
lần rồi lưu đệm.

```
[Nguồn quốc tế: TMDB, Trakt, OMDb]
[Nguồn Việt Nam: Moveek, VieON, KKPhim, NguonC, Chophim, MotPhim]
                |
        Máy chủ tổng hợp
  - Thu thập theo lịch (mỗi 1-6 giờ tùy nguồn)
  - Khớp phim về mã chuẩn TMDB
  - Tính điểm quan tâm + điểm chất lượng
  - Dịch mô tả/nhận xét còn thiếu sang tiếng Việt, lưu đệm
  - Lưu cơ sở dữ liệu, phục vụ giao diện lập trình cho ứng dụng
                |
        Ứng dụng Android (Kotlin + Compose)
  - Chỉ gọi máy chủ của mình + tải ảnh TMDB
  - Lưu đệm trên máy, dùng được khi mạng yếu
  - Dữ liệu cá nhân (yêu thích, điểm của tôi) lưu trên máy
```

### Công nghệ
- Ứng dụng: Kotlin, Jetpack Compose bản ổn định mới nhất (BOM 2026.12.00,
  Material 3), điều hướng Compose, Coil tải ảnh, Room lưu đệm và dữ liệu
  cá nhân, Retrofit + OkHttp gọi mạng, Paging 3 cho danh sách dài,
  Koin tiêm phụ thuộc, WorkManager cho thông báo tập mới.
- Máy chủ: Kotlin + Ktor (dùng chung ngôn ngữ và mô hình dữ liệu với ứng
  dụng) hoặc Python + FastAPI nếu muốn viết bộ cào nhanh hơn. Cơ sở dữ
  liệu PostgreSQL, hoặc SQLite cho bản đầu ít người dùng. Chạy trên máy
  chủ ảo rẻ hoặc nền tảng miễn phí giai đoạn đầu.
- Dịch tự động: dịch ở máy chủ khi thu thập, lưu bản dịch kèm mã băm nội
  dung gốc để không dịch lại. Chọn nhà cung cấp dịch theo chi phí; chỉ
  dịch mô tả thiếu tiếng Việt và nhận xét được chọn hiển thị, không dịch
  toàn bộ kho.

## 5. Mô hình dữ liệu cốt lõi

- **Phim**: mã TMDB (mã chuẩn), loại (phim lẻ/phim bộ), tên tiếng Việt,
  tên gốc, năm, mô tả tiếng Việt, poster, ảnh nền, thể loại, quốc gia,
  thời lượng, trạng thái, mã IMDb.
- **Điểm nguồn**: phim, nguồn, điểm, số lượt chấm, thời điểm cập nhật.
- **Tín hiệu quan tâm**: phim, nguồn, loại tín hiệu (thứ hạng top, lượt
  xem, mới cập nhật tập, số bình luận), giá trị, thời điểm quan sát.
- **Nhận xét**: phim, nguồn, tác giả, điểm kèm theo, nội dung gốc, nội
  dung tiếng Việt, dấu bản dịch tự động, liên kết nguồn gốc.
- **Xếp hạng ngày**: phim, ngày, điểm quan tâm Việt Nam, điểm quan tâm
  thế giới, điểm chất lượng, thứ hạng từng bảng.
- **Dữ liệu cá nhân trên máy**: phim, trạng thái (yêu thích/muốn xem/đã
  xem), điểm cá nhân, nhận xét của tôi, thời điểm.

## 6. Khớp phim giữa các nguồn

Thứ tự ưu tiên khi khớp một phim từ nguồn Việt Nam về mã chuẩn TMDB:

1. Mã TMDB có sẵn trong dữ liệu nguồn (KKPhim, NguonC, MotPhim).
2. Mã IMDb có sẵn, tra ngược về TMDB.
3. Tên gốc + năm khớp chính xác với dữ liệu TMDB đã lưu.
4. Khớp gần đúng tên gốc + năm, chỉ chấp nhận khi độ giống rất cao và
   không có ứng viên thứ hai gần bằng.
5. Còn lại đưa vào hàng chờ duyệt thủ công; chưa khớp chắc thì không
   hiển thị tín hiệu của phim đó, thà thiếu còn hơn sai.

Đo chất lượng khớp mỗi tuần: tỷ lệ khớp tự động, tỷ lệ vào hàng chờ,
kiểm tra tay mẫu ngẫu nhiên.

## 7. Công thức xếp hạng

### Điểm quan tâm tại Việt Nam (0-100)
```
35% Moveek: thứ hạng top tuần + phần trăm thích có trọng số số đánh giá
25% VieON: thứ hạng hot/top 10 + lượt xem chuẩn hoá
25% KKPhim+NguonC: mới xuất hiện, mới cập nhật tập, số nguồn cùng đăng
15% Chophim+MotPhim: thứ hạng top sôi nổi/thịnh hành
```
### Điểm quan tâm thế giới (0-100)
```
40% TMDB thịnh hành tuần
40% Trakt đang xem nhiều + phổ biến
20% Lượng lượt chấm mới trong tuần
```
### Điểm chất lượng (0-100)
Trung bình có trọng số của điểm TMDB, IMDb, Trakt, Rotten Tomatoes,
Metacritic sau khi quy về thang 100, nhân hệ số tin cậy theo số lượt
chấm (phim ít lượt chấm bị kéo về mức trung bình, tránh phim 3 lượt
chấm 10 điểm đứng đầu bảng Đánh giá cao).

Quy tắc chung: chuẩn hoá từng tín hiệu theo phân vị trong ngày, làm
mượt 3-7 ngày để giảm nhiễu, nguồn thiếu dữ liệu thì chia lại trọng số.
Hiển thị minh bạch bằng nhãn tiếng Việt như "Top tuần Moveek hạng 2",
"Đang hot trên VieON", "Mới cập nhật tập 12", thay vì chỉ một con số.

## 8. Màn hình chi tiết

1. **Trang chủ**: thanh tìm kiếm, mục Đang được quan tâm tại Việt Nam
   (thẻ lớn kèm nhãn lý do), Đang thịnh hành trên thế giới, Phim rạp
   đang chiếu kèm điểm Moveek, Đánh giá cao, Mới cập nhật tập, Sắp chiếu.
2. **Bảng xếp hạng**: chọn bảng (Việt Nam/Thế giới/Đánh giá cao), chọn
   loại phim, chọn khung thời gian; mỗi dòng có thứ hạng, biến động
   tăng/giảm so với hôm qua, điểm từng nguồn dạng nhãn nhỏ.
3. **Chi tiết phim**: ảnh nền, tên tiếng Việt, tên gốc, năm, thể loại,
   mô tả tiếng Việt, hàng nhãn điểm từng nguồn, biểu đồ phân phối điểm,
   mục Vì sao phim này đang hot (liệt kê tín hiệu), nhận xét đã dịch,
   diễn viên, phim tương tự, xem ở đâu, nút Yêu thích/Muốn xem/Đã xem,
   chấm điểm cá nhân.
4. **Tìm kiếm và lọc**: gõ tên Việt hoặc tên gốc đều ra; lọc thể loại,
   quốc gia, năm, điểm tối thiểu, trạng thái.
5. **Của tôi**: yêu thích, muốn xem, đã xem, điểm và nhận xét của tôi.
6. **Giới thiệu và nguồn dữ liệu**: ghi nguồn TMDB theo điều khoản kèm
   bản dịch tiếng Việt, danh sách nguồn tín hiệu, chính sách dữ liệu.

Mọi màn hình đều có trạng thái đang tải, trạng thái rỗng và thông báo
lỗi bằng tiếng Việt thân thiện, kèm nút thử lại.

## 9. Lộ trình thực hiện

Ước lượng cho một người làm bán thời gian; làm toàn thời gian rút còn
khoảng một nửa.

### Tuần 1: Nền móng và dữ liệu quốc tế
- Đăng ký khóa TMDB, Trakt, OMDb; đọc điều khoản từng nguồn.
- Dựng máy chủ khung: cơ sở dữ liệu, thu thập TMDB thịnh hành/phổ biến/
  đánh giá cao, Trakt đang xem, tính điểm thế giới và chất lượng.
- Tiêu chí xong: máy chủ trả được danh sách xếp hạng thế giới dạng dữ
  liệu có cấu trúc, tên và mô tả tiếng Việt.

### Tuần 2: Ứng dụng khung và trang chủ
- Dựng dự án Android Compose, chủ đề màu, điều hướng, thành phần thẻ phim.
- Trang chủ hiển thị dữ liệu thật từ máy chủ, lưu đệm Room, trạng thái
  tải/rỗng/lỗi tiếng Việt.
- Tiêu chí xong: mở ứng dụng thấy phim thịnh hành thật, tắt mạng vẫn xem
  được bản lưu đệm gần nhất.

### Tuần 3: Chi tiết phim và điểm nhiều nguồn
- Trang chi tiết đầy đủ; máy chủ bổ sung OMDb và phân phối điểm Trakt.
- Nhận xét TMDB/Trakt dịch sang tiếng Việt ở máy chủ, hiển thị kèm dấu
  bản dịch tự động.
- Tiêu chí xong: một phim bất kỳ hiện đủ nhãn điểm các nguồn và ít nhất
  vài nhận xét tiếng Việt.

### Tuần 4: Tín hiệu Việt Nam đợt một
- Bộ thu thập KKPhim + NguonC (dễ nhất, có sẵn mã TMDB), tính tín hiệu
  mới xuất hiện/mới cập nhật tập.
- Bộ thu thập Moveek (top tuần, phần trăm thích, số đánh giá).
- Tiêu chí xong: mục Đang được quan tâm tại Việt Nam có dữ liệu thật,
  tỷ lệ khớp phim tự động đạt trên 85% ở mẫu kiểm tra tay.

### Tuần 5: Tín hiệu Việt Nam đợt hai và bảng xếp hạng
- Bộ thu thập VieON, Chophim, MotPhim (chỉ thứ hạng và tên phim).
- Hoàn thiện công thức điểm Việt Nam, màn hình Bảng xếp hạng kèm biến
  động thứ hạng.
- Tiêu chí xong: tắt thử từng nguồn, ứng dụng vẫn chạy và điểm chia lại
  trọng số đúng.

### Tuần 6: Tìm kiếm, lọc, mục Của tôi
- Tìm kiếm tên Việt/tên gốc, bộ lọc, yêu thích/muốn xem/đã xem, điểm
  cá nhân, nhận xét của tôi.
- Tiêu chí xong: toàn bộ luồng người dùng chính chạy trọn vẹn.

### Tuần 7: Hoàn thiện và kiểm thử
- Kiểm thử bộ thu thập bằng dữ liệu mẫu lưu sẵn, kiểm thử giao diện các
  màn hình chính, sửa lỗi khớp phim, tối ưu tốc độ tải ảnh và danh sách.
- Màn hình Giới thiệu ghi nguồn đúng điều khoản; rà soát toàn bộ chữ
  hiển thị bảo đảm 100% tiếng Việt.
- Tiêu chí xong: bản thử nghiệm cài được trên máy thật, dùng ổn một tuần
  không sập nguồn.

### Tuần 8 (dự phòng): Thông báo và phát hành thử
- Thông báo tập mới/phim ra rạp cho danh sách muốn xem.
- Đưa bản thử cho nhóm nhỏ, thu phản hồi, chỉnh trọng số xếp hạng.

## 10. Chi phí và vận hành

- Khóa TMDB, Trakt: miễn phí cho phi thương mại kèm ghi nguồn.
- OMDb gói miễn phí giới hạn lượt gọi: máy chủ lưu đệm nên đủ cho MVP.
- Máy chủ ảo nhỏ: khoảng vài đô la mỗi tháng; giai đoạn đầu có thể dùng
  nền tảng miễn phí.
- Dịch tự động: chỉ dịch nội dung hiển thị, lưu đệm vĩnh viễn theo mã băm
  nên chi phí thấp và giảm dần.
- Giám sát: cảnh báo khi bộ thu thập nào hỏng quá 24 giờ; bảng theo dõi
  tỷ lệ khớp phim và độ tươi dữ liệu từng nguồn.

## 11. Rủi ro và cách giảm

- **Nguồn Việt Nam đổi cấu trúc/tên miền**: mô-đun tháo lắp, kiểm tra sức
  khỏe nguồn, tắt tự động, không nguồn nào là xương sống.
- **Khớp sai phim**: ngưỡng khớp chặt, hàng chờ duyệt, thà thiếu hơn sai.
- **Điểm số bị thổi phồng ở nguồn phụ**: chỉ lấy thứ hạng, không tin
  lượt xem tuyệt đối; điểm chất lượng chỉ từ nguồn quốc tế uy tín và
  Moveek.
- **Điều khoản dữ liệu**: ghi nguồn TMDB đúng yêu cầu, phi thương mại ở
  MVP, tôn trọng robots.txt, không sao chép nguyên văn nhận xét dài từ
  nguồn Việt Nam, nhận xét quốc tế hiển thị bản dịch kèm liên kết gốc.
- **Dịch tự động sai nghĩa**: đánh dấu rõ bản dịch tự động, có nút xem
  bản gốc, ưu tiên mô tả tiếng Việt có sẵn từ TMDB.
- **Giới hạn lượt gọi giao diện lập trình**: máy chủ lưu đệm mọi thứ,
  ứng dụng không gọi thẳng nguồn ngoài.

## 12. Chỉ số thành công của MVP

- Mở ứng dụng dưới 2 giây thấy nội dung trang chủ từ lưu đệm.
- Trên 85% tín hiệu Việt Nam khớp đúng phim tự động.
- Mỗi ngày có ít nhất một bảng xếp hạng thay đổi có ý nghĩa, không đứng
  yên nhiều ngày.
- Người dùng thử quay lại ít nhất 3 ngày trong tuần đầu.
- Không còn chữ tiếng Anh nào trong giao diện ngoài tên riêng và phần
  ghi nguồn bắt buộc.

## 13. Phương án rút gọn thời gian

7 tuần là ước lượng cho một người làm bán thời gian, làm đủ mọi thứ trong
kế hoạch (máy chủ + ứng dụng + 9 nguồn + dịch nhận xét + kiểm thử kỹ).
Không bắt buộc phải chờ 7 tuần mới có ứng dụng dùng được. Ba mốc thực tế:

### Mốc A — Bản dùng thử trong khoảng 1 tuần
- Chỉ TMDB (tiếng Việt) + KKPhim/NguonC làm tín hiệu Việt Nam.
- 3 màn hình: Trang chủ, Chi tiết phim, Tìm kiếm.
- Chưa máy chủ riêng: ứng dụng gọi thẳng nguồn, khóa để trong bản dựng
  cá nhân. Chưa nhận xét dịch, chưa mục Của tôi.
- Mục đích: thấy ứng dụng chạy thật, dữ liệu thật, quyết định có đi tiếp.

### Mốc B — Bản MVP gọn trong khoảng 2-3 tuần
- Thêm Moveek, điểm nhiều nguồn qua OMDb, bảng xếp hạng Việt Nam/thế giới.
- Thêm mục Của tôi (yêu thích, muốn xem, đã xem, điểm cá nhân).
- Máy chủ nhỏ chỉ để giữ khóa và lưu đệm tín hiệu Việt Nam.
- Nhận xét chỉ lấy từ Moveek (tiếng Việt sẵn), chưa dịch nhận xét quốc tế.

### Mốc C — Bản đầy đủ khoảng 7 tuần bán thời gian (3-4 tuần toàn thời gian)
- Đủ bộ nguồn đã chốt, dịch nhận xét quốc tế, thông báo tập mới,
  kiểm thử kỹ, giám sát nguồn, hàng chờ duyệt khớp phim.

Khuyến nghị: làm Mốc A trước, dùng thật vài ngày rồi mới quyết định đầu
tư tiếp. Mỗi mốc đều là sản phẩm dùng được, không phải làm dở dang.

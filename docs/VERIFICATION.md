# Kết quả kiểm tra bản mẫu

## Lần 2 — sau F02–F06 (12–13/11/2026)

Nhánh `thuc`, từ commit `6a07949` đến `81a21c8`, cộng sửa lỗi xoay màn hình chưa commit. Môi trường: Linux, OpenJDK 21 (chạy Maven/Gradle), Maven 3.9.12, Gradle 8.11.1, MySQL 8.4.13 qua Docker Compose, máy ảo Android 17 (1080 × 2400). Người kiểm tra: Lê Huy Thực. Chưa có thành viên khác kiểm tra chéo.

| Kiểm tra | Kết quả |
|---|---|
| `mvn clean package` | 22 ca đạt, 0 lỗi: 17 tích hợp (H2 in-memory, schema dựng bằng Flyway) và 5 quy tắc gợi ý |
| Build từng commit mới ở đúng trạng thái commit | Đạt: `6a07949` 21 test backend; `b3d6147`, `2c0109f` `assembleDebug` |
| Android `clean assembleDebug` + `lintDebug` | Đạt; lint 0 lỗi, 10 cảnh báo cũ (phiên bản thư viện, `allowBackup`, thư mục `mipmap-v26`), không có cảnh báo trong mã Kotlin |
| Flyway trên MySQL trống | Chạy V1→V4; Hibernate `validate` đạt; khởi động lại không chạy lại migration |
| Flyway trên DB cũ | Đạt trên bản sao file H2 cũ (baseline V1 rồi V2–V4) và MySQL dựng theo cấu trúc giai đoạn 3 (chạy V3, chuyển `owner` sang `caregiver_profiles`); dữ liệu cũ giữ nguyên |
| Gọi API trên MySQL (28 kiểm tra) | Đạt: 401/403/404, vai trò `/me`, không lộ đáp án, 3 trạng thái gợi ý, gửi bài và gửi lại không trùng, 409 khi đổi nội dung, giáo viên chỉ đọc lớp mình, tạo/sửa hồ sơ, 400 dữ liệu sai, 409 phiên bản cấu hình cũ, mục tiêu chọn bài đầu tiên. Một kiểm tra báo sai do script ghi nhầm mã bài mong đợi; giá trị thực tế đúng |
| Luồng chính liền mạch trên máy ảo + MySQL | 13/13 bước đạt: đăng nhập → thêm hồ sơ qua cổng người lớn → trang chủ theo mục tiêu → kho bài lọc sẵn → làm và gửi bài → đếm hoạt động → tiến độ qua cổng → đổi hồ sơ → đăng xuất → giáo viên thấy lớp |
| Xoay màn hình khi đang làm bài | **Phát hiện lỗi** (có từ trước, commit `9e16d55`): câu đã chọn còn nhưng bị đưa về câu 1. Đã sửa trong `MainActivity.kt`, kiểm tra lại: vẫn ở câu 2, câu đã chọn còn nguyên |
| Mất kết nối khi gửi bài | Đạt: không báo đã lưu, hiện "Chưa nhận được xác nhận lưu", nút đổi thành "Gửi lại lượt trước"; bật lại backend và gửi lại thì lưu đúng 1 lượt |
| Mất kết nối khi đổi chữ lớn / lưu form hồ sơ | Đạt: chữ lớn đổi ngay trên máy và báo chưa lưu vào hồ sơ; form báo lỗi, giữ nguyên dữ liệu đã nhập |
| Rà soát giao diện (16 điểm) | Đã sửa và chụp lại trước/sau; danh sách trong [PLAN_F02_F06.md](PLAN_F02_F06.md) |

Ghi nhận thêm: khi gửi bài thất bại, thông báo lỗi kết nối nằm ở đầu trang, ngoài tầm nhìn lúc trẻ đang ở cuối bài; thông báo ngay trên nút gửi vẫn hiện nên trẻ biết cần gửi lại.

Chưa kiểm tra: điện thoại thật, máy tính bảng, TalkBack, chữ lớn của hệ thống, giọng TTS tiếng Việt thật, hiệu năng 20 yêu cầu đồng thời, đánh giá với người dùng. Mọi dữ liệu dùng để kiểm tra là mô phỏng; database thử đã xóa sau khi kiểm tra.

## Lần 1 — bản mẫu ban đầu

Ngày kiểm tra: 31/10/2026. Môi trường: Windows, Oracle JDK 22.0.2, Maven 3.9.9, Gradle 8.11.1, Android SDK Platform 35 / Build Tools 35.0.0.

| Kiểm tra | Kết quả |
|---|---|
| Backend Maven test | 11 ca đạt, 0 lỗi, 0 thất bại: 7 kiểm thử tích hợp và 4 kiểm thử quy tắc |
| Hai lượt gửi đồng thời | Cùng requestId/payload trả cùng kết quả; chỉ lưu 1 hoạt động và 3 câu trả lời |
| Đóng gói Spring Boot | Tạo được JAR thực thi |
| API thật trên cổng thử 18080, H2 in-memory | Đạt: health, đăng nhập, 3 hồ sơ, 12 học liệu, 3 trạng thái gợi ý, chấm 3/3, gửi lại không trùng, tiến độ và từ chối hồ sơ ngoài quyền |
| Android assembleDebug | Thành công; tạo APK debug, minSdk 26 / targetSdk 35 |
| Chữ ký APK | apksigner verify thành công, chữ ký v2 |
| Android lintDebug | Thành công, không có lỗi chặn build; còn cảnh báo cần rà soát khi phát triển tiếp |
| Gradle JVM 21 sau lỗi Android Studio chọn JDK 25 | Ghim daemon Java 21; kiểm tra Gradle nhận JVM 21.0.8 và assembleDebug thành công |
| Giao diện Android mới: assembleDebug + lintDebug, JDK 21 | Thành công; cập nhật APK với giao diện, minh họa vector, app icon và thanh trạng thái sáng |
| Luồng UI trên máy ảo Android 16 / API 36, 1080 × 2400, density 420 | Đạt: đăng nhập, chọn hồ sơ, mở kho bài, lọc kỹ năng từ 12 còn 4 bài, mở bài, tạm nghỉ/tiếp tục, chọn từng câu, xác nhận trợ giúp, gửi và hiển thị kết quả đã lưu 3/3 |

Các kiểm tra trên không sử dụng dữ liệu của trẻ. Kiểm tra UI dùng máy ảo riêng và backend H2 in-memory riêng trên cổng 18081; đã xem ảnh màn hình thực tế để rà soát bố cục. Backend tích hợp kiểm thử bằng H2, chưa kiểm tra kết nối/giao dịch với MySQL thật. Chưa kiểm thử trên điện thoại thật hoặc kiểm tra TalkBack/TTS thực tế. Chưa đo hiệu năng 20 yêu cầu đồng thời, chưa tổ chức đánh giá người dùng. Các kết quả này chỉ phản ánh khả năng build và hành vi kỹ thuật đã kiểm tra.

Nhật ký kiểm tra cục bộ nằm trong `.tools/`, không kèm trong gói mã nguồn. Báo cáo JUnit nằm ở `backend/target/surefire-reports/`; APK gốc ở `android/app/build/outputs/apk/debug/app-debug.apk`. Các thư mục build được bỏ qua khi quản lý mã nguồn.

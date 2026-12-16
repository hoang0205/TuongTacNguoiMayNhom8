# Mây Học

Ứng dụng hỗ trợ trẻ luyện đọc tiếng Việt và theo dõi tiến độ học tập — **Đề tài A4, Nhóm 8**, học phần **Tương tác người–máy**.

## Giới thiệu

**Mây Học** là hệ thống gồm ứng dụng di động Android và máy chủ Spring Boot, được thiết kế với giao diện thân thiện, dễ tiếp cận cho trẻ em luyện đọc hàng ngày, đồng thời hỗ trợ phụ huynh và giáo viên theo dõi quá trình học tập.

### Tính năng hiện có

- **Lộ trình Chặng 1**. Phụ huynh cùng trẻ làm bài đầu vào, chọn trọng tâm và theo dõi từng buổi. Ứng dụng phân biệt mục trẻ tự làm, cần hỗ trợ và chưa làm được. Phụ huynh có thể xem ví dụ trong phần *Vì sao còn vướng* và mở màn hình soạn bài luyện.
- **Lộ trình và bài luyện đọc**: Hệ thống bài tập phân chia theo 3 nhóm kỹ năng (*Tìm thông tin*, *Nhận biết trình tự*, *Xác định ý chính*) cùng các gói bài luyện được giao (bao gồm bộ bài Meow 12+). Hệ thống tự động chấm bài trên máy chủ, lưu lịch sử và gợi ý bài học tiếp theo dựa trên tiến độ.
- **Đọc cùng con & trò chơi luyện phát âm**: Tính năng *Đọc cùng con* tăng tương tác giữa phụ huynh và trẻ, kết hợp trò chơi *Nón lá vượt từ* giúp luyện phát âm tiếng Việt với nhận diện giọng nói tự động.
- **Thiết kế hỗ trợ tiếp cận (Accessibility)**: Giao diện tiếng Việt rõ ràng, vùng chạm lớn, chế độ chữ lớn, tùy chọn phông chữ **OpenDyslexic**, hỗ trợ nghe đọc tiếng Việt (Text-to-Speech) và chế độ tạm nghỉ trong lúc làm bài.
- **Khu vực người lớn & giáo viên**: Được bảo vệ bằng cổng người lớn (chống trẻ bấm nhầm), cho phép phụ huynh quản lý hồ sơ của con, tùy chỉnh hiển thị, xem lịch sử làm bài và tiến độ học tập; giáo viên có thể xem danh sách lớp và theo dõi tiến độ học sinh.

### Ba chức năng AI chạy trên máy chủ của nhóm

Ứng dụng dùng mô hình Bayes để xếp mức ưu tiên ôn, mô hình xếp hạng học từ 24 câu hỏi tiếng Việt và 23 khung truyện có kiểm soát. Máy chủ tự xử lý dữ liệu, không gọi dịch vụ AI bên ngoài. Không cần khóa API, GPU hay tải thêm mô hình. Điện thoại vẫn cần kết nối với máy chủ để nhận tư vấn, tạo nháp và đồng bộ.

| Chức năng | Cách sử dụng | Giới hạn |
| --- | --- | --- |
| Tư vấn phụ huynh | Trong **Người lớn → Tiến độ**, mở **Mây AI gợi ý gì cho tuần này?** để xem ví dụ và số lượt còn vướng trong 7 ngày đã đồng bộ. | Khi thiếu căn cứ, Mây mời quan sát thêm. Người lớn quyết định trọng tâm. |
| Tạo bài cá nhân hóa | Trong **Giao bài luyện**, chọn **Soạn bài với Mây AI**, chọn một trong năm chủ đề và 1–3 câu hỏi. Xem, sửa, duyệt đúng phiên bản rồi giao. | Sinh có ràng buộc từ kho khung truyện. Bài kiểm tra tìm thông tin cơ bản. |
| Trợ giảng theo câu | Mở bài đã giao, chạm **Em cần giúp** rồi **Gợi ý tiếp**. Có thể dừng ở bất kỳ mức nào và tự sửa lựa chọn. | Tối đa ba mức đã duyệt. Máy chủ ghi lựa chọn đầu, lựa chọn cuối và mức đã mở ở từng câu của bài AI. |

[Tài liệu API cho ba chức năng AI](docs/API.md)

### Demo với hồ sơ giả lập

Từ thư mục gốc, dùng JDK 21, Python 3.9+ và Android SDK như hướng dẫn bên dưới. Trên Windows thay hai lệnh đóng gói bằng `backend\mvnw.cmd -f backend\pom.xml -Dmay.evaluate=true package` và `android\gradlew.bat -p android :app:assembleDebug` nếu có tệp tương ứng. Có thể chạy từ Android Studio.

```bash
(cd backend && ./mvnw -Dmay.evaluate=true package)
(cd android && ./gradlew :app:testDebugUnitTest :app:assembleDebug)
python3 scripts/demo_ai.py
```

1. Giữ cửa sổ máy chủ mở. Cài `android/app/build/outputs/apk/debug/app-debug.apk` trên máy ảo. Đặt API thành `http://10.0.2.2:18081/api/`. Với thiết bị USB, chạy `adb reverse tcp:18081 tcp:18081` và dùng `http://127.0.0.1:18081/api/`.
2. Đăng nhập `parent` / `demo12345`, chọn **Bạn Mây**. Kiểm tra nhận xét về vần với hai lượt cần hỗ trợ và một lượt chưa làm được. Tạo bài hai câu, xem đáp án và gợi ý, duyệt rồi giao.
3. Mở **Bài luyện thêm**, dùng gợi ý ở câu đầu, làm câu sau rồi nộp. So sánh điểm cuối với mức trợ giúp trong lịch sử. Dừng máy chủ bằng Ctrl+C để xóa dữ liệu thử trong bộ nhớ.

Chế độ demo riêng dùng cổng 18081, không sửa dữ liệu học tập thường ngày. Khi chạy theo hướng dẫn thông thường bên dưới, cổng mặc định là 8081 và nhận xét dựa trên dữ liệu hồ sơ đã đồng bộ.

### Công nghệ sử dụng

- **Ứng dụng Android**: Kotlin, Jetpack Compose, Material 3 (Android API 26–35).
- **Backend**: Java 17, Spring Boot 3.5.7, Spring Security, Flyway, H2 (mặc định) / MySQL 8.4.

---

## Hướng dẫn cài đặt và chạy

### Yêu cầu môi trường

- **JDK 17 trở lên** để chạy Backend.
- **JDK 21** cho Gradle của dự án Android.
- **Android Studio** đã cài Android SDK Platform 35 và máy ảo Android (API 26+) hoặc điện thoại Android.
- *(Tùy chọn)* **Docker Desktop** nếu muốn dùng cơ sở dữ liệu MySQL thay cho H2 mặc định.

### Bước 1: Tải mã nguồn

```bash
git clone https://github.com/hoang0205/TuongTacNguoiMayNhom8.git
cd TuongTacNguoiMayNhom8
```

### Bước 2: Chạy Backend

Mở PowerShell tại thư mục gốc của dự án và chạy:

```powershell
.\scripts\run-backend.ps1
```

Nếu PowerShell chặn chạy script (hoặc trên macOS/Linux), chạy trực tiếp bằng Maven Wrapper:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

> Trên macOS/Linux dùng `./mvnw spring-boot:run`.

- Lần chạy đầu cần kết nối Internet để tải các thư viện Maven.
- Mặc định Backend chạy ở cổng **8081** (có thể đổi qua biến môi trường `SERVER_PORT`) và sử dụng cơ sở dữ liệu **H2** lưu tại `backend/data/` nên không cần cài đặt database ngoài.
- Kiểm tra Backend đã sẵn sàng bằng cách mở trình duyệt truy cập: `http://localhost:8081/api/health`.

*(Tùy chọn) Chạy Backend với MySQL bằng Docker:*

```powershell
docker compose up -d mysql
.\scripts\run-backend.ps1 -MySql
```

### Bước 3: Cài đặt và chạy ứng dụng Android

1. Mở **Android Studio**, chọn **Open** và trỏ tới thư mục `android/` trong dự án.
2. Kiểm tra **Gradle JDK** tại **Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK** và chọn **JDK 21** (có thể tải trực tiếp trong Android Studio).
3. Cài đặt **Android SDK Platform 35** nếu IDE yêu cầu, chờ Gradle Sync hoàn tất rồi nhấn **Run** trên máy ảo (API 26+) hoặc điện thoại thật.
4. Tại màn hình đăng nhập, thiết lập địa chỉ API tương ứng với thiết bị:
   - **Máy ảo Android Studio**: giữ nguyên mặc định `http://10.0.2.2:8081/api/`.
   - **Điện thoại thật (cùng mạng Wi-Fi)**: nhập `http://<IP_MAY_TINH>:8081/api/` (đảm bảo Windows Firewall không chặn cổng 8081).
   - **Điện thoại thật (kết nối qua cáp USB)**: chạy lệnh `adb reverse tcp:8081 tcp:8081` trên máy tính, sau đó nhập `http://127.0.0.1:8081/api/`.

> **Lưu ý**: Để sử dụng tính năng nghe đọc tiếng Việt, thiết bị Android nên bật và tải sẵn gói giọng nói tiếng Việt (Text-to-Speech).

### Tài khoản dùng thử

Hệ thống tự động khởi tạo sẵn dữ liệu và tài khoản mẫu ở lần chạy đầu tiên:

| Vai trò | Tên đăng nhập | Mật khẩu | Ghi chú |
| --- | --- | --- | --- |
| Phụ huynh | `parent` | `demo12345` | Có sẵn 3 hồ sơ mẫu: Bạn Mây, Bạn Sóc, Bạn Nắng |
| Phụ huynh (tách biệt) | `other-parent` | `demo12345` | Kiểm thử cách ly dữ liệu giữa các tài khoản |
| Giáo viên | `teacher` | `demo12345` | Chế độ xem lớp học và tiến độ học sinh |

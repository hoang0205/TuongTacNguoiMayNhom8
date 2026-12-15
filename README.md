# Mây Học

Ứng dụng hỗ trợ trẻ luyện đọc tiếng Việt và theo dõi tiến độ học tập — **Đề tài A4, Nhóm 8**, học phần **Tương tác người–máy**.

## Giới thiệu

**Mây Học** là hệ thống gồm ứng dụng di động Android và máy chủ Spring Boot, được thiết kế với giao diện thân thiện, dễ tiếp cận cho trẻ em luyện đọc hàng ngày, đồng thời hỗ trợ phụ huynh và giáo viên theo dõi quá trình học tập.

### Tính năng chính

- **Lộ trình và bài luyện đọc**: Hệ thống bài tập phân chia theo 3 nhóm kỹ năng (*Tìm thông tin*, *Nhận biết trình tự*, *Xác định ý chính*) cùng các gói bài luyện được giao (bao gồm bộ bài Meow 12+). Hệ thống tự động chấm bài trên máy chủ, lưu lịch sử và gợi ý bài học tiếp theo dựa trên tiến độ.
- **Đọc cùng con & trò chơi luyện phát âm**: Tính năng *Đọc cùng con* tăng tương tác giữa phụ huynh và trẻ, kết hợp trò chơi *Nón lá vượt từ* giúp luyện phát âm tiếng Việt với nhận diện giọng nói tự động.
- **Thiết kế hỗ trợ tiếp cận (Accessibility)**: Giao diện tiếng Việt rõ ràng, vùng chạm lớn, chế độ chữ lớn, tùy chọn phông chữ **OpenDyslexic**, hỗ trợ nghe đọc tiếng Việt (Text-to-Speech) và chế độ tạm nghỉ trong lúc làm bài.
- **Khu vực người lớn & giáo viên**: Được bảo vệ bằng cổng người lớn (chống trẻ bấm nhầm), cho phép phụ huynh quản lý hồ sơ của con, tùy chỉnh hiển thị, xem lịch sử làm bài và tiến độ học tập; giáo viên có thể xem danh sách lớp và theo dõi tiến độ học sinh.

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

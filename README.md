# Mây Học — Android + Spring Boot starter

Bộ khung cho đề tài A4, nhóm 8, học phần Tương tác người–máy. Đây là nguyên mẫu để nhóm phát triển tiếp, chưa phải bản hoàn thiện của toàn bộ báo cáo sơ bộ.

Làm việc nhóm: xem [Git và database](docs/GIT_AND_DATABASE.md) để biết cách chia sẻ mã nguồn, chạy database riêng trên mỗi máy và chuẩn bị bản demo chung.

Kế hoạch để nhóm cùng sửa:

- [Công việc giao trên CoReach](docs/COREACH_TASKS.md): 16 việc, người phụ trách, người phối hợp, mốc dự kiến và đầu ra nghiệm thu.
- [Danh sách tính năng và đầu việc cần hoàn thiện](docs/FEATURE_BACKLOG.md): trạng thái hiện tại, ưu tiên, tiêu chí hoàn thành và các quyết định chưa chốt.

Giao diện Android gồm trang chủ với bài gợi ý, kho bài có bộ lọc kỹ năng/mức bài và trang tiến độ dành cho người lớn. Mỗi lần làm bài hiển thị một câu hỏi; có chọn đáp án, quay lại câu trước, nghe đoạn văn/câu hỏi hiện tại, trợ giúp, tạm nghỉ và xem lại kết quả sau khi lưu. Màu tím, xanh mint và cam nhạt phân biệt các nhóm nội dung; minh họa và biểu tượng dùng vector/Canvas, không cần tải ảnh bên ngoài.

<img src="docs/images/login.png" alt="Giao diện đăng nhập trên máy ảo Android" width="260"> <img src="docs/images/home.png" alt="Trang chủ với dữ liệu mô phỏng trên máy ảo Android" width="260">

Bản bàn giao cục bộ có trong `dist/`: `may-hoc-debug.apk`, `learning-backend.jar` và `learning-analytics-source.zip`. Thư mục này không được đưa lên Git, nên bản clone không có các file đó. Nếu chỉ muốn chạy backend từ bản JAR được cung cấp, mở terminal tại thư mục dự án và chạy `java -jar dist/learning-backend.jar`. Để sửa mã nguồn và chạy lại, dùng quy trình bên dưới.

## Chạy nhanh

### 1. Backend

Cần JDK 17 trở lên (đã kiểm tra trên JDK 22). Mở PowerShell tại thư mục này:

```powershell
.\scripts\run-backend.ps1
```

Nếu PowerShell chặn script, có thể chạy trực tiếp:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Lần đầu cần Internet để tải Maven/thư viện. Mặc định dùng H2 dạng file tại `backend/data/`, không cần cài MySQL. Dữ liệu giữ lại sau khi tắt server. Kiểm tra `http://localhost:8081/api/health`. Cổng mặc định là **8081**; có thể đổi bằng biến môi trường `SERVER_PORT`.

Tài khoản mẫu: **parent / demo12345**. Tài khoản kiểm tra cách ly: **other-parent / demo12345**, chỉ thấy hồ sơ riêng của tài khoản đó. Tài khoản giáo viên: **teacher / demo12345** (chưa được gán lớp nên chưa thấy hồ sơ nào). Tài khoản lưu trong bảng `accounts` của database, mật khẩu băm BCrypt; backend tự tạo ba tài khoản này nếu chưa có khi `SEED_DEMO=true`. Biến `DEMO_PASSWORD` chỉ áp dụng lúc tài khoản được tạo lần đầu; đổi biến sau đó không đổi mật khẩu đã lưu (dùng database mới nếu cần). Xác thực dùng Spring Security HTTP Basic; chưa có đăng ký, khôi phục mật khẩu, JWT hay quản trị tài khoản.

### 2. Android

Mở **thư mục `android`** bằng Android Studio, chọn **Gradle JDK 21**, cài Android SDK Platform 35 và Build Tools 35.0.0 nếu IDE yêu cầu, chờ Gradle Sync rồi Run trên máy ảo API 26+.

Dự án ghim JVM chạy Gradle ở phiên bản 21 bằng `android/gradle/gradle-daemon-jvm.properties`. Cần có JDK 21 trên mỗi máy (có thể dùng Download JDK trong Android Studio). Nếu IDE báo đang dùng JDK 25, mở **Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK**, chọn JDK 21 và Sync lại. Đường dẫn JDK riêng của từng máy không đưa lên Git; phiên bản bytecode của ứng dụng vẫn là Java 17.

Ở màn hình đăng nhập:

- Máy ảo Android Studio: giữ `http://10.0.2.2:8081/api/`.
- Điện thoại thật: cùng Wi-Fi với máy chạy backend, nhập `http://IP_MAY_TINH:8081/api/`. Cần cho phép kết nối cổng 8081 trên mạng riêng nếu Windows Firewall chặn.
- Qua USB: chạy `adb reverse tcp:8081 tcp:8081`, sau đó dùng `http://127.0.0.1:8081/api/` trên điện thoại.

Đăng nhập `parent / demo12345`, chọn hồ sơ, mở bài, trả lời đầy đủ, để người lớn xác nhận mức trợ giúp rồi gửi bài. Backend chấm và lưu trước khi ứng dụng báo hoàn thành.

Chỉ bản **debug** cho phép HTTP cục bộ. Muốn phát hành phải cấu hình URL HTTPS và hạ tầng tài khoản phù hợp. Mật khẩu không được ghi vào bộ nhớ lưu trạng thái của ứng dụng.

### 3. Dùng MySQL khi cần

Từ thư mục dự án:

```powershell
docker compose up -d mysql
.\scripts\run-backend.ps1 -MySql
```

MySQL mặc định: database/user `learning`, password `learning_dev`, cổng 3306 chỉ mở trên localhost. Có thể cấu hình `DB_URL`, `DB_USER`, `DB_PASSWORD` và `MYSQL_ROOT_PASSWORD`. H2 và MySQL là hai kho dữ liệu riêng; bật profile không tự chuyển dữ liệu cũ. Cấu trúc bảng do Flyway tạo từ `backend/src/main/resources/db/migration/{h2,mysql}/`; cách thêm migration xem [Git và database](docs/GIT_AND_DATABASE.md).

## Đã có

- Android Kotlin + Jetpack Compose, giao diện tiếng Việt, vùng chạm lớn, nhãn văn bản cho các điều khiển, chế độ chữ lớn.
- Đăng nhập người lớn; mọi truy cập hồ sơ được backend kiểm tra tại một chỗ (`ProfileAccess`): người chăm sóc đọc và gửi bài, giáo viên chỉ đọc hồ sơ trong lớp mình.
- Người lớn tạo và sửa hồ sơ cho con (tên gọi, màu hồ sơ, nhóm tuổi) và cấu hình theo từng hồ sơ: chữ lớn, nghe đọc, mục tiêu kỹ năng/mức bài. Mở từ nút "Thêm hồ sơ cho con", menu "Hồ sơ và cài đặt" hoặc trang Tiến độ, đều qua cổng người lớn. Mục tiêu chọn bài gợi ý đầu tiên khi hồ sơ chưa có kết quả.
- Mọi màn hình có thanh trên cùng ghi tên màn và nút quay lại; màn của người lớn (tiến độ, hồ sơ và cài đặt, giáo viên) dùng thanh màu xanh có nhãn "Khu vực người lớn". Tên kỹ năng dùng một bộ thống nhất: Tìm thông tin, Nhận biết trình tự, Xác định ý chính.
- Giao diện giáo viên: đăng nhập `teacher` thấy danh sách lớp, học sinh trong lớp và tiến độ từng học sinh ở chế độ chỉ xem.
- Cổng người lớn (phép nhân hai chữ số × một chữ số) trước tab Tiến độ, Đổi hồ sơ, Đăng xuất, xác nhận mức trợ giúp và thử mức mở rộng; trả lời đúng thì mở khóa 5 phút, khóa lại khi đổi hồ sơ/đăng xuất. Cổng chỉ chống trẻ bấm nhầm, **không phải cơ chế bảo mật**; quyền truy cập vẫn do backend kiểm tra.
- 12 học liệu gốc ngắn, 30 câu hỏi, 3 kỹ năng × 2 mức × 2 bài; mỗi kỹ năng/mức có 5 câu khác nhau. Nội dung là **bản mẫu chưa được giáo viên rà soát**.
- Chấm bài tại máy chủ; API học liệu không trả đáp án/giải thích trước khi nộp.
- Gửi cả hoạt động trong một giao dịch; `requestId` UUID chống trùng, khóa theo hồ sơ để tuần tự hóa gửi đồng thời. Cùng mã với nội dung khác trả 409.
- Phản hồi sau lưu, tiến độ, số câu có trợ giúp/chưa rõ trợ giúp và quy tắc gợi ý có giải thích.
- 3 hồ sơ mô phỏng: Bạn Mây chưa có dữ liệu; Bạn Sóc có 5 câu sai cần củng cố; Bạn Nắng có 5 câu đúng để minh họa gợi ý mức mở rộng.
- Đọc tiếng Việt bằng TextToSpeech của thiết bị (cần cài giọng tiếng Việt). Văn bản luôn hiển thị khi tắt tiếng; âm thanh dừng khi tạm nghỉ, chuyển nền hoặc rời bài.
- Bản nháp, câu đã chọn và mã gửi được giữ qua SavedStateHandle khi Android tái tạo màn hình/tiến trình còn trạng thái khôi phục. Sau process death cần đăng nhập lại để mở bản nháp. Đây **chưa phải kho lưu offline bền vững** khi force-stop, xóa task hoặc xóa dữ liệu.

## Quy tắc gợi ý

1. Chọn lượt trả lời **đầu tiên của từng câu hỏi + phiên bản**, sau đó mới lọc cửa sổ 14 ngày và mức trợ giúp `NONE`. Không thay câu sai hoặc câu có trợ giúp đầu tiên bằng lượt làm lại tốt hơn.
2. Nhóm riêng theo kỹ năng, mức bài và chế độ `TEXT`/`AUDIO`. Chữ lớn/TalkBack/nghe đọc không được coi là trợ giúp nội dung.
3. Dưới 3 câu hợp lệ: chưa đủ dữ liệu; từ 3 câu và dưới 60%: củng cố; còn lại luyện tiếp.
4. Ít nhất 5 câu và từ 80% tại mức cơ bản: đề xuất thử mức mở rộng. Giao diện yêu cầu trẻ muốn tiếp tục và người lớn xác nhận trước khi mở bài qua gợi ý. Đây là xác nhận giao diện, chưa có bản ghi đồng ý hoặc chính sách chuyển mức cưỡng chế trên backend. Danh sách bài vẫn cho phép người lớn chọn mức trực tiếp như phạm vi mẫu.
5. Nếu nhiều nhóm đủ điều kiện, bản mẫu ưu tiên nhóm cần củng cố, sau đó nhóm có thể mở rộng, rồi nhóm luyện tiếp. Thứ tự kỹ năng xác định ổn định; chưa tối ưu lựa chọn giữa nhiều kỹ năng.

`completedActivities` là số lượt hoạt động đã được lưu, kể cả làm lại; không phải số học liệu duy nhất hay tỷ lệ đúng. Các bộ đếm tổng câu trả lời gồm mọi lượt; tỷ lệ đúng phục vụ gợi ý chỉ dùng các câu đầu hợp lệ trong cửa sổ nêu trên. Lượt thiếu xác nhận trợ giúp mặc định `UNKNOWN`, không tự tính thành không trợ giúp.

## Cấu trúc để làm tiếp

```text
backend/src/main/java/vn/edu/uet/learning/
  ApiController.java          REST API
  LearningService.java        Chấm, lưu, chống trùng, tiến độ
  RecommendationEngine.java  Quy tắc và lời giải thích
  SecurityConfig.java        Xác thực, đọc tài khoản từ DB
  Account.java               Tài khoản và vai trò
  ProfileAccess.java         Quyền đọc/ghi hồ sơ, lớp của giáo viên
  ProfileService.java        Tạo/sửa hồ sơ và cấu hình (ProfileSettings.java)
  CaregiverLink.java, SchoolClass.java, ClassMember.java
  Profile.java               Hồ sơ và tài khoản tạo hồ sơ
  Submission.java, Answer.java, Repositories.java
  Catalog.java, DemoData.java
backend/src/main/resources/lessons.json
backend/src/test/             Kiểm thử API và quy tắc
android/app/src/main/java/vn/edu/uet/learning/
  MainActivity.kt             Điều hướng, hộp thoại và nghe đọc
  ui/LearningTheme.kt         Màu sắc, chữ và hình dạng
  ui/DesignSystem.kt          Thẻ, nút, biểu tượng và minh họa
  ui/HomeScreens.kt           Đăng nhập, hồ sơ, trang chủ, kho bài, tiến độ
  ui/LessonScreen.kt          Từng câu hỏi, tạm nghỉ và kết quả
  ui/TeacherScreens.kt        Lớp, học sinh và tiến độ cho giáo viên
  ui/ProfileEditor.kt         Tạo/sửa hồ sơ và cấu hình của con
  ui/AdultGate.kt             Cổng người lớn
  ui/TopBar.kt                Thanh trên cùng: tên màn, quay lại, khu vực người lớn
  ui/LearningViewModel.kt     Trạng thái, bản nháp, gọi API, gửi lại
  data/Api.kt, Models.kt      Kết nối và hợp đồng dữ liệu
scripts/                     Chạy backend, kiểm thử, tạo lại học liệu
docs/API.md                  Endpoint và ví dụ dữ liệu
docs/NEXT_STEPS.md           Giới hạn và phân công phát triển tiếp
```

Học liệu được đọc từ JSON trên máy chủ. Sửa trực tiếp `lessons.json` rồi khởi động lại backend; tăng `version` khi đổi nội dung/đáp án của câu đã có dữ liệu. Script `python scripts/create_catalog.py` tạo lại toàn bộ JSON từ nguồn biên soạn trong script (ghi đè sửa tay).

Dữ liệu demo chỉ được nạp khi cơ sở dữ liệu chưa có hồ sơ. Sau 14 ngày, dữ liệu cũ không còn đủ điều kiện gợi ý; đó là hành vi của cửa sổ thời gian. Để dựng lại demo mà không xóa dữ liệu cũ, chạy backend với `SPRING_DATASOURCE_URL=jdbc:h2:file:./data/demo-lan-2` để dùng kho mới.

## Kiểm tra

```powershell
.\scripts\test-backend.ps1
cd android
.\gradlew.bat assembleDebug
```

Kiểm thử backend bao phủ đăng nhập, cách ly hồ sơ, không lộ đáp án trước nộp, nộp bài, chống trùng, xung đột mã gửi, dữ liệu sai, ba trạng thái demo, cửa sổ 14 ngày, câu đầu có trợ giúp, tách chế độ/mức và ngưỡng 60%/80%. Kết quả kiểm tra thực tế của lần bàn giao nằm ở `docs/VERIFICATION.md`.

Kiểm tra thủ công tiếp: màn hình nhỏ/máy tính bảng, TalkBack, chữ hệ thống lớn, tắt tiếng, xoay màn hình, chuyển nền, tạm nghỉ, mất mạng khi gửi và gửi lại. Khả năng dùng được với trẻ phải được đánh giá thực tế; code nhãn điều khiển chưa thay thế cho kiểm thử tiếp cận.

## Tài liệu công nghệ

- [Spring Boot 3.5 — yêu cầu hệ thống](https://docs.spring.io/spring-boot/3.5/system-requirements.html)
- [Android Gradle Plugin — tương thích Gradle](https://developer.android.com/build/releases/about-agp)

Phiên bản được khóa để tái hiện bộ mẫu, không có nghĩa là phiên bản mới nhất. Android dùng AGP 8.9.2 / Gradle 8.11.1 / Kotlin 2.1.20 / API 35; backend dùng Spring Boot 3.5.7 / Java target 17.

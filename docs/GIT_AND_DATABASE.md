# Làm việc nhóm qua Git và quản lý database

## Đưa gì lên Git?

Đưa mã nguồn Android/backend, Maven/Gradle Wrapper, cấu hình mẫu, `compose.yaml`, học liệu JSON, test và tài liệu lên cùng một repository. Không đưa database đang chạy, thư mục `.tools`, file build, APK/JAR, `.env`, mật khẩu thật hay khóa ký Android lên Git. `.gitignore` đã loại các mục này; `.env.example` chỉ chứa cấu hình demo công khai.

APK/JAR có thể đính kèm vào GitHub Releases khi cần phát bản demo; mã nguồn trong repository vẫn là nơi nhóm làm việc chính. Mỗi người làm nhánh riêng và gửi pull request để kiểm tra trước khi ghép vào `main`.

Repository Git chỉ chia sẻ tệp và lịch sử thay đổi. Đẩy code lên GitHub không tự chạy backend hay tạo một MySQL online.

## Database khi mỗi người phát triển

Mỗi thành viên dùng **database riêng**, cùng cấu trúc và dữ liệu mẫu. Không cần dùng chung dữ liệu sống hoặc gửi file database qua lại.

Hai cách chạy hiện có:

1. Chạy nhanh: H2 dạng file, tự tạo khi khởi động backend; mỗi máy có `backend/data/` riêng, đã bỏ qua trong Git.
2. Phát triển tính năng DB/tích hợp: dùng MySQL 8.4 để gần môi trường demo. Có thể cài MySQL sẵn trên máy hoặc dùng Docker Compose.

Nếu dùng Docker Desktop (cần cài riêng), chạy tại thư mục gốc dự án:

```powershell
docker compose up -d mysql
.\scripts\run-backend.ps1 -MySql
```

Các giá trị mặc định chỉ dành cho local demo: database `learning`, user `learning`, password `learning_dev`; tài khoản quản trị MySQL có mật khẩu `root_dev_only`. Không dùng các giá trị này trên máy chủ công khai. Đợi MySQL sẵn sàng trước khi chạy backend.

`compose.yaml` chỉ tạo container MySQL, không chạy backend. Dữ liệu MySQL lưu trong Docker volume `learning_mysql` của dự án, tách biệt khỏi thư mục Git. Dừng/xóa container thông thường vẫn giữ volume; xóa volume sẽ làm mất dữ liệu trong đó.

Nếu tự cài MySQL, tạo database `learning` và user riêng có quyền trên database đó, rồi cấu hình terminal trước khi chạy:

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/learning?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC'
$env:DB_USER = 'learning'
# Đặt DB_PASSWORD theo tài khoản MySQL trên máy, sau đó chạy:
.\scripts\run-backend.ps1 -MySql
```

Nếu sửa mật khẩu trong `.env`, lưu ý: Docker Compose đọc file này nhưng backend chạy bằng Maven/Java trên máy **không tự đọc**. Cần đặt biến môi trường `DB_PASSWORD` tương ứng trong terminal chạy backend. Thay biến mật khẩu không tự đổi mật khẩu tài khoản MySQL trong một volume đã khởi tạo.

## Cấu trúc và dữ liệu mẫu hiện lấy từ đâu?

- Các entity `Profile`, `Submission`, `Answer` định nghĩa ba bảng dữ liệu hiện có: `learner_profiles`, `submissions`, `answers`.
- Cấu trúc bảng do **Flyway** tạo từ các file SQL trong `backend/src/main/resources/db/migration/`. Hibernate chỉ kiểm tra entity có khớp bảng không (`ddl-auto=validate`), không tự sửa bảng.
- `DemoData` tự nạp hồ sơ và kết quả mô phỏng khi database chưa có hồ sơ, nếu `SEED_DEMO=true` (mặc định).
- Học liệu/câu hỏi hiện nằm ở `backend/src/main/resources/lessons.json`, chưa là các bảng có chức năng CRUD.
- Tài khoản nằm trong bảng `accounts` (migration `V2__accounts.sql`). `DemoData` tạo `parent`, `other-parent`, `teacher` nếu chưa có, kể cả trên database cũ đã có hồ sơ; mật khẩu và mã băm không nằm trong file SQL hay Git.
- Cấu hình theo hồ sơ nằm ở `profile_settings` (migration `V4__profile_settings.sql`), có cột `version` để chặn hai người ghi đè nhau.
- Quyền xem hồ sơ nằm ở `caregiver_profiles` (người chăm sóc–trẻ), `classes` và `class_members` (giáo viên–lớp), migration `V3__access_relations.sql`. Cột `learner_profiles.owner` giờ chỉ ghi tài khoản đã tạo hồ sơ, không dùng để kiểm tra quyền. `DemoData` gắn người chăm sóc cho hồ sơ cũ chưa có liên kết và tạo "Lớp 3A (mô phỏng)" cho `teacher`.
- Database H2 và MySQL độc lập; chuyển profile không tự chuyển dữ liệu.

Sau khi clone, mỗi người khởi động backend để có dữ liệu demo trên máy mình. Không cần import file database của người khác.

## Khi cả nhóm thay đổi cấu trúc bảng

Mọi thay đổi bảng đi qua **Flyway**. Backend chạy các file migration còn thiếu mỗi khi khởi động và ghi lại trong bảng `flyway_schema_history`, nên mỗi file chỉ chạy một lần trên mỗi database.

```text
backend/src/main/resources/db/migration/
  h2/V1__baseline.sql      ← dùng khi chạy H2 (mặc định và khi test)
  mysql/V1__baseline.sql   ← dùng khi chạy profile mysql
```

H2 và MySQL khác kiểu cột (ví dụ `boolean`/`bit`, `timestamp with time zone`/`datetime(6)`, `clob`/`longtext`), nên mỗi loại có thư mục riêng (`spring.flyway.locations: classpath:db/migration/{vendor}`).

Quy tắc khi thêm hoặc đổi bảng:

1. Tạo file mới với số tiếp theo, ví dụ `V2__accounts.sql`, **trong cả `h2/` và `mysql/`**, cùng tên và cùng ý nghĩa.
2. Sửa entity Java cho khớp. Nếu entity và bảng lệch nhau, backend báo lỗi `Schema validation` ngay khi khởi động.
3. **Không sửa file migration đã merge.** Muốn đổi tiếp thì thêm file mới (`V3__…`).
4. Trước khi tạo file, báo nhóm số version định dùng; nếu hai nhánh cùng dùng một số, người merge sau đổi sang số kế tiếp.
5. `mvn test` chạy migration H2 trên database tạm; với MySQL cần chạy thử `docker compose up -d mysql` rồi khởi động backend với profile `mysql`.

**Database đã có từ trước khi có Flyway** (ví dụ `backend/data/learning.mv.db` hoặc MySQL đã chạy bản cũ): không cần xóa. Lần khởi động đầu, Flyway thấy bảng đã có nên chỉ ghi nhận database đang ở version 1 (`baseline-on-migrate`), giữ nguyên dữ liệu và chạy tiếp từ `V2`. Đã thử trên bản sao DB H2 cũ và một MySQL dựng theo cấu trúc Hibernate cũ. Nếu DB cũ bị sửa tay khác cấu trúc gốc và backend báo lỗi `Schema validation`, sao lưu rồi tạo DB mới (đổi `SPRING_DATASOURCE_URL` hoặc xóa `backend/data/`).

## Khi cần demo chung

Triển khai một backend HTTPS và một MySQL riêng trên máy chủ. Cả nhóm cài Android và dùng cùng địa chỉ backend. Android chỉ gọi API, không kết nối MySQL trực tiếp.

```text
Android của các thành viên → Backend HTTPS → MySQL của bản demo
```

Mật khẩu DB đặt trong cấu hình bí mật của môi trường triển khai, không commit vào repository. Backend mới là thành phần có quyền kết nối DB. Dữ liệu thật cần sao lưu riêng; Git không thay thế sao lưu database. Tách database demo khỏi dữ liệu phát triển; việc thu dữ liệu từ trẻ là bước sau khi hoàn thiện quy trình đồng ý và quản lý dữ liệu.

Tài liệu chính thức: [Docker volumes](https://docs.docker.com/engine/storage/volumes/), [biến môi trường Compose](https://docs.docker.com/compose/how-tos/environment-variables/variable-interpolation/), [khởi tạo database và migration trong Spring Boot](https://docs.spring.io/spring-boot/how-to/data-initialization.html).

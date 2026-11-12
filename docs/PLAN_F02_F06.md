# Kế hoạch triển khai F02–F06 — tài khoản, quan hệ truy cập, hồ sơ/cấu hình, chế độ người lớn

Ngày lập: 12/11/2026. Mốc mã nguồn: `f0e2a14`. Phạm vi: F02, F03, F04, F05, F06 trong [FEATURE_BACKLOG.md](FEATURE_BACKLOG.md), tương ứng CR03 (phần cần cho tài khoản), CR04, CR05 trong [COREACH_TASKS.md](COREACH_TASKS.md).

Ước lượng tổng: **khoảng 11–12 ngày làm việc**, chia thành 6 PR nhỏ. Nếu cần kịp G2, xem mục 4 về cách thu gọn.

## 0. Chuẩn bị (0,5 ngày)

- [ ] Cập nhật người phụ trách F02–F06 và CR03/CR04 trong COREACH_TASKS/FEATURE_BACKLOG cho đúng phân công mới; báo Mạnh để tránh hai người cùng sửa `SecurityConfig`, `Profile`, `Repositories`.
- [ ] Chốt nhanh với nhóm (ghi vào bảng quyết định mục 6 của backlog):
  - **Q05 — xác thực:** giữ HTTP Basic + tài khoản lưu DB cho bản nộp (đề xuất), JWT không bắt buộc.
  - **Q05 — cổng người lớn:** câu đố phép nhân (đề xuất) hay nhấn giữ / mã PIN.
  - **Q03 — giáo viên:** chỉ xem hồ sơ trong lớp, không nộp bài và không sửa hồ sơ (đề xuất).
  - **Dữ liệu cá nhân của trẻ:** chỉ lưu tên gọi, màu/biểu tượng và nhóm tuổi (6–7, 8–9, 10–11); không lưu ngày sinh, họ tên đầy đủ, trường lớp thật (giảm rủi ro F28).
- [ ] Mỗi giai đoạn dưới đây làm trên một nhánh riêng, ví dụ `feature/CR04-accounts-db`, PR ghi mã CR và F.

## 1. F06 — Cổng người lớn trên Android (1 ngày) — PR 1

Làm trước vì không phụ thuộc backend, nhanh có kết quả để demo.

- [x] Tạo composable `AdultGate(onPass, onDismiss)` trong `ui/AdultGate.kt`: phép nhân ngẫu nhiên hai chữ số × một chữ số (ví dụ `14 × 6`, khó hơn bảng cửu chương với trẻ lớp 4–5), ô nhập số, sai 3 lần thì đổi câu hỏi. Có nhãn TalkBack, thông báo lỗi dạng live region, nút ≥ 48dp.
- [x] Thêm vào `LearningViewModel` trạng thái `adultUnlockedUntil` (mở khóa trong 5 phút, giữ qua `SavedStateHandle`), xóa khi đăng xuất/đổi hồ sơ.
- [x] Đặt cổng trước: tab **Tiến độ** (cả thanh dưới và thẻ "Dành cho người đồng hành"), **Đổi hồ sơ** (trang chủ và menu), **Đăng xuất**, nút **Người lớn xác nhận** mức trợ giúp trong bài. Thay ô "Người lớn xác nhận thử mức mở rộng" bằng việc qua cổng. Màn hình tạo/sửa hồ sơ và cấu hình gắn cổng ở giai đoạn 6.
- [x] Ghi rõ trong README/báo cáo: cổng chỉ chống trẻ bấm nhầm, **không phải cơ chế bảo mật**; quyền thật được kiểm tra ở backend (giai đoạn 3–4).
- **Xong khi:** trẻ không vào được Tiến độ/Cấu hình mà không qua câu đố; người lớn chỉ phải trả lời 1 lần trong 5 phút; chạy được với chữ lớn.

## 2. Flyway và cấu trúc dữ liệu gốc (1 ngày) — PR 2

Bỏ qua nếu Mạnh đã làm CR03; khi đó dùng migration của Mạnh.

- [ ] Thêm `flyway-core` và `flyway-mysql` vào `backend/pom.xml`.
- [ ] Tạo `src/main/resources/db/migration/V1__baseline.sql` cho 3 bảng hiện có (`learner_profiles`, `submissions`, `answers`). Cách lấy DDL nhanh: bật `spring.jpa.properties.jakarta.persistence.schema-generation.scripts.*` một lần để Hibernate xuất script, rồi chỉnh tay. Viết SQL chạy được trên cả MySQL và H2 (chạy H2 với `MODE=MySQL`).
- [ ] Đổi `ddl-auto: update` thành `validate` trong `application.yml`; test dùng Flyway thay vì `create-drop`.
- [ ] DB cũ đã có bảng: đặt `spring.flyway.baseline-on-migrate=true` hoặc hướng dẫn tạo DB demo mới (`backend/data/` mới). Ghi vào [GIT_AND_DATABASE.md](GIT_AND_DATABASE.md).
- [ ] Chạy thử với `docker compose up -d mysql` + profile `mysql`.
- **Xong khi:** DB trống dựng được từ migration trên cả H2 và MySQL; 11 test hiện có vẫn đạt.

## 3. F02 — Tài khoản lưu trong DB (1,5 ngày) — PR 3

- [ ] `V2__accounts.sql`: bảng `accounts(id, username UNIQUE, password_hash, display_name, role, enabled, created_at)`; `role` ∈ `PARENT`, `TEACHER`.
- [ ] Entity `Account`, `AccountRepository.findByUsername`.
- [ ] Thay `InMemoryUserDetailsManager` trong `SecurityConfig.java` bằng `UserDetailsService` đọc từ `AccountRepository`; giữ BCrypt, HTTP Basic, stateless, entry point trả JSON như cũ.
- [ ] `DemoData` tạo tài khoản `parent`, `other-parent` và thêm `teacher` nếu chưa tồn tại, mật khẩu từ `app.demo-password`. **Không** đặt hash mật khẩu trong file SQL.
- [ ] `/me` trả vai trò thật từ DB thay vì chuỗi `"PARENT"` cố định.
- [ ] Test: đăng nhập sau khi khởi động lại context vẫn được; sai mật khẩu 401; tài khoản `enabled=false` bị 401; `/me` trả đúng vai trò.
- **Xong khi:** không còn tài khoản cứng trong code; tất cả test cũ đạt.

## 4. F03 — Quan hệ người chăm sóc–trẻ, giáo viên–lớp (2 ngày) — PR 4

- [ ] `V3__access_relations.sql`:
  - `caregiver_profiles(account_id, profile_id, PRIMARY KEY(account_id, profile_id))` — cho phép một trẻ có nhiều người chăm sóc.
  - `classes(id, name, teacher_account_id)` và `class_members(class_id, profile_id)`.
  - Chuyển dữ liệu: `INSERT INTO caregiver_profiles SELECT a.id, p.id FROM learner_profiles p JOIN accounts a ON a.username = p.owner`. Giữ cột `owner` đến khi mọi chỗ đã đổi, sau đó bỏ ở `V4`.
- [ ] Tạo một lớp kiểm tra quyền dùng chung, ví dụ `ProfileAccess` với `requireRead(profileId, user)` và `requireWrite(profileId, user)`:
  - người chăm sóc: đọc + ghi (nộp bài, sửa hồ sơ, cấu hình);
  - giáo viên: chỉ đọc tiến độ hồ sơ trong lớp mình;
  - còn lại: 404 nếu không tồn tại, 403 nếu ngoài quyền (giữ hành vi hiện tại).
- [ ] Thay `LearningService.owned()` và đoạn kiểm tra `owner` trong `submit()` bằng `ProfileAccess`. Giữ khóa `lockById` trong `submit`.
- [ ] `GET /profiles` trả hồ sơ theo quan hệ người chăm sóc. Thêm tối thiểu `GET /classes` và `GET /classes/{id}/profiles` cho giáo viên (F26 là P1, không làm thêm).
- [ ] `DemoData` tạo một lớp mẫu cho `teacher` gồm 2 hồ sơ mô phỏng.
- [ ] Test: phụ huynh A không thấy hồ sơ của B; giáo viên thấy hồ sơ trong lớp nhưng bị 403 khi nộp bài/sửa; giáo viên không thấy hồ sơ ngoài lớp; người chăm sóc thứ hai được gán thì truy cập được.
- **Xong khi:** mọi endpoint đọc/ghi hồ sơ đi qua `ProfileAccess`; có ca thử ngoài phạm vi cho từng endpoint.

## 5. F04/F05 — API tạo/sửa hồ sơ và cấu hình (2 ngày) — PR 5

- [ ] `V5__profile_settings.sql`:
  - thêm vào `learner_profiles`: `avatar` (mã màu/biểu tượng), `age_group`, `archived`, `created_at`;
  - bảng `profile_settings(profile_id PK, large_text, tts_enabled, reduce_motion, default_mode, goal_skill, goal_level, updated_at, version)`.
- [ ] Endpoint mới:

  | Method | Path | Ghi chú |
  |---|---|---|
  | POST | `/profiles` | Tạo hồ sơ (id UUID, `simulated=false`), tự gán người chăm sóc là tài khoản hiện tại, tạo cấu hình mặc định; giáo viên bị 403 |
  | PUT | `/profiles/{id}` | Sửa tên, biểu tượng, nhóm tuổi |
  | GET | `/profiles/{id}/settings` | Đọc cấu hình |
  | PUT | `/profiles/{id}/settings` | Ghi cấu hình; gửi kèm `version`, sai version trả 409 |

  Chưa làm xóa cứng hồ sơ; yêu cầu xóa dữ liệu thuộc F27.
- [ ] Kiểm tra hợp lệ: tên 1–40 ký tự, nhóm tuổi và mục tiêu trong danh sách cho phép, tối đa 10 hồ sơ mỗi tài khoản; lỗi trả JSON `{"message": ...}` tiếng Việt qua `ApiErrors`.
- [ ] Cập nhật [API.md](API.md).
- [ ] Test: tạo rồi đọc lại đúng; hai hồ sơ giữ cấu hình độc lập; sửa hồ sơ ngoài quyền 403; dữ liệu sai 400; ghi đè version cũ 409.

## 6. F04/F05 — Màn hình Android (2,5 ngày) — PR 6

- [ ] `data/Models.kt`, `data/Api.kt`: thêm model `ProfileSettings`, `ProfileInput` và các endpoint ở giai đoạn 5.
- [ ] `ProfilesScreen`: nút **Thêm hồ sơ** (qua cổng người lớn), trạng thái trống khi tài khoản chưa có hồ sơ.
- [ ] Màn hình mới `ProfileEditScreen`: tên, chọn biểu tượng/màu, nhóm tuổi, mục tiêu kỹ năng và mức bài.
- [ ] Màn hình mới `SettingsScreen` theo hồ sơ: chữ lớn, nghe đọc, giảm chuyển động, chế độ mặc định. Mở từ menu tài khoản, qua cổng người lớn.
- [ ] `LearningViewModel`: tải cấu hình khi `selectProfile`; `largeText` lấy từ cấu hình hồ sơ thay cho biến dùng chung hiện tại; lưu cấu hình qua API, báo lỗi và cho thử lại khi lưu thất bại; đổi hồ sơ không mang bản nháp hay cấu hình của hồ sơ cũ.
- [ ] Áp dụng `reduce_motion`: tắt hoặc rút ngắn hiệu ứng chuyển cảnh nếu có (liên quan F16).
- [ ] Kiểm tra trên máy ảo: tạo 2 hồ sơ với cấu hình khác nhau, đăng xuất, đăng nhập lại, cấu hình đúng từng hồ sơ; mất mạng khi lưu có thông báo rõ.

## 7. Tích hợp, kiểm tra và tài liệu (1–1,5 ngày)

- [ ] Chạy toàn bộ test backend trên H2; chạy luồng chính với MySQL qua Docker Compose.
- [ ] `assembleDebug` + `lintDebug`; chạy luồng UI trên máy ảo: đăng nhập → tạo hồ sơ → cấu hình → làm bài → tiến độ (qua cổng) → đổi hồ sơ.
- [ ] Cập nhật README (tài khoản demo mới, giáo viên), [VERIFICATION.md](VERIFICATION.md) (kết quả thật), bảng theo dõi mục 7 của [FEATURE_BACKLOG.md](FEATURE_BACKLOG.md).
- [ ] Nhờ một thành viên khác kiểm tra chéo trước khi chuyển F02–F06 sang "Đã nghiệm thu".

## 8. Thứ tự và phụ thuộc

```text
0 Chuẩn bị ─┬─ 1 F06 cổng người lớn (Android, độc lập)
            └─ 2 Flyway ─ 3 F02 tài khoản ─ 4 F03 quan hệ ─ 5 API hồ sơ/cấu hình ─ 6 UI hồ sơ/cấu hình ─ 7 Tích hợp
```

Giai đoạn 6 có thể bắt đầu sớm bằng dữ liệu giả ngay khi hợp đồng API ở giai đoạn 5 đã chốt.

## 9. Nếu cần thu gọn để kịp G2

1. Giáo viên–lớp (một phần giai đoạn 4): chỉ tạo bảng và dữ liệu mẫu, để endpoint `/classes` sang G3.
2. Cấu hình (giai đoạn 5–6): giữ chữ lớn, nghe đọc, mục tiêu kỹ năng; để giảm chuyển động và chế độ mặc định sau.
3. Không cắt: kiểm tra quyền ở backend, test ngoài phạm vi, migration.

## 10. Rủi ro

| Rủi ro | Cách xử lý |
|---|---|
| Trùng việc với Mạnh (CR03, CR07 cũng sửa schema) | Chốt ai giữ thư mục migration; đánh số version theo thứ tự merge |
| DB H2 cũ không khớp migration | Dùng `baseline-on-migrate` hoặc tạo DB demo mới; ghi trong hướng dẫn |
| Đổi `owner` sang bảng quan hệ làm hỏng test cũ | Giữ cột `owner` đến khi chuyển xong, chạy test sau mỗi bước |
| Cổng người lớn bị hiểu là bảo mật | Ghi rõ trong README và báo cáo; quyền thật nằm ở backend |

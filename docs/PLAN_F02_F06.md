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

- [x] Thêm `flyway-core` và `flyway-mysql` vào `backend/pom.xml`.
- [x] Tạo `V1__baseline.sql` cho 3 bảng hiện có, lấy từ DDL Hibernate xuất ra. H2 và MySQL khác kiểu cột nên tách hai thư mục `db/migration/h2/` và `db/migration/mysql/` (`locations: classpath:db/migration/{vendor}`); mỗi migration sau phải có ở cả hai.
- [x] Đổi `ddl-auto: update` thành `validate` trong `application.yml`; test dùng Flyway thay vì `create-drop`.
- [x] DB cũ đã có bảng: bật `baseline-on-migrate`, ghi hướng dẫn vào [GIT_AND_DATABASE.md](GIT_AND_DATABASE.md).
- [x] Chạy thử với `docker compose up -d mysql` + profile `mysql`: DB mới, khởi động lại, DB MySQL kiểu cũ và bản sao DB H2 cũ đều đạt.
- **Xong khi:** DB trống dựng được từ migration trên cả H2 và MySQL; 11 test hiện có vẫn đạt.

## 3. F02 — Tài khoản lưu trong DB (1,5 ngày) — PR 3

- [x] `V2__accounts.sql` (cả `h2/` và `mysql/`): bảng `accounts(id, username UNIQUE, password_hash, display_name, role, enabled, created_at)`; `role` ∈ `PARENT`, `TEACHER` (ràng buộc check). `role` lưu dạng chuỗi như `mode`/`assistance` hiện có.
- [x] Entity `Account`, `AccountRepository.findByUsername`.
- [x] Thay `InMemoryUserDetailsManager` trong `SecurityConfig.java` bằng `UserDetailsService` đọc từ `AccountRepository`; giữ BCrypt (qua `DelegatingPasswordEncoder`, hash có tiền tố `{bcrypt}`), HTTP Basic, stateless, entry point trả JSON như cũ.
- [x] `DemoData` tạo tài khoản `parent`, `other-parent` và thêm `teacher` nếu chưa tồn tại, mật khẩu từ `app.demo-password`. **Không** đặt hash mật khẩu trong file SQL. Dữ liệu mẫu được tạo trước khi server nhận request, tránh lần đăng nhập đầu sau khởi động bị 401.
- [x] `/me` trả `username`, `displayName`, `role` thật từ DB.
- [x] Test: tài khoản đọc từ DB, sai mật khẩu và tài khoản không tồn tại 401, `enabled=false` 401, `/me` đúng vai trò, mã băm không chứa mật khẩu, tạo mẫu không trùng. Khởi động lại, tắt tài khoản trong DB, nâng cấp từ DB H2 cũ đã thử thủ công trên MySQL/H2.
- **Xong khi:** không còn tài khoản cứng trong code; tất cả test cũ đạt.

## 4. F03 — Quan hệ người chăm sóc–trẻ, giáo viên–lớp (2 ngày) — PR 4

- [x] `V3__access_relations.sql` (cả `h2/` và `mysql/`):
  - `caregiver_profiles(id, account_id, profile_id, UNIQUE(account_id, profile_id))` — cho phép một trẻ có nhiều người chăm sóc. Dùng khóa `id` riêng cho entity đơn giản, ràng buộc unique giữ không trùng.
  - `classes(id, name, teacher_account_id, created_at)` và `class_members(id, class_id, profile_id, UNIQUE)`; có khóa ngoại tới `accounts`/`learner_profiles`.
  - Chuyển dữ liệu `owner` → `caregiver_profiles` bằng `INSERT … SELECT`. DB nâng thẳng từ V1 chưa có tài khoản lúc migration chạy, nên `DemoData` gắn bù người chăm sóc cho hồ sơ chưa có liên kết nào.
  - Giữ cột `owner` làm "tài khoản đã tạo hồ sơ"; không còn dùng để kiểm tra quyền.
- [x] `ProfileAccess` với `checkRead(profileId, user)` và `checkWrite(profileId, user)`:
  - người chăm sóc: đọc + ghi (nộp bài, sửa hồ sơ, cấu hình);
  - giáo viên: chỉ đọc tiến độ hồ sơ trong lớp mình; ghi bị 403 kèm thông báo riêng;
  - còn lại: 404 nếu không tồn tại, 403 nếu ngoài quyền.
- [x] Bỏ `LearningService.owned()` và kiểm tra `owner` trong `submit()`, thay bằng `ProfileAccess`. Giữ khóa `lockById` trong `submit`.
- [x] `GET /profiles` trả hồ sơ theo quan hệ người chăm sóc. Thêm `GET /classes` và `GET /classes/{id}/profiles` cho giáo viên.
- [x] `DemoData` tạo "Lớp 3A (mô phỏng)" cho `teacher` gồm `practice` và `advance`.
- [x] **Giao diện giáo viên trên Android** (`ui/TeacherScreens.kt`) để quyền giáo viên không chỉ nằm ở backend: danh sách lớp → học sinh → tiến độ chỉ xem; không có cổng người lớn vì không có chế độ trẻ.
- [x] Test: phụ huynh A không thấy hồ sơ của B; hồ sơ không tồn tại 404; giáo viên thấy hồ sơ trong lớp nhưng bị 403 khi nộp bài; giáo viên không thấy hồ sơ ngoài lớp; phụ huynh không xem được lớp; người chăm sóc thứ hai chỉ truy cập được sau khi được gán.
- **Xong khi:** mọi endpoint đọc/ghi hồ sơ đi qua `ProfileAccess`; có ca thử ngoài phạm vi cho từng endpoint.

## 5. F04/F05 — API tạo/sửa hồ sơ và cấu hình (2 ngày) — PR 5

- [x] `V4__profile_settings.sql` (số V4 vì không cần migration bỏ cột `owner`):
  - thêm vào `learner_profiles`: `avatar` (mã màu), `age_group`, `created_at`. Bỏ `archived` vì chưa có chức năng lưu trữ hồ sơ.
  - bảng `profile_settings(profile_id PK, large_text, tts_enabled, goal_skill, goal_level, updated_at, version)`. **Bỏ `reduce_motion` và `default_mode`**: app hiện không có hiệu ứng chuyển cảnh để giảm, và chế độ đọc/nghe tự ghi theo thao tác, nên lưu hai cấu hình này sẽ là tính năng không có tác dụng.
- [x] Endpoint mới:

  | Method | Path | Ghi chú |
  |---|---|---|
  | POST | `/profiles` | Tạo hồ sơ (id UUID, `simulated=false`), tự gán người chăm sóc là tài khoản hiện tại, tạo cấu hình mặc định; giáo viên bị 403 |
  | PUT | `/profiles/{id}` | Sửa tên, biểu tượng, nhóm tuổi |
  | GET | `/profiles/{id}/settings` | Đọc cấu hình |
  | PUT | `/profiles/{id}/settings` | Ghi cấu hình; gửi kèm `version`, sai version trả 409 |

  Chưa làm xóa cứng hồ sơ; yêu cầu xóa dữ liệu thuộc F27.
- [x] Kiểm tra hợp lệ: tên 1–40 ký tự, biểu tượng, nhóm tuổi và mục tiêu trong danh sách cho phép, tối đa 10 hồ sơ mỗi tài khoản; lỗi trả JSON `{"message": ...}` tiếng Việt cụ thể.
- [x] Cập nhật [API.md](API.md).
- [x] Test: tạo rồi đọc lại đúng; hai hồ sơ giữ cấu hình độc lập; sửa hồ sơ ngoài quyền 403; giáo viên không tạo/sửa được; dữ liệu sai 400; ghi đè version cũ 409; giới hạn 10 hồ sơ.

## 6. F04/F05 — Màn hình Android (2,5 ngày) — PR 6

Làm cùng giai đoạn 5 để API không thành tính năng ẩn.

- [x] `data/Models.kt`, `data/Api.kt`: thêm `ProfileSettings`, `ProfileInput`, `SettingsInput` và các endpoint ở giai đoạn 5.
- [x] `ProfilesScreen`: nút **Thêm hồ sơ cho con** (qua cổng người lớn), lời nhắc khi tài khoản chưa có hồ sơ.
- [x] Gộp tạo/sửa hồ sơ và cấu hình vào **một** màn `ProfileEditorScreen` (`ui/ProfileEditor.kt`): tên gọi, biểu tượng, nhóm tuổi, chữ lớn, nghe đọc, mục tiêu kỹ năng/mức. Mở từ nút thêm hồ sơ, menu "Hồ sơ và cài đặt" và trang Tiến độ; đều qua cổng người lớn.
- [x] `LearningViewModel`: tải cấu hình khi chọn hồ sơ và khi đăng nhập lại; chữ lớn theo hồ sơ, đổi ngay trên máy rồi lưu nền, lỗi lưu có thông báo; đổi hồ sơ xóa cấu hình hồ sơ cũ.
- [x] Cấu hình có tác dụng thật: tắt nghe đọc thì ẩn nút "Nghe đọc"; mục tiêu hiện ở trang chủ và chọn sẵn bộ lọc kho bài.
- [x] Kiểm tra trên máy ảo với MySQL: tạo hồ sơ có cấu hình riêng, mở bài thấy chữ lớn và không có nút nghe đọc, sửa bật nghe đọc thì nút hiện lại, đổi sang hồ sơ khác thì chữ lớn theo hồ sơ đó. Chưa thử mất mạng khi lưu.

### Rà soát giao diện sau giai đoạn 6 (12/11/2026)

Rà soát HCI trên ảnh chụp máy ảo, đã sửa 16 điểm:

- [x] Nút lưu của form hồ sơ ghim ở đáy màn hình; bỏ bộ đếm ký tự; "Biểu tượng" đổi thành "Màu hồ sơ".
- [x] Công tắc tắt có viền và núm màu xám đậm (`ContrastSwitch`); nút lọc đang chọn có dấu ✓ và viền tím (`SelectChip`).
- [x] Tắt nghe đọc thì ẩn cả đường kẻ đi kèm nút "Nghe đọc".
- [x] Mục tiêu chọn bài gợi ý đầu tiên khi chưa đủ dữ liệu (`RecommendationEngine.suggest` nhận mục tiêu); khi gợi ý theo kết quả khác mục tiêu, trang chủ ghi rõ lý do. Lưu cấu hình xong thì tải lại tiến độ.
- [x] Một bộ tên kỹ năng (`SKILL_NAMES`) cho bộ lọc, thẻ bài, tiến độ và form cài đặt.
- [x] Hồ sơ mẫu hiện nhãn "Hồ sơ mẫu" thay cho ghi chú nội bộ "Dữ liệu mô phỏng • …".
- [x] Thanh trên cùng (`ui/TopBar.kt`) có tên màn, nút quay lại thay cho các liên kết quay lại trong nội dung; bỏ khẩu hiệu lặp lại; màn của người lớn có thanh màu xanh và nhãn "Khu vực người lớn".
- [x] Trang chủ còn hai lớp tiêu đề (lời chào gộp câu hỏi "Hôm nay mình học gì nhỉ?"); bỏ nút "Đổi hồ sơ" và thẻ lối vào tiến độ khỏi trang chủ của trẻ (vẫn có trong menu và thanh dưới, qua cổng).
- [x] Chữ lớn: nút trong bài ghi "bật/tắt", lưu cho hồ sơ; form cài đặt nói rõ điều này.
- [x] Kho bài báo "Đang lọc theo mục tiêu" kèm nút "Xem mọi bài".
- [x] Dòng nhãn nhỏ viết thường, không giãn chữ; bỏ các nhãn trang trí lặp tiêu đề.
- [x] Thanh tiến độ trong bài thay bằng các đoạn theo từng câu (đã trả lời tô đậm, câu đang làm rộng hơn).

## 7. Tích hợp, kiểm tra và tài liệu (1–1,5 ngày)

- [x] Chạy toàn bộ test backend trên H2 (22 ca); gọi 28 kiểm tra API trên MySQL trống qua Docker Compose.
- [x] `assembleDebug` + `lintDebug`; luồng liền mạch trên máy ảo 13/13 bước: đăng nhập → tạo hồ sơ → cấu hình → làm bài → tiến độ (qua cổng) → đổi hồ sơ → đăng xuất → giáo viên.
- [x] Thử mất kết nối khi gửi bài, đổi chữ lớn, lưu hồ sơ; thử xoay màn hình. Phát hiện và sửa lỗi xoay màn hình đưa bài về câu 1 (lỗi có từ trước).
- [x] Cập nhật README, [VERIFICATION.md](VERIFICATION.md) lần 2, trạng thái F01–F06/F29/R02 và bảng theo dõi của [FEATURE_BACKLOG.md](FEATURE_BACKLOG.md).
- [ ] Nhờ một thành viên khác kiểm tra chéo trước khi chuyển F02–F06 sang "Đã nghiệm thu".
- [ ] Thử trên điện thoại thật: TalkBack, chữ lớn hệ thống, giọng TTS tiếng Việt.
- [ ] Đẩy nhánh `thuc` lên GitHub và mở PR.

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

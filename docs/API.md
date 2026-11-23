# API v0.1

Base URL: `http://localhost:8081/api`. Ngoại trừ `/health`, endpoint yêu cầu HTTP Basic. Dùng HTTPS khi đưa lên mạng. JSON UTF-8; timestamp UTC trên máy chủ. Mọi dữ liệu demo được đánh dấu mô phỏng trong hồ sơ.

| Method | Path | Kết quả |
|---|---|---|
| GET | `/health` | Trạng thái dịch vụ, không cần đăng nhập |
| GET | `/me` | Tài khoản đang đăng nhập |
| GET | `/profiles` | Hồ sơ tài khoản là người chăm sóc |
| POST | `/profiles` | Tạo hồ sơ `{name, avatar?, ageGroup?}` → 201; tài khoản tạo thành người chăm sóc; giáo viên 403 |
| PUT | `/profiles/{id}` | Sửa tên, biểu tượng, nhóm tuổi; chỉ người chăm sóc |
| GET | `/profiles/{id}/settings` | Cấu hình hồ sơ: `largeText`, `ttsEnabled`, `goalSkill`, `goalLevel`, `version` |
| PUT | `/profiles/{id}/settings` | Ghi cấu hình kèm `version` đang có; sai version 409; chỉ người chăm sóc |
| GET | `/classes` | Lớp tài khoản phụ trách (giáo viên); `[]` với phụ huynh |
| GET | `/classes/{id}/profiles` | Học sinh trong lớp; chỉ giáo viên của lớp, người khác 403 |
| GET | `/lessons` | 12 học liệu, không có đáp án đúng |
| GET | `/lessons/{id}` | Một học liệu và câu hỏi |
| POST | `/profiles/{id}/submissions` | Chấm và lưu toàn bộ hoạt động |
| GET | `/profiles/{id}/progress` | Tiến độ và gợi ý |

## Hồ sơ và cấu hình

- `name`: 1–40 ký tự sau khi bỏ khoảng trắng đầu/cuối. `avatar`: `LILAC`, `MINT`, `PEACH`. `ageGroup`: `6-7`, `8-9`, `10-11`. Không lưu ngày sinh.
- Hồ sơ mới có `simulated=false`, `description` là nhóm tuổi (ví dụ "8–9 tuổi"). Mỗi tài khoản tối đa 10 hồ sơ.
- Cấu hình mặc định: `largeText=false`, `ttsEnabled=true`, chưa có mục tiêu. `goalSkill`: `DETAIL`, `SEQUENCE`, `MAIN_IDEA`; `goalLevel`: `BASIC`, `EXTENDED`; cả hai có thể bỏ trống.
- Ứng dụng dùng cấu hình như sau: chữ lớn theo từng hồ sơ; tắt nghe đọc thì ẩn nút "Nghe đọc"; mục tiêu hiện ở trang chủ và chọn sẵn bộ lọc kho bài. Khi hồ sơ **chưa đủ dữ liệu** (`INSUFFICIENT_DATA`), bài gợi ý đầu tiên lấy theo mục tiêu và `reason` nói rõ điều đó; khi đã đủ dữ liệu, quy tắc củng cố/mở rộng/luyện tiếp quyết định như cũ, không theo mục tiêu.
- Lỗi dữ liệu trả 400 kèm thông báo tiếng Việt cụ thể (tên, biểu tượng, nhóm tuổi, kỹ năng, mức).

## Gửi bài

Mã hồ sơ mẫu: `new`, `practice`, `advance`. Hồ sơ `private` chỉ thuộc `other-parent`.

Quyền truy cập hồ sơ: người chăm sóc (bảng `caregiver_profiles`) được đọc tiến độ và gửi bài; giáo viên được **đọc** tiến độ hồ sơ trong lớp mình phụ trách nhưng gửi bài bị 403. Tài khoản mẫu `teacher` phụ trách "Lớp 3A (mô phỏng)" gồm `practice` và `advance`.

```json
{
  "requestId": "3627e706-f9ef-4fc5-b4c8-dc514f4b9dc4",
  "lessonId": "detail-basic-1",
  "mode": "TEXT",
  "assistance": "NONE",
  "answers": [
    {"questionId": "detail-basic-1-q1", "version": 1, "selectedIndex": 0},
    {"questionId": "detail-basic-1-q2", "version": 1, "selectedIndex": 1},
    {"questionId": "detail-basic-1-q3", "version": 1, "selectedIndex": 2}
  ]
}
```

- `requestId`: UUID mới cho hoạt động mới; khi mất phản hồi phải gửi lại **cùng mã, cùng nội dung và cùng thứ tự câu**. Backend so sánh payload đã chuẩn hóa bằng Jackson nhưng không sắp xếp danh sách câu.
- `mode`: `TEXT` hoặc `AUDIO` (nghe kèm văn bản).
- `assistance`: `NONE`, `HINT`, `ADULT`, `UNKNOWN`. Ghi ở cấp hoạt động cho mẫu này; mức theo từng câu là phần mở rộng.
- `selectedIndex`: bắt đầu từ 0. Phải đủ câu, đúng phiên bản và không lặp câu hỏi.
- Backend khóa hồ sơ trong giao dịch; lưu submission và từng answer rồi mới xác nhận `saved=true`.
- Gửi lại cùng mã không thêm bản ghi; dùng cùng mã với dữ liệu khác trả 409.

Phản hồi gồm `submissionId`, `requestId`, `correct`, `total`, `saved` và `feedback`. Mỗi feedback có câu hỏi, đúng/sai, chỉ số đáp án đúng và giải thích. Các dữ liệu này chỉ xuất hiện sau nộp bài.

Ví dụ gọi từ PowerShell:

```powershell
$rawCredential = [Text.Encoding]::UTF8.GetBytes('parent:demo12345')
$headers = @{ Authorization = 'Basic ' + [Convert]::ToBase64String($rawCredential) }
Invoke-RestMethod http://localhost:8081/api/profiles -Headers $headers
Invoke-RestMethod http://localhost:8081/api/profiles/new/progress -Headers $headers
```

## Lỗi

Lỗi ứng dụng trả JSON `{"message":"..."}`: 400 dữ liệu không hợp lệ, 401 chưa đăng nhập/sai mật khẩu, 403 hồ sơ ngoài quyền, 404 không tồn tại, 409 mã gửi bị dùng cho nội dung khác. Lỗi hạ tầng không có cam kết cùng định dạng; Android có thông báo dự phòng theo mã HTTP.

## Giới hạn hợp đồng hiện tại

Chưa có API xóa hồ sơ, sự kiện mở bài/tạm nghỉ, tạo/sửa lớp hoặc gán người chăm sóc, CRUD học liệu, ghi nhận lựa chọn gợi ý hoặc xuất dữ liệu; lớp và quan hệ hiện chỉ có từ dữ liệu mẫu. Học liệu dùng chung cho mọi tài khoản demo. API `/me` trả `username`, `displayName` và `role` (`PARENT` hoặc `TEACHER`) đọc từ bảng `accounts`.

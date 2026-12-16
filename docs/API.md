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

## AI cho phụ huynh và bài luyện

Các đường dẫn sau ghép sau `/api/profiles/{id}`. Tạo và duyệt bài yêu cầu quyền ghi của người chăm sóc. Giáo viên chỉ có quyền đọc trong lớp, không được gọi hai thao tác AI dành riêng cho gia đình.

| Yêu cầu | Dữ liệu và phản hồi |
| --- | --- |
| GET `/ai/advice` | Nhận topic, focusTag, message, reason, source, yes, help, no, examples. Ba số đếm là tổng tuần. reason mô tả riêng nhóm được chọn. topic có thể null khi chưa có ví dụ được phân nhóm. |
| POST `/ai/practice-drafts` | Thân JSON ví dụ `{"requestId":"862f8479-c369-4c1f-a652-f096b762ebe6","topic":"RHYME","questionCount":2}`. Chấp nhận TONE, ONSET, RHYME, SENTENCE, STORY và 1–3 câu. Trả 201 và bản cho người soạn, gồm aiGenerated, status, questions, correctIndex và hints. Cùng mã trong cùng hồ sơ và cùng tham số trả bài hiện có. Đổi tham số trả 409. |
| GET `/practice-lessons?authoring=true` | Người soạn xem cả nháp. Bỏ authoring để lấy các bài đã giao hoặc hoàn thành mà không trả correctIndex. |
| PUT `/practice-lessons/{lessonId}` | Với bài AI, sửa sẽ tạo phiên bản câu mới, sinh lại gợi ý, trả DRAFT và xóa xác nhận cũ. Không truyền ASSIGNED hay DONE qua đường sửa. |
| POST `/practice-lessons/{lessonId}/assign?reviewedVersion=2` | reviewedVersion phải khớp phiên bản câu đang được duyệt của bài AI. Thiếu hoặc sai trả 409. Máy chủ lưu người duyệt, thời điểm và phiên bản. Bài thủ công dùng hợp đồng cũ. |
| GET `/practice-lessons/{lessonId}/hints` | Trả lessonId và questions gồm id, version, hints. Nháp trả 404. Ứng dụng cũng nhận gợi ý trong bài đã giao và mở từng mức tại máy. |
| POST `/submissions` | Mỗi phần tử answers có thể thêm hintLevel (0–3) và firstSelectedIndex (tính từ 0). Máy chủ kiểm tra giới hạn và lưu cùng payload. Mức gợi ý dương chuyển NONE hoặc UNKNOWN của câu đó thành HINT, giữ nguyên ADULT hoặc HINT do người lớn khai báo. |
| GET `/submissions/{submissionId}` | Đối chiếu answers với feedback theo questionId. Trường vắng mặt ở bài cũ là chưa quan sát. Mức trợ giúp tổng của lượt không thay cho mức từng câu. |

Ví dụ một lựa chọn sau khi xem mức gợi ý thứ ba

```json
{"questionId":"practice-example-q1","version":2,"selectedIndex":1,"hintLevel":3,"firstSelectedIndex":0}
```

Giới hạn hiện tại gồm việc ghi thời điểm từng lần mở gợi ý và trợ giúp riêng của người lớn cho từng câu. Dùng phiếu quan sát khi cần biết thứ tự hỗ trợ. [Cách xuất CSV từng lượt](EVALUATION_AI.md).

# Danh sách tính năng và đầu việc cần hoàn thiện — Mây Học

Ngày đối chiếu: 03/11/2026. Mốc mã nguồn: `9e16d55` (giao diện Android mới). Đây là bản để nhóm sửa, không phải xác nhận đã hoàn tất yêu cầu bài tập lớn.

Phân công chi tiết: [COREACH_TASKS.md](COREACH_TASKS.md). Bằng chứng đã ghi nhận: [VERIFICATION.md](VERIFICATION.md). Phạm vi đề xuất giữ Android/Kotlin/Compose, backend Spring Boot, MySQL và gợi ý theo quy tắc.

## 1. Quy ước để cùng sửa

- **P0 — cần cho bản nộp:** luồng cốt lõi, tính đúng, quyền, HCI và bằng chứng đánh giá; làm trước phần mở rộng.
- **P1 — cần chốt phạm vi:** nội dung đã nêu trong báo cáo hoặc hỗ trợ triển khai nhưng có thể thu gọn cách làm. Nếu giảm/bỏ, ghi lý do và thống nhất với giảng viên khi thay đổi phạm vi đã đăng ký.
- **P2 — mở rộng:** chỉ làm khi phần cốt lõi ổn định.
- **Có mẫu:** có code/đầu ra ban đầu; chưa đồng nghĩa được nghiệm thu cuối.
- **Một phần:** còn thiếu hành vi, tích hợp hoặc bằng chứng quan trọng.
- **Chưa có:** chưa thấy triển khai/bằng chứng trong nguồn đã đối chiếu.
- **Đã nghiệm thu:** chỉ chuyển sang sau khi có người kiểm tra, tiêu chí đạt và link minh chứng. Bản này chưa tự gán trạng thái đó cho tính năng.

Khi sửa một mục, giữ mã F/R để liên kết với công việc CoReach. Tách ý tưởng mới thành mục mới; thay đổi ưu tiên hoặc tiêu chí thì ghi quyết định ở cuối file. Không đổi số liệu dự kiến thành kết quả thực tế.

## 2. Luồng sản phẩm cần hoàn thiện

1. Người lớn đăng nhập, chọn/tạo hồ sơ được cấp quyền.
2. Người lớn cùng trẻ chọn mục tiêu, mức bài và cấu hình hỗ trợ.
3. Trẻ chọn hoạt động, đọc/nghe nội dung, làm từng câu; có thể nhờ giúp, nghỉ hoặc dừng.
4. Máy chủ kiểm tra quyền/phiên bản, chấm và lưu; ứng dụng chỉ báo hoàn thành sau xác nhận.
5. Hệ thống cập nhật tiến độ theo bối cảnh, gợi ý hoạt động và giải thích căn cứ.
6. Trẻ cùng người lớn có thể tiếp tục, chọn bài khác hoặc nghỉ; giáo viên xem dữ liệu trong phạm vi lớp.

## 3. Tính năng theo nhóm

### A. Tài khoản và hồ sơ

| Mã | Tính năng | Ưu tiên | Hiện trạng | Cần làm / tiêu chí hoàn thành | Việc CoReach |
|---|---|---|---|---|---|
| F01 | Đăng nhập/đăng xuất, phản hồi lỗi xác thực | P0 | Có mẫu | HTTP Basic, tài khoản đọc từ DB; sai mật khẩu/tài khoản tắt trả 401 có test; đăng xuất qua cổng người lớn. Còn chốt cơ chế cuối cho demo qua mạng (Q05). | CR04, CR05 |
| F02 | Lưu tài khoản và vai trò trong DB | P0 | Có mẫu | Bảng `accounts` (V2), BCrypt, vai trò PARENT/TEACHER, `/me` trả vai trò thật; tài khoản mẫu tạo bằng code, không có mật khẩu trong Git. Test và thử khởi động lại trên MySQL đạt. Cần kiểm tra chéo. | CR03, CR04 |
| F03 | Quan hệ người chăm sóc–trẻ, giáo viên–lớp | P0 | Có mẫu | `caregiver_profiles`, `classes`, `class_members` (V3); mọi đọc/ghi hồ sơ qua `ProfileAccess`, giáo viên chỉ đọc lớp mình; có ca thử ngoài phạm vi; giao diện giáo viên chỉ xem. Còn thiếu: tạo lớp, thêm học sinh, gán người chăm sóc (chỉ có dữ liệu mẫu, xem F26/Q03). | CR04 |
| F04 | Tạo, sửa, chọn và đổi hồ sơ | P0 | Có mẫu | API và UI tạo/sửa (tên gọi, màu, nhóm tuổi; tối đa 10 hồ sơ); hai hồ sơ giữ cấu hình độc lập; đổi hồ sơ xóa bản nháp. Chưa có xóa hồ sơ (F27). | CR04, CR05 |
| F05 | Mục tiêu, mức bài và cấu hình hỗ trợ theo hồ sơ | P0 | Có mẫu | `profile_settings` (V4) có kiểm tra phiên bản (409); chữ lớn, nghe đọc, mục tiêu lưu theo hồ sơ và có tác dụng trong app; mục tiêu chọn bài gợi ý đầu tiên khi chưa đủ dữ liệu. Bỏ giảm chuyển động/chế độ mặc định vì app không có chỗ áp dụng (xem F16). | CR04, CR05 |
| F06 | Phân biệt chế độ trẻ và chế độ quản lý của người lớn | P0 | Có mẫu | Cổng người lớn (phép nhân, mở 5 phút) trước tiến độ, cài đặt, đổi hồ sơ, đăng xuất, xác nhận trợ giúp, thử mức mở rộng; màn người lớn có thanh "Khu vực người lớn". Cổng chỉ chống bấm nhầm, quyền thật kiểm tra ở backend. Chưa thử TalkBack. | CR02, CR05 |

### B. Học liệu và thao tác học

| Mã | Tính năng | Ưu tiên | Hiện trạng | Cần làm / tiêu chí hoàn thành | Việc CoReach |
|---|---|---|---|---|---|
| F07 | Kho bài, lọc kỹ năng và mức bài | P0 | Có mẫu | Có UI và kiểm tra trên máy ảo. Kiểm tra trạng thái trống/lỗi, nhãn và bộ lọc với dữ liệu cuối; người dùng tìm đúng hoạt động. | CR06, CR11, CR13 |
| F08 | 12 học liệu / 30 câu hỏi / 3 kỹ năng / 2 mức | P0 | Có mẫu | Giữ ma trận bao phủ; rà soát nguồn, từ ngữ, đáp án, giải thích và độ khó. Bộ hiện tại chưa được xác nhận giáo viên đã duyệt. | CR06 |
| F09 | Rà soát và cập nhật học liệu | P0 | Một phần | Hiện sửa JSON rồi khởi động lại. Có quy trình/biểu mẫu duyệt, kiểm tra nhập và lịch sử nội dung. Công cụ nhập đơn giản đủ cho bản nộp nếu đã thống nhất. | CR06 |
| F10 | Mã và phiên bản câu hỏi, đối chiếu lịch sử | P0 | Một phần | API có version nhưng danh mục chỉ đọc bản hiện tại. Cần giữ nội dung/đáp án lịch sử hoặc snapshot phù hợp khi cập nhật để giải thích kết quả cũ. | CR03, CR06, CR07 |
| F11 | Làm từng câu, chọn/sửa đáp án trước nộp | P0 | Có mẫu | Đã chạy luồng trên máy ảo. Kiểm tra quay lại câu trước, chuyển bài, gửi thiếu câu và khôi phục đúng câu đang làm. | CR08, CR11, CR13 |
| F12 | Văn bản và nghe đọc tiếng Việt | P0 | Có mẫu | Dùng TTS thiết bị. Kiểm tra giọng tiếng Việt thật, thiếu giọng, tắt tiếng, nghe câu hiện tại và dừng đúng lúc; nội dung hai cách tiếp nhận tương đương. | CR06, CR11 |
| F13 | Yêu cầu trợ giúp và xác nhận mức trợ giúp | P0 | Một phần | Có hướng dẫn thao tác và chọn mức trợ giúp ở cấp hoạt động. Phân biệt hướng dẫn thao tác với gợi ý nội dung; ghi UNKNOWN khi chưa xác nhận, lưu sự kiện và chốt có cần mức theo câu. | CR02, CR07, CR11 |
| F14 | Tạm nghỉ, tiếp tục, dừng và chuyển nền | P0 | Một phần | Có trạng thái cục bộ và dừng âm thanh. Cần nhật ký, khôi phục bền vững, định nghĩa thời gian và xử lý hết phiên. Dừng sớm không bị ép hoàn thành bài. | CR07, CR08, CR11 |
| F15 | TalkBack, chữ lớn và nội dung không phụ thuộc màu/âm thanh | P0 | Một phần | Có nhãn/chữ lớn và minh họa; chưa kiểm tra TalkBack trên thiết bị thật. Hoàn thành luồng chính với các cấu hình tiếp cận đã công bố, không cắt chữ hay mất điều khiển. | CR02, CR11 |
| F16 | Giảm chuyển động và giữ vị trí điều khiển ổn định | P1 | Một phần | Cần rà soát hiệu ứng và cấu hình theo hồ sơ; có phương án giảm chuyển động. Ghi rõ mức hỗ trợ thực tế trong báo cáo. | CR02, CR05, CR11 |

### C. Lưu kết quả, nhật ký và tiến độ

| Mã | Tính năng | Ưu tiên | Hiện trạng | Cần làm / tiêu chí hoàn thành | Việc CoReach |
|---|---|---|---|---|---|
| F17 | Chấm ở máy chủ, lưu nguyên hoạt động, gửi lại không trùng | P0 | Có mẫu | Giao dịch, khóa hồ sơ, UUID và ca thử đồng thời đã có trên H2. Kiểm tra lại MySQL và mất phản hồi sau lưu; cùng mã khác nội dung trả lỗi, chưa xác nhận thì chưa báo hoàn thành. | CR03, CR08, CR13 |
| F18 | Bản nháp bền vững và lượt gửi chờ xác nhận | P0 | Một phần | Hiện SavedStateHandle chỉ giữ trong phạm vi khôi phục Android. Cần kho cục bộ, tách theo tài khoản/hồ sơ, thử mở lại và gửi lại cùng payload. Không mặc định bao gồm học offline toàn bộ. | CR08 |
| F19 | Phiên học và sự kiện tương tác | P0 | Chưa có | Ghi mở bài, trợ giúp, nghỉ/tiếp tục, kết thúc, phản hồi gợi ý; kiểm tra trường bắt buộc, quyền, thứ tự và chống trùng. | CR07 |
| F20 | Thời gian học và thời gian tạm nghỉ | P0 | Chưa có | Chốt định nghĩa, xử lý chuyển nền/mất mạng/thiếu sự kiện. Tính được từ nhật ký và đối chiếu ví dụ; không đồng nhất thời gian với chú ý thực tế. | CR07, CR09 |
| F21 | Hoàn thành hoạt động tách khỏi tỷ lệ đúng | P0 | Có mẫu | Hiện đếm lượt đã lưu, gồm làm lại; chưa là số bài duy nhất. Chốt nhãn và chỉ số cuối, công bố mẫu số; trẻ xem thông điệp ngắn. | CR02, CR09 |
| F22 | Tiến độ theo kỹ năng, mức, chế độ, trợ giúp | P0 | Một phần | Có API và bảng trên ứng dụng. Cần mục tiêu/lịch sử/thời gian theo phạm vi chốt, dữ liệu thiếu rõ ràng, tính tay khớp; đọc và nghe không gộp sai. | CR09 |

### D. Cá nhân hóa, giáo viên và quản lý dữ liệu

| Mã | Tính năng | Ưu tiên | Hiện trạng | Cần làm / tiêu chí hoàn thành | Việc CoReach |
|---|---|---|---|---|---|
| F23 | Quy tắc gợi ý theo dữ liệu hợp lệ | P0 | Có mẫu | Có cửa sổ 14 ngày, lượt đầu, ngưỡng 3/5 câu, 60%/80%. Hoàn thiện kết nối mục tiêu, lựa chọn bài/kỹ năng và kiểm tra dữ liệu biên; lưu quy tắc có thể đối chiếu. | CR09, CR10 |
| F24 | Giải thích cho trẻ và người lớn, giữ quyền chọn | P0 | Một phần | Có thông điệp và căn cứ, hộp xác nhận thử bài mở rộng. Cần ghi lựa chọn/xác nhận, thử hiểu thông điệp; không tự đổi mức chỉ vì đạt điểm. | CR05, CR07, CR10, CR14 |
| F25 | Khởi đầu thiếu dữ liệu và chọn bài tiếp theo | P0 | Một phần | Hiện trả bài đầu danh mục khi thiếu dữ liệu. Bổ sung lộ trình người lớn cùng trẻ chọn; chính sách nhiều kỹ năng và làm lại phải rõ, có kiểm thử. | CR04, CR10 |
| F26 | Giáo viên xem lớp và rà soát học liệu trong phạm vi được cấp | P1 | Chưa có | Chốt một luồng tối thiểu: xem lớp/kỹ năng/câu khó và điều chỉnh nội dung qua quy trình nhập đã duyệt. Nếu bỏ vai trò này phải cập nhật phạm vi báo cáo và thống nhất với cô. | CR04, CR05, CR06, CR09 |
| F27 | Đồng ý tham gia, rút/dừng và yêu cầu xóa dữ liệu liên kết | P0 trước thử thật | Chưa có | Biểu mẫu/quy trình phù hợp, người chịu trách nhiệm và cơ chế xử lý dữ liệu. Có thể kết hợp thủ tục được quản lý và thao tác dữ liệu; không bắt buộc toàn bộ là một màn hình. | CR01, CR12, CR14 |
| F28 | Tách dữ liệu mô phỏng, dữ liệu thử thật và thông tin liên hệ | P0 | Một phần | Hồ sơ có nhãn simulated; chưa có quy trình thử thật. Tách kho/nhãn phân tích và quyền truy cập; không đưa dữ liệu nhận dạng vào repo công khai. | CR03, CR12, CR14 |
| F29 | Môi trường MySQL và demo có thể dựng lại | P0 | Một phần | Có Compose, profile MySQL và Flyway V1–V4 (thư mục riêng H2/MySQL); đã chạy MySQL 8.4 thật, DB trống dựng lại được, DB cũ nâng cấp giữ dữ liệu. Chưa có sao lưu/khôi phục, HTTPS và môi trường demo chung. Chốt môi trường demo, HTTPS nếu chạy qua mạng và cấu hình ngoài Git. | CR03, CR12, CR15 |

## 4. Công việc nghiên cứu, kiểm tra và bàn giao

Các mục này cần đầu ra riêng để đáp ứng bài tập lớn, không phải chức năng thêm vào ứng dụng.

| Mã | Đầu việc | Ưu tiên | Hiện trạng có căn cứ | Tiêu chí / đầu ra | Việc CoReach |
|---|---|---|---|---|---|
| R01 | Nghiên cứu người dùng và thiết kế HCI | P0 | Có mô tả ý tưởng trong báo cáo; chưa có kết quả khảo sát thật ở repo | Persona/scenario, tác vụ, nguồn khảo sát, giải pháp liên quan, quyết định thiết kế có căn cứ. | CR01, CR02 |
| R02 | Kiểm thử chức năng, dữ liệu, quyền và tích hợp | P0 | 22 ca backend đạt (H2 qua Flyway), 28 kiểm tra API trên MySQL, luồng chính liền mạch và các tình huống mất kết nối/xoay màn hình trên máy ảo (VERIFICATION lần 2). Chưa có thiết bị thật, chưa kiểm tra chéo | Bộ ca trên phiên bản cuối, thêm MySQL và các tình huống lỗi; kết quả và kiểm tra lại lỗi đã sửa. | CR03, CR04, CR08, CR13 |
| R03 | Kiểm tra tiếp cận và thiết bị | P0 | Đã kiểm tra bố cục/luồng trên máy ảo; chưa có TalkBack/TTS thực tế hay thiết bị thật | Biên bản điện thoại/máy tính bảng, chữ lớn, tắt tiếng, TalkBack và giọng đọc; công bố phần chưa thử. | CR11, CR14 |
| R04 | Đo hiệu năng và đánh giá tính đúng gợi ý | P0 | Có kiểm thử một số quy tắc, chưa có đo tải theo kế hoạch | Cấu hình thử, p95/tỷ lệ lỗi, dữ liệu đối chiếu, số lần chạy, kết quả và giới hạn. | CR10, CR13 |
| R05 | Quy trình đồng ý, bảo vệ và quản lý dữ liệu | P0 trước thử thật | Chưa có bằng chứng thực hiện | Biểu mẫu/quy trình, lưu trữ riêng, quyền, cách rút/xóa và dữ liệu công bố đã xử lý phù hợp. | CR01, CR12, CR14 |
| R06 | Đánh giá khả năng sử dụng và phân tích phản hồi | P0 | Chưa tổ chức | Chốt quy mô thực tế, tác vụ, số đếm/mẫu số, thời gian/lỗi/trợ giúp, phản hồi và cải tiến. Mục tiêu 80% trong báo cáo cần đo; không coi là kết quả đã đạt. | CR02, CR13, CR14 |
| R07 | APK, mã nguồn, hướng dẫn, báo cáo, slide, video và đóng góp | P0 | Có mã nguồn, APK mẫu và README; chưa có bộ nộp cuối | Bản phát hành khớp commit, hướng dẫn tái hiện, dữ liệu mẫu, kết quả kiểm tra, báo cáo cuối và bảng đóng góp thực tế. | CR15, CR16 |

## 5. Phần mở rộng, chưa đưa vào đường găng

| Mã | Ý tưởng | Ưu tiên | Điều kiện xem xét |
|---|---|---|---|
| X01 | Mô hình dự báo/knowledge tracing | P2 | Có dữ liệu, nhãn phù hợp và baseline; tránh dùng dữ liệu tương lai hoặc cùng gia đình ở cả train/test. |
| X02 | Học hoàn toàn offline và tải học liệu | P2 | Luồng online, bản nháp và gửi lại đã ổn định; có cách quản lý phiên bản/đồng bộ. |
| X03 | Trang quản trị học liệu đầy đủ | P2 | Công cụ nhập/kiểm duyệt tối thiểu đã đáp ứng bản nộp; có thời gian và nhu cầu thật. |
| X04 | Đăng ký công khai, quên mật khẩu, thông báo đẩy | P2 | Cấp tài khoản mẫu/nhóm thử đã đủ dùng; chỉ bổ sung khi phạm vi yêu cầu. |
| X05 | Gamification, huy hiệu, nhiều hiệu ứng | P2 | Có căn cứ người dùng; không làm tăng phân tán hoặc gây áp lực so sánh trẻ. |

Không mặc định làm camera, micro, eye-tracking, chẩn đoán khó khăn học tập hoặc bảng xếp hạng công khai. Các mục này không nằm trong phạm vi cốt lõi đã chọn.

## 6. Các quyết định cần nhóm thống nhất

| Mã | Nội dung | Đề xuất ban đầu | Quyết định của nhóm / người cập nhật |
|---|---|---|---|
| Q01 | Ngày nộp và mốc G1–G4 | Dùng 4 mốc tương đối cho đến khi biết lịch thật | Chưa chốt |
| Q02 | Quy mô người dùng thử | Đề bài khoảng 5–10 người phù hợp; báo cáo dự kiến 12–16 trẻ cùng người chăm sóc và 2–3 giáo viên. Chốt khả năng tiếp cận và trao đổi với cô nếu điều chỉnh. | Chưa chốt |
| Q03 | Vai trò giáo viên | Giữ luồng tối thiểu F26 theo báo cáo; không mở rộng thành quản lý trường học | Chưa chốt |
| Q04 | Mục tiêu/mức bài và các nhu cầu tiếp cận sẽ kiểm tra | Chọn theo khả năng tiếp cận người dùng; công bố đúng phạm vi thử | Chưa chốt |
| Q05 | Cơ chế xác thực và bước vào chế độ người lớn | Tài khoản lưu DB, quyền kiểm tra tại server; cơ chế phù hợp demo qua HTTPS | Chưa chốt |
| Q06 | Trợ giúp cấp hoạt động hay cấp câu | Cấp hoạt động nếu đủ mục tiêu; cấp câu khi nhóm có thể ghi nhận đáng tin cậy | Chưa chốt |
| Q07 | Cách cập nhật học liệu | Công cụ nhập có kiểm tra, lưu phiên bản/snapshot; UI CRUD đầy đủ là mở rộng | Chưa chốt |
| Q08 | Baseline để so sánh gợi ý | Lộ trình cố định hoặc không cá nhân hóa; chốt tác vụ/chỉ số và cách so sánh công bằng trước khi thu kết quả | Chưa chốt |
| Q09 | Phạm vi offline | Bản nháp và gửi lại an toàn là cốt lõi; học offline toàn bộ là mở rộng | Chưa chốt |
| Q10 | Môi trường demo | Local cho phát triển; backend chung + MySQL riêng cho demo nếu có hạ tầng | Chưa chốt |

## 7. Theo dõi thay đổi và nghiệm thu

Khi một mục thay đổi trạng thái, bổ sung dòng vào bảng sau; không chỉ sửa chữ “đã xong” mà thiếu minh chứng.

| Ngày | Mã F/R/X/Q | Thay đổi hoặc quyết định | Người thực hiện / người kiểm tra | PR, tài liệu hoặc minh chứng |
|---|---|---|---|---|
| 03/11/2026 | Toàn bộ | Lập danh sách từ code 9e16d55 và tài liệu hiện có; trạng thái là mức triển khai/bằng chứng, chưa là nghiệm thu cuối | Bản đề xuất cho nhóm rà soát | README, VERIFICATION.md và mã nguồn |
| 13/11/2026 | F01–F06, F29, R02 | Triển khai tài khoản DB, quan hệ người chăm sóc/giáo viên, tạo/sửa hồ sơ và cấu hình, cổng người lớn, Flyway; chuyển F02–F06 sang "Có mẫu". Chưa nghiệm thu: cần thành viên khác kiểm tra chéo và thử thiết bị thật | Lê Huy Thực / chưa có người kiểm tra | Nhánh `thuc` (6c83fd7…81a21c8), [PLAN_F02_F06.md](PLAN_F02_F06.md), [VERIFICATION.md](VERIFICATION.md) lần 2 |

Tiêu chí để coi bản nộp sẵn sàng: các mục P0 trong phạm vi đã thống nhất được kiểm tra có minh chứng; mục P1 có quyết định rõ; lỗi mất/trùng dữ liệu, sai quyền hoặc sai quy tắc trọng yếu đã được xử lý; kết quả người dùng và giới hạn được báo cáo đúng thực tế; bộ bàn giao dựng lại được.

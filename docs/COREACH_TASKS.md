# Công việc để giao trên CoReach — Nhóm 8

Ngày soạn: 03/11/2026. Bản đề xuất để cả nhóm sửa và thống nhất trước khi nhập ngày hạn thực tế. Tài liệu này chưa tạo công việc trên CoReach.

Repo: https://github.com/hoang0205/TuongTacNguoiMayNhom8

Danh sách tính năng và trạng thái: [FEATURE_BACKLOG.md](FEATURE_BACKLOG.md). Kết quả kiểm tra bản mẫu: [VERIFICATION.md](VERIFICATION.md).

## 1. Cách sử dụng

Mỗi mục CR là một công việc trong form CoReach: chép **Tiêu đề**, **Mô tả**, chọn **Người phụ trách**, tick **Người tham gia** và nhập **Hạn chót**. Không chọn toàn bộ nhóm cho mọi công việc. Người phụ trách chịu trách nhiệm kết quả; người tham gia hỗ trợ và kiểm tra chéo.

Các mốc dưới đây tính từ ngày nhóm thống nhất bắt đầu kế hoạch, không mặc định tính từ ngày soạn tài liệu:

| Mốc | Kết quả cần có | Ngày nhóm điền |
|---|---|---|
| G1 — cuối tuần 1 | Chốt phạm vi, thiết kế điều chỉnh và nền dữ liệu | Chưa chốt |
| G2 — cuối tuần 2 | Hồ sơ/cấu hình, học liệu và nhật ký cơ bản kết nối được | Chưa chốt |
| G3 — cuối tuần 3 | Bản tích hợp đã kiểm tra trọng yếu, sẵn sàng thử người dùng | Chưa chốt |
| G4 — cuối tuần 4 | Kết quả đánh giá, bản sửa cuối và bộ bàn giao | Chưa chốt |

Hạn trong từng việc là đề xuất. Nếu thời gian thực tế ngắn hơn, nhóm cắt phần mở rộng và điều chỉnh phạm vi trước khi rút ngắn kiểm thử.

## 2. Tổng quan phân công

| Mã | Công việc | Phụ trách | Hạn đề xuất | Phụ thuộc chính |
|---|---|---|---|---|
| CR01 | Khảo sát, persona và chốt yêu cầu | Hoàng | G1 | Không |
| CR02 | Rà soát thiết kế và chuẩn bị tác vụ đánh giá | Hoàng | G1 | CR01, có thể chuẩn bị song song |
| CR03 | MySQL, cấu trúc dữ liệu và migration | Mạnh | G1 | Thống nhất phạm vi CR01 |
| CR04 | Tài khoản, quan hệ truy cập và API hồ sơ/cấu hình | Mạnh | G2 | CR03 |
| CR05 | Màn hình hồ sơ, cấu hình và chế độ người lớn | Thực | G2 | CR02, hợp đồng API CR04 |
| CR06 | Hoàn thiện học liệu và quy trình rà soát | Hùng | G2 | CR01 |
| CR07 | Phiên học, nhật ký tương tác và chống trùng sự kiện | Mạnh | G2 | CR03; thống nhất với CR05/CR09 |
| CR08 | Lưu bản nháp bền vững và xử lý mất mạng | Thực | G3 | Hợp đồng dữ liệu CR07 |
| CR09 | Tiến độ theo kỹ năng và bối cảnh học | Hùng | G2, kiểm tra lại G3 | CR07 |
| CR10 | Hoàn thiện quy tắc gợi ý và căn cứ giải thích | Hùng | G3 | CR04, CR06, CR09 |
| CR11 | Kiểm tra và sửa khả năng tiếp cận Android | Thực | G3 | CR02; kiểm tra lại sau CR05/CR08 |
| CR12 | Môi trường demo chung và quản lý dữ liệu | Mạnh | G3 | CR03, CR04, CR07 |
| CR13 | Kiểm thử tích hợp và đánh giá kỹ thuật | Hùng | G3 | Các phần triển khai đã tích hợp |
| CR14 | Thử nghiệm người dùng và tổng hợp cải tiến | Hoàng | Giữa tuần 4 | CR11, CR13, bản ổn định CR15 |
| CR15 | Đóng gói APK, hướng dẫn và kịch bản demo | Thực | Đầu tuần 4; bản cuối G4 | CR12, CR13 |
| CR16 | Báo cáo cuối, slide, video và đóng góp thực tế | Hoàng | G4 | Tất cả; viết dần từ G1 |

Mỗi người phụ trách 4 việc chính. Số việc không phản ánh chính xác công sức; nhóm cần điều chỉnh hỗ trợ theo năng lực và tiến độ. Các thành viên tự viết phần báo cáo của mình, Hoàng tổng hợp.

## 3. Nội dung để nhập từng công việc

### CR01 — Khảo sát người dùng, xây dựng persona và chốt yêu cầu

- **Người phụ trách:** Đoàn Minh Hoàng — 23021558.
- **Người tham gia:** Lưu Văn Hùng.
- **Hạn chót đề xuất:** G1.
- **Liên quan:** R01 trong danh sách tính năng và các quyết định Q01–Q04.

**Mô tả:** Tìm hiểu nhu cầu của trẻ 6–11 tuổi, người chăm sóc và giáo viên; khảo sát giải pháp liên quan. Tổng hợp vấn đề có căn cứ, xây dựng persona/scenario, xác định tác vụ chính và phạm vi bản nộp. Tách kết quả khảo sát thật khỏi giả định thiết kế; thực hiện việc tiếp xúc/thu dữ liệu theo sự đồng ý phù hợp.

**Đầu ra/nghiệm thu:** Có bản tổng hợp nguồn thông tin, bảng so sánh giải pháp, persona, kịch bản và danh sách yêu cầu ưu tiên. Nhóm thống nhất các mục bắt buộc và ghi quyết định vào FEATURE_BACKLOG.md. Không ghi phỏng vấn hoặc số người chưa thực hiện thành kết quả.

**Đầu ra hiện có:** [Bản nghiên cứu tài liệu, persona giả định và yêu cầu đề xuất](research/CR01_RESEARCH_OUTPUT.md); [bộ câu hỏi và biểu mẫu khảo sát](research/CR01_FIELDWORK_KIT.md). Đã chuẩn bị phần tài liệu; chưa có dữ liệu khảo sát trực tiếp hoặc xác nhận chốt phạm vi của nhóm, nên chưa đánh dấu hoàn thành toàn bộ CR01.

### CR02 — Rà soát thiết kế giao diện và chuẩn bị tác vụ đánh giá

- **Người phụ trách:** Đoàn Minh Hoàng — 23021558.
- **Người tham gia:** Lê Huy Thực.
- **Hạn chót đề xuất:** G1.
- **Làm sau/phối hợp:** CR01; có thể chuẩn bị trước từ giao diện hiện có.
- **Liên quan:** F06–F16, R01, R03.

**Mô tả:** Rà soát giao diện hiện có: đăng nhập, chọn hồ sơ, trang chủ, kho bài, từng câu hỏi, kết quả và tiến độ. Thiết kế phần hồ sơ/cấu hình còn thiếu; chốt nhãn, trợ giúp, trạng thái lỗi và cách vào chế độ người lớn. Chuẩn bị tác vụ và biểu mẫu quan sát cho trẻ và người lớn.

**Đầu ra/nghiệm thu:** Có luồng màn hình được nhóm duyệt, danh sách chỉnh sửa có ưu tiên và bộ tác vụ với tiêu chí thành công, cách ghi thời gian/lỗi/trợ giúp. Nêu rõ thay đổi so với giao diện đã có trong repo.

### CR03 — Thiết lập MySQL và quản lý thay đổi cấu trúc dữ liệu

- **Người phụ trách:** Đào Đức Mạnh — 23021618.
- **Người tham gia:** Lưu Văn Hùng.
- **Hạn chót đề xuất:** G1.
- **Liên quan:** F29, R02.

**Mô tả:** Chạy và kiểm tra backend với MySQL; thiết kế các bảng bổ sung cho tài khoản, quan hệ truy cập, cấu hình và nhật ký. Tích hợp Flyway, thống nhất cách đặt migration và dựng dữ liệu mẫu. Mỗi thành viên dùng database riêng từ cùng cấu trúc.

**Đầu ra/nghiệm thu:** Database mới dựng được từ mã nguồn; khởi động lại không làm mất dữ liệu. Có sơ đồ bảng, migration và hướng dẫn. Có phương án riêng cho DB cũ đã có bảng; không làm mất dữ liệu khi chuyển từ Hibernate tự tạo bảng sang migration.

### CR04 — Hoàn thiện tài khoản, quan hệ truy cập và API hồ sơ/cấu hình

- **Người phụ trách:** Đào Đức Mạnh — 23021618.
- **Người tham gia:** Lê Huy Thực.
- **Hạn chót đề xuất:** G2.
- **Làm sau:** CR03.
- **Liên quan:** F01–F05, F26–F27.

**Mô tả:** Lưu tài khoản băm mật khẩu trong DB; bổ sung quan hệ người chăm sóc–trẻ và giáo viên–lớp. Xây dựng API tạo/cập nhật hồ sơ, mục tiêu và tùy chọn hỗ trợ. Cơ chế xác thực dùng cho bản nộp được thống nhất trong nhóm; JWT không mặc định là yêu cầu bắt buộc. Có thể cấp sẵn tài khoản thay vì làm đăng ký công khai.

**Đầu ra/nghiệm thu:** Có hợp đồng API và kiểm thử quyền ở phía máy chủ: xem/sửa đúng hồ sơ, từ chối hồ sơ/lớp ngoài quyền, không chỉ ẩn nút trên giao diện. Cấu hình được lưu và đọc lại theo hồ sơ. Không đưa mật khẩu thật vào Git.

### CR05 — Hoàn thiện màn hình hồ sơ, cấu hình và chế độ người lớn

- **Người phụ trách:** Lê Huy Thực — 23021732.
- **Người tham gia:** Đoàn Minh Hoàng, Đào Đức Mạnh.
- **Hạn chót đề xuất:** G2.
- **Làm sau:** CR02; thống nhất API CR04 trước khi tích hợp.
- **Liên quan:** F04–F06, F16, F26.

**Mô tả:** Bổ sung màn hình tạo/sửa hồ sơ, chọn mục tiêu, mức bài và tùy chọn hỗ trợ; kết nối API. Hoàn thiện bước người lớn xác nhận trước khi vào phần quản lý. Thực hiện cấu hình kết hợp theo nhu cầu; giữ vị trí điều khiển ổn định.

**Đầu ra/nghiệm thu:** Hai hồ sơ giữ cấu hình độc lập; mở lại tải đúng cấu hình; dữ liệu trống, lỗi tải/lưu và hết phiên có thông báo rõ. Bước xác nhận giao diện không được mô tả như thay thế cho kiểm tra quyền trên backend.

### CR06 — Rà soát học liệu và quản lý phiên bản câu hỏi

- **Người phụ trách:** Lưu Văn Hùng — 23021566.
- **Người tham gia:** Đoàn Minh Hoàng.
- **Hạn chót đề xuất:** G2.
- **Liên quan:** F08–F10.

**Mô tả:** Rà soát 12 học liệu và 30 câu hỏi hiện có theo 3 kỹ năng, mỗi kỹ năng 2 mức; kiểm tra từ ngữ, đáp án, giải thích, nguồn, độ khó và nội dung nghe đọc tương đương. Phối hợp xin giáo viên góp ý. Thống nhất phiên bản khi đổi câu hỏi và cách nhập dữ liệu có kiểm tra hợp lệ. Bản nộp có thể dùng công cụ nhập dữ liệu, chưa cần trang quản trị học liệu đầy đủ.

**Đầu ra/nghiệm thu:** Có bảng bao phủ kỹ năng/mức, lịch sử rà soát và bộ học liệu chỉnh sửa. Mỗi câu có mã/phiên bản rõ; kết quả cũ vẫn đối chiếu được với nội dung đã chấm. Phần chưa được giáo viên rà soát được ghi rõ.

### CR07 — Xây dựng phiên học và nhật ký tương tác

- **Người phụ trách:** Đào Đức Mạnh — 23021618.
- **Người tham gia:** Lê Huy Thực, Lưu Văn Hùng.
- **Hạn chót đề xuất:** G2.
- **Làm sau:** CR03; thống nhất dữ liệu với CR05/CR09.
- **Liên quan:** F13–F14, F19–F20.

**Mô tả:** Bổ sung phiên học và sự kiện mở bài, trợ giúp, tạm nghỉ, tiếp tục, kết thúc, nhận/chọn/đổi gợi ý. Thiết kế mã gửi chống trùng, quyền truy cập, thời điểm và thứ tự sự kiện. Thống nhất cách ghi trợ giúp chưa rõ và cách xử lý thời gian khi offline hoặc ứng dụng xuống nền.

**Đầu ra/nghiệm thu:** Tái hiện được một phiên học từ nhật ký; gửi lại không trùng; sự kiện của hồ sơ ngoài quyền bị từ chối. Thời gian học/tạm nghỉ tính theo định nghĩa thống nhất; dữ liệu thiếu được đánh dấu, không suy diễn thành mất tập trung.

### CR08 — Lưu bản nháp bền vững và xử lý mất mạng Android

- **Người phụ trách:** Lê Huy Thực — 23021732.
- **Người tham gia:** Đào Đức Mạnh.
- **Hạn chót đề xuất:** G3.
- **Làm sau:** Chốt hợp đồng dữ liệu CR07.
- **Liên quan:** F17–F18.

**Mô tả:** Lưu bản nháp và lượt gửi đang chờ vào kho cục bộ phù hợp; giữ nguyên requestId/nội dung khi gửi lại. Khôi phục đúng hồ sơ, bài, câu hỏi và trạng thái khi mở lại. Đồng bộ trong phạm vi đã thống nhất; không bắt buộc tải toàn bộ học liệu để học offline.

**Đầu ra/nghiệm thu:** Có bằng chứng kiểm tra mất mạng trước gửi, mất phản hồi sau lưu, đóng/mở ứng dụng và gửi lại. Bản nháp còn trong phạm vi khôi phục đã công bố; chỉ báo hoàn thành sau xác nhận máy chủ. Không trộn bản nháp giữa hồ sơ/tài khoản.

### CR09 — Hoàn thiện tiến độ theo kỹ năng và bối cảnh học

- **Người phụ trách:** Lưu Văn Hùng — 23021566.
- **Người tham gia:** Đào Đức Mạnh, Lê Huy Thực.
- **Hạn chót đề xuất:** G2; kiểm tra lại sau tích hợp ở G3.
- **Làm sau:** CR07.
- **Liên quan:** F20–F22, F26.

**Mô tả:** Hoàn thiện tổng hợp theo kỹ năng, mức bài, chế độ trình bày và trợ giúp. Tách hoàn thành, tỷ lệ đúng, học liệu duy nhất, lượt làm lại, thời gian học và tạm nghỉ theo phạm vi nhóm đã chốt. Hiển thị bảng/biểu đồ có số đếm, mẫu số và trạng thái thiếu dữ liệu; bổ sung báo cáo lớp trong phạm vi được cấp quyền.

**Đầu ra/nghiệm thu:** Bộ ví dụ tính tay khớp kết quả API/UI. Hai chế độ trình bày không bị gộp sai; lượt thiếu trợ giúp không tự coi là NONE; bảng tổng hợp lớp không lộ hồ sơ ngoài quyền.

### CR10 — Hoàn thiện gợi ý cá nhân hóa và giải thích

- **Người phụ trách:** Lưu Văn Hùng — 23021566.
- **Người tham gia:** Đào Đức Mạnh, Đoàn Minh Hoàng.
- **Hạn chót đề xuất:** G3.
- **Làm sau:** CR04, CR06, CR09.
- **Liên quan:** F23–F25.

**Mô tả:** Hoàn thiện quy tắc gợi ý hiện có theo mục tiêu, kết quả và bối cảnh hỗ trợ; chốt chính sách chọn bài khi nhiều kỹ năng đủ điều kiện, tránh chỉ trả về mã bài đầu tiên. Bổ sung ghi nhận lựa chọn của trẻ/người lớn và giải thích hai mức. Giữ các ngưỡng báo cáo làm cấu hình thử nghiệm, thay đổi phải có quyết định và lý do.

**Đầu ra/nghiệm thu:** Có bảng quy tắc, bộ dữ liệu đối chiếu và kiểm thử dưới 3 câu, ngưỡng 60%/80%, ít nhất 5 câu, câu lặp, phiên bản, trợ giúp và cửa sổ 14 ngày. Không tự chuyển mức chỉ từ tỷ lệ đúng; người dùng có thể chọn bài khác hoặc nghỉ. Có phương án so sánh với lộ trình cố định trong CR13/CR14.

### CR11 — Kiểm tra và hoàn thiện khả năng tiếp cận Android

- **Người phụ trách:** Lê Huy Thực — 23021732.
- **Người tham gia:** Đoàn Minh Hoàng.
- **Hạn chót đề xuất:** G3.
- **Làm sau:** CR02; rà soát lại sau CR05/CR08.
- **Liên quan:** F11–F16, R03.

**Mô tả:** Kiểm tra trên điện thoại và máy tính bảng với TalkBack, chữ lớn hệ thống, chữ lớn trong app, tắt tiếng và nghe đọc. Sửa nhãn, thứ tự đọc, trạng thái chọn, thông báo kết quả, vùng chạm và bố cục. Hoàn thiện tùy chọn giảm chuyển động theo nhu cầu.

**Đầu ra/nghiệm thu:** Có biên bản thiết bị/Android/cấu hình, tác vụ, lỗi và kết quả kiểm tra lại. Luồng chính hoàn thành được trong các chế độ đã công bố; không tuyên bố hỗ trợ mọi nhu cầu tiếp cận từ việc chỉ build được ứng dụng.

### CR12 — Chuẩn bị môi trường demo chung và quản lý dữ liệu

- **Người phụ trách:** Đào Đức Mạnh — 23021618.
- **Người tham gia:** Lưu Văn Hùng.
- **Hạn chót đề xuất:** G3.
- **Làm sau:** CR03, CR04, CR07.
- **Liên quan:** F27–F29, R02, R05.

**Mô tả:** Chuẩn bị môi trường demo để các máy Android gọi cùng backend; cấu hình HTTPS nếu chạy qua mạng. Tách cấu hình bí mật khỏi Git; chuẩn bị sao lưu/khôi phục và dữ liệu demo riêng. Phối hợp cơ chế ghi đồng ý, dừng/rút tham gia và yêu cầu xóa dữ liệu liên kết theo phạm vi đã chốt.

**Đầu ra/nghiệm thu:** Có hướng dẫn dựng lại môi trường, địa chỉ kết nối, kiểm tra quyền và bản thử khôi phục dữ liệu. Dữ liệu mô phỏng có nhãn; không trộn với dữ liệu đánh giá. Có cách xử lý yêu cầu dữ liệu trước khi thử với người dùng thật; không mặc định bản public repo đồng nghĩa với dữ liệu public.

### CR13 — Kiểm thử tích hợp và đánh giá kỹ thuật

- **Người phụ trách:** Lưu Văn Hùng — 23021566.
- **Người tham gia:** Đào Đức Mạnh, Lê Huy Thực.
- **Hạn chót đề xuất:** G3; kiểm tra lại lỗi sửa ở tuần 4.
- **Làm sau:** Các thành phần đã tích hợp; có thể viết ca kiểm thử từ G1.
- **Liên quan:** R02, R04, R06; các tính năng triển khai.

**Mô tả:** Kiểm tra luồng Android–backend–MySQL, quyền, dữ liệu, gửi lại/đồng thời, tạm nghỉ, khôi phục và tính đúng tiến độ/gợi ý. Chạy đo hiệu năng theo kế hoạch báo cáo: mục tiêu p95 API không quá 2 giây với tối đa 20 yêu cầu đồng thời, 3 lượt × 5 phút sau làm nóng. Đánh giá quy tắc bằng bộ đối chiếu và chuẩn bị baseline nếu khả thi.

**Đầu ra/nghiệm thu:** Báo cáo có cấu hình, dữ liệu, số lần chạy, tỷ lệ lỗi, p95, kết quả từng ca và giới hạn. Lỗi mất/trùng kết quả, sai quyền hoặc sai quy tắc phải xử lý trước thử người dùng. Các mục tiêu là tiêu chí cần đo, không phải kết quả mặc định đạt.

### CR14 — Tổ chức thử nghiệm người dùng và tổng hợp cải tiến

- **Người phụ trách:** Đoàn Minh Hoàng — 23021558.
- **Người tham gia:** Lưu Văn Hùng, Lê Huy Thực.
- **Hạn chót đề xuất:** Giữa tuần 4; tuyển/chuẩn bị từ G1.
- **Làm sau:** CR11/CR13 đạt các ca trọng yếu, có bản ổn định CR15.
- **Liên quan:** R01, R03, R05, R06.

**Mô tả:** Chốt quy mô và người tham gia với giảng viên, chuẩn bị sự đồng ý phù hợp. Dùng tác vụ chọn bài, tiếp nhận nội dung/gửi đáp án, trợ giúp, tạm nghỉ/tiếp tục; người lớn thiết lập hồ sơ và giải thích gợi ý. Ghi kết quả, thời gian, lỗi thao tác, trợ giúp và phản hồi; cho phép dừng sớm.

**Đầu ra/nghiệm thu:** Có số người thực tế, số đếm/mẫu số, cách xử lý lượt dừng, cấu hình hỗ trợ và phản hồi đã loại thông tin nhận dạng khỏi bản chia sẻ công khai. Tách lỗi giao diện khỏi trả lời sai. Có danh sách cải tiến theo mức ảnh hưởng, giao lỗi về đúng người phụ trách và kiểm tra lại bản sửa.

### CR15 — Đóng gói APK, hướng dẫn chạy và chuẩn bị demo

- **Người phụ trách:** Lê Huy Thực — 23021732.
- **Người tham gia:** Đào Đức Mạnh, Lưu Văn Hùng.
- **Hạn chót đề xuất:** Đầu tuần 4 cho thử nghiệm; bản cuối ở G4.
- **Làm sau:** CR12/CR13; tạo bản thử sớm để kiểm tra.
- **Liên quan:** R07.

**Mô tả:** Tạo APK có mã phiên bản, kiểm tra cài đặt trên thiết bị mục tiêu. Chuẩn bị hướng dẫn chạy Android/backend/MySQL, cấu hình địa chỉ máy chủ, dữ liệu mẫu và kịch bản demo ba hồ sơ. Cập nhật lại APK sau các lỗi trọng yếu từ CR14.

**Đầu ra/nghiệm thu:** Một thành viên khác cài và chạy lại được từ hướng dẫn. Demo thể hiện học–lưu–tiến độ–gợi ý, tiếp cận, tạm nghỉ, gửi lại và quyền truy cập. Gắn bản phát hành với commit mã nguồn, không đưa dữ liệu thật hoặc mật khẩu vào gói bàn giao.

### CR16 — Tổng hợp báo cáo, slide, video và đóng góp thực tế

- **Người phụ trách:** Đoàn Minh Hoàng — 23021558.
- **Người tham gia:** Đào Đức Mạnh, Lê Huy Thực, Lưu Văn Hùng.
- **Hạn chót đề xuất:** G4; thu thập nội dung từ G1.
- **Liên quan:** R07.

**Mô tả:** Tổng hợp bài toán, giải pháp liên quan, nghiên cứu người dùng, thiết kế HCI, kiến trúc, triển khai, thử nghiệm, kết quả, hạn chế và hướng phát triển. Chuẩn bị slide/video; bảng đóng góp phân biệt bộ khung ban đầu với phần từng người bổ sung và kiểm tra.

**Đầu ra/nghiệm thu:** Đủ mã nguồn/hướng dẫn/dữ liệu mẫu, APK, báo cáo, slide, video, kết quả kiểm thử và bảng đóng góp. Mạnh viết dữ liệu/backend/quyền; Thực viết Android/tiếp cận/đóng gói; Hùng viết học liệu/phân tích/gợi ý/đánh giá kỹ thuật; Hoàng viết khảo sát/HCI/đánh giá người dùng và biên tập. Chỉ công bố kết quả đã có bằng chứng.

## 4. Cách theo dõi trên CoReach và GitHub

1. Mỗi việc bắt đầu bằng bình luận: đầu ra sẽ làm, đường dẫn nhánh và nội dung cần phối hợp.
2. Tạo nhánh theo mã việc, ví dụ `feature/CR07-learning-events`; pull request ghi mã CR và mã tính năng F/R.
3. Cập nhật khi có đầu ra hoặc vướng mắc; nếu trễ, nêu nguyên nhân và mốc điều chỉnh để nhóm thống nhất.
4. Minh chứng hoàn thành: link PR/commit, tài liệu/ảnh, cách kiểm tra và kết quả. Không chỉ ghi “đã xong”.
5. Người phối hợp xác nhận kiểm tra chéo trước khi đóng việc. Trạng thái trong bản tính năng cập nhật cùng lần nghiệm thu.
6. Không công khai thông tin nhận dạng người tham gia trên repo; chỉ chia sẻ minh chứng đã được xử lý phù hợp.

## 5. Các việc chuẩn bị có thể bắt đầu ngay

- Hoàng: CR01, CR02 và chuẩn bị người tham gia cho CR14.
- Mạnh: CR03, sau đó chốt hợp đồng dữ liệu CR04/CR07 với Thực và Hùng.
- Thực: đọc thiết kế hiện có, rà soát thiết bị cho CR11, chuẩn bị CR05 bằng dữ liệu mẫu khi API chưa xong.
- Hùng: CR06, bộ dữ liệu tính tay cho CR09/CR10 và ca kiểm thử CR13.

Chưa nhập hạn chót thật hoặc đánh dấu hoàn thành thay thành viên. Phần đã có trong bộ khung được dùng làm đầu vào, không giao lại như một chức năng chưa từng tồn tại.

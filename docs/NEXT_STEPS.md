# Phát triển tiếp theo phân công nhóm

Kế hoạch chi tiết cập nhật ngày 03/11/2026: [công việc CoReach](COREACH_TASKS.md) và [danh sách tính năng](FEATURE_BACKLOG.md). Dùng hai bản này để theo dõi trạng thái và quyết định của nhóm; nội dung dưới đây là định hướng tổng quát.

Mẫu hiện tại chạy một luồng cơ bản và minh họa quy tắc. Không đánh dấu toàn bộ các nhiệm vụ trong báo cáo là đã hoàn thành.

| Người | Phần phát triển tiếp | Điểm bắt đầu |
|---|---|---|
| Hoàng | Khảo sát thật, persona, rà soát luồng/màn hình, nội dung dễ hiểu, kịch bản thử và báo cáo | Thiết kế hiện có, học liệu JSON, các tình huống kiểm thử trong README |
| Mạnh | Tài khoản lưu DB, quan hệ người chăm sóc–trẻ và giáo viên–lớp, API cấu hình, event log, migration và triển khai HTTPS | SecurityConfig, Profile, Repositories, LearningService |
| Thực | Hoàn thiện chế độ trẻ/người lớn có bước xác nhận phù hợp, hồ sơ/cấu hình, lưu bản nháp bền vững và TalkBack thực tế; giao diện đã được tách màn hình trong bản mới | MainActivity, HomeScreens, LessonScreen, LearningViewModel, Api |
| Hùng | Gợi ý theo mục tiêu và lịch sử nhiều kỹ năng, mức trợ giúp theo câu, phân tích sự kiện, bộ dữ liệu đối chiếu, kiểm thử đồng thời/MySQL và đánh giá hiệu năng | RecommendationEngine, LearningService, các test |

Ưu tiên 1: hoàn thiện dữ liệu hồ sơ/cấu hình và event log cho mở bài, trợ giúp, tạm nghỉ, tiếp tục; có idempotency và thời gian rõ ràng. Hiện trạng thái tạm nghỉ chỉ nằm trên thiết bị, chưa có nhật ký máy chủ và chưa đo thời gian học.

Ưu tiên 2: quản lý học liệu/câu hỏi có phiên bản và kiểm duyệt. Chưa có giáo viên rà soát nội dung mẫu, chưa kiểm chứng độ khó và tương đương giữa văn bản với TTS. Chưa có ảnh minh họa hoặc tệp âm thanh biên soạn sẵn.

Ưu tiên 3: kiểm thử lại quyền, lưu đồng thời, gửi lại và giao dịch trên MySQL. Kiểm thử hiện tại dùng H2; chưa có bằng chứng hiệu năng p95 <= 2 giây/20 yêu cầu đồng thời. Chưa có triển khai dùng thật hoặc kiểm thử xâm nhập.

Ưu tiên 4: kiểm thử tiếp cận trên thiết bị thật, cả chữ lớn hệ thống và TalkBack; tinh chỉnh bố cục theo độ tuổi. Xác nhận người lớn trong UI hiện chỉ là thao tác chọn, chưa là cơ chế bảo vệ chế độ quản lý hoặc lưu sự đồng ý tham gia nghiên cứu.

Ưu tiên 5: thử với người dùng có đồng ý phù hợp; ghi số thực tế và phân biệt mô phỏng với dữ liệu nghiên cứu. Chưa thu dữ liệu từ trẻ, chưa có kết quả usability/SUS hay bằng chứng hiệu quả học tập. Không dùng mẫu này để thu dữ liệu thật trước khi hoàn thiện quy trình đồng ý và quản lý dữ liệu.

Máy học, knowledge tracing và mô hình dự báo chỉ nên làm sau khi có dữ liệu phù hợp và luồng cốt lõi ổn định. Quy tắc hiện tại có thể phục vụ đánh giá cơ chế cá nhân hóa nhưng cần đối chiếu với baseline và phản hồi người dùng; không tuyên bố bản mẫu đã hoàn tất yêu cầu “thành phần thông minh” chỉ vì có tên gợi ý.

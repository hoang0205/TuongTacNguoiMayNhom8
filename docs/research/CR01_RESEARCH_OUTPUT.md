# CR01 — Nghiên cứu người dùng, persona và yêu cầu đề xuất

**Đề tài:** Hệ thống phân tích và cá nhân hóa quá trình học tập — Mây Học.  
**Nhóm:** 8 — 2627I_INT2041_2.  
**Ngày lập:** 03/11/2026.  
**Phụ trách theo kế hoạch:** Đoàn Minh Hoàng; phối hợp Lưu Văn Hùng.  
**Trạng thái:** Hoàn thiện phần nghiên cứu tài liệu và bản đề xuất để nhóm rà soát; chưa có dữ liệu khảo sát trực tiếp và chưa có xác nhận chốt phạm vi của nhóm.

Tài liệu gồm tổng hợp nguồn, phân tích vấn đề, so sánh giải pháp, persona giả định, kịch bản sử dụng và yêu cầu ưu tiên. [Bộ câu hỏi và biểu mẫu khảo sát](CR01_FIELDWORK_KIT.md) được chuẩn bị để bổ sung bằng chứng thực tế. Không dùng tài liệu này để báo cáo đã phỏng vấn trẻ/phụ huynh/giáo viên hoặc đã hoàn thành toàn bộ CR01.

## 1. Mục tiêu và câu hỏi nghiên cứu

Mây Học hướng đến hỗ trợ trẻ 6–11 tuổi luyện hiểu thông tin trong học liệu tiếng Việt trên Android. Người lớn lựa chọn hỗ trợ cùng trẻ và xem tiến độ trong bối cảnh học tập. Phạm vi nội dung gồm tìm thông tin trực tiếp, nhận biết trình tự và xác định ý chính đơn giản, với hai mức cơ bản/mở rộng.

CR01 cần làm rõ:

1. Trẻ gặp trở ngại ở bước chọn bài, hiểu yêu cầu, trả lời hay nhận phản hồi?
2. Cách trình bày, nghe đọc, chữ lớn và trợ giúp nào phù hợp với từng nhu cầu?
3. Người chăm sóc cần thông tin gì để chọn hoạt động tiếp theo mà không hiểu sai kết quả?
4. Giáo viên cần xem thông tin nào và có khả năng rà soát học liệu đến đâu?
5. Với thời gian và nguồn lực hiện có, nhóm nên hoàn thiện những luồng nào trước?

Các câu hỏi trên chưa có câu trả lời từ người tham gia thực tế. Phần dưới nêu căn cứ tài liệu, giả định và cách kiểm chứng để nhóm triển khai tiếp.

## 2. Nguồn thông tin và mức độ bằng chứng

| Mã | Nguồn đã sử dụng | Cung cấp được | Giới hạn |
|---|---|---|---|
| S01 | Đề bài `De_BTL_Tuong_tac_nguoi_may_2026.pdf`, các mục yêu cầu HCI, hệ thống, đánh giá và sản phẩm | Ràng buộc bài tập: luồng cốt lõi hoạt động, persona/scenario, đánh giá người dùng và kỹ thuật | Là yêu cầu giảng viên, không phải bằng chứng nhu cầu thực tế của trẻ |
| S02 | Báo cáo `2627I_INT2041_2_Nhom8_baocao1.pdf`, mục 2–9 | Đối tượng 6–11 tuổi, ba kỹ năng, hai mức, 12 học liệu/30 câu và hướng hỗ trợ | Báo cáo mô tả phương án dự kiến, không có kết quả khảo sát trực tiếp |
| S03 | [Khan Academy: When to use Khan Academy v. Khan Kids](https://khankids.zendesk.com/hc/en-us/articles/4405136302875-When-to-use-Khan-Academy-v-Khan-Kids) — truy cập 03/11/2026 | Mô tả phạm vi tuổi, lộ trình thích ứng và chức năng giáo viên | Tài liệu nhà cung cấp, chưa thử ứng dụng với nhóm mục tiêu tại Việt Nam |
| S04 | [Bookshare: How do I use Bookshare Reader on a mobile device?](https://www.bookshare.org/help-and-learning-articles/how-do-i-use-bookshare-reader-for-mobile) — truy cập 03/11/2026 | Nghe đọc, đánh dấu văn bản và tùy chỉnh cách đọc trên thiết bị di động | Không chứng minh khả năng đáp ứng mọi nhu cầu học đọc tiếng Việt |
| S05 | [Microsoft: Use Immersive Reader and reading mode in Microsoft Edge](https://support.microsoft.com/en-gb/education/learning-accelerators/use-immersive-reader-in-microsoft-edge-1) — truy cập 03/11/2026 | Đơn giản hóa trang, nghe đọc, tùy chỉnh chữ và tập trung theo dòng | Chỉ mô tả tính năng; không suy ra hiệu quả học tập trong đề tài |
| S06 | [README](../../README.md), [bản kiểm tra](../VERIFICATION.md), mã nguồn tại commit `1eb5751` | Hiện trạng bản mẫu, luồng đã kiểm tra và phần thiếu để tiếp tục | Build/test kỹ thuật không thay thế cho khảo sát hoặc đánh giá người dùng |

Chưa có nguồn S07 dạng phỏng vấn, quan sát hoặc phiếu trả lời thực tế. Không có mẫu số, tỷ lệ khảo sát, lời trích dẫn người tham gia hay thông tin nhận dạng nào được tạo ra trong bản này.

## 3. So sánh giải pháp liên quan

Phương pháp: đọc tài liệu chính thức, đối chiếu với ba nhu cầu của đề tài: hỗ trợ tiếp cận nội dung, theo dõi tiến độ và lựa chọn hoạt động. Đây là so sánh chức năng được mô tả, chưa là kết quả dùng thử hay xếp hạng sản phẩm.

| Giải pháp | Tính năng có căn cứ trong nguồn | Bài học cho Mây Học | Phần cần kiểm chứng riêng |
|---|---|---|---|
| Khan Academy Kids | Nguồn S03 mô tả ứng dụng cho tuổi 2–8, lộ trình thích ứng; giáo viên có thể giao bài và theo dõi tiến độ | Kết nối hoạt động học với tiến độ và lựa chọn tiếp theo; hỗ trợ người lớn đồng hành. [S03](https://khankids.zendesk.com/hc/en-us/articles/4405136302875-When-to-use-Khan-Academy-v-Khan-Kids) | Tuổi mục tiêu chỉ giao một phần với nhóm 6–11. Cần khảo sát sự phù hợp của học liệu, ngôn ngữ và cách giải thích trong bối cảnh nhóm; chưa kết luận tính năng nào sản phẩm không có |
| Bookshare Reader | Nguồn S04 mô tả TTS, văn bản được đánh dấu, tùy chỉnh tốc độ/chữ/màu; học sinh tài khoản tổ chức đọc sách được giao | Cho phép thay đổi cách tiếp nhận nội dung; người lớn có thể chuẩn bị nội dung. [S04](https://www.bookshare.org/help-and-learning-articles/how-do-i-use-bookshare-reader-for-mobile) | Cần thử quy trình làm câu hỏi và theo dõi kỹ năng cụ thể; tài liệu đã đọc không đủ để xác nhận cơ chế gợi ý theo trợ giúp như đề tài |
| Microsoft Immersive Reader trong Edge | Nguồn S05 mô tả đọc thành tiếng, chỉnh cỡ/khoảng cách chữ, giao diện đọc đơn giản và tập trung theo dòng | Cách trình bày có thể điều chỉnh và giảm nội dung gây phân tán là hướng cần thử. [S05](https://support.microsoft.com/en-gb/education/learning-accelerators/use-immersive-reader-in-microsoft-edge-1) | Cần đánh giá riêng luồng học tiếng Việt, lưu kết quả và chọn bài. Không suy từ một trang hướng dẫn rằng hệ sinh thái Microsoft thiếu các tính năng này |

**Nhận định thiết kế của nhóm cần kiểm chứng:** Mây Học tập trung kết hợp học liệu tiếng Việt ngắn, dữ liệu làm bài có bối cảnh trợ giúp/chế độ trình bày và gợi ý dễ giải thích trong một luồng Android. Đây là phạm vi đề xuất, chưa phải khẳng định tính mới hoặc vượt trội so với sản phẩm khác.

## 4. Vấn đề và giả định cần kiểm chứng

| Mã | Nhận định ban đầu | Căn cứ | Cách kiểm chứng / điều kiện thay đổi |
|---|---|---|---|
| H01 | Một số trẻ có thể khó thao tác nếu mỗi màn hình có nhiều lựa chọn hoặc nhãn dài | S02; tham khảo cách đơn giản hóa nội dung trong S05; suy luận thiết kế | Quan sát chọn bài/làm câu hỏi, ghi bước nhầm và lời giải thích của trẻ. Nếu trở ngại chính nằm ở từ vựng, ưu tiên sửa nội dung trước bố cục |
| H02 | Có trẻ muốn nghe kèm văn bản; có trẻ cần thực hiện được khi tắt tiếng | S02; S04/S05 cho thấy các cách trình bày có thể điều chỉnh | Hỏi lựa chọn, quan sát tác vụ ở các cấu hình phù hợp; không yêu cầu tắt công nghệ hỗ trợ cần thiết để tạo đối chứng |
| H03 | Người lớn có thể hiểu sai tỷ lệ đúng nếu không biết trẻ có nhận trợ giúp | S02; giả định cần khảo sát trực tiếp | Cho người lớn đọc hai báo cáo có bối cảnh khác nhau và giải thích ý nghĩa. Nếu khó ghi trợ giúp đáng tin cậy, giữ UNKNOWN và công bố giới hạn |
| H04 | Việc tạm nghỉ và trở lại đúng bước có thể giúp trẻ duy trì quyền chủ động | S02; suy luận thiết kế | Quan sát trẻ dùng nút nghỉ/tiếp tục, kiểm tra có hiểu trạng thái và tìm lại bước hay không |
| H05 | Giáo viên có thể cần số liệu theo kỹ năng và câu thường sai hơn là chỉ tổng điểm | S02; S03 là tham khảo về theo dõi tiến độ | Hỏi giáo viên quyết định cụ thể cần đưa ra từ dữ liệu; bỏ các biểu đồ không giúp quyết định đó |
| H06 | Gợi ý kèm lý do và quyền chọn bài khác có thể dễ được chấp nhận hơn một lộ trình bắt buộc | S02; giả định thiết kế | Đề nghị người lớn diễn giải gợi ý; quan sát trẻ có tìm được lựa chọn tiếp tục/đổi bài/nghỉ |

Không coi các giả định trên là kết luận rằng tất cả trẻ hoặc người lớn đều có nhu cầu giống nhau. Không suy từ thao tác chậm, nhìn đi chỗ khác hay trả lời sai thành chẩn đoán về đọc, chú ý, nghe hoặc nhìn.

## 5. Persona giả định để thiết kế

Các tên dưới đây là tên hư cấu, không đại diện người đã phỏng vấn. Tuổi/bối cảnh là tình huống thiết kế, chưa có tần suất hoặc mức phổ biến được xác nhận. Chỉ chuyển thành persona dựa trên nghiên cứu sau khi có bằng chứng liên quan.

### P01 — An, 7 tuổi: cần hướng dẫn ngắn và lựa chọn nghe

- **Bối cảnh giả định:** Học tại nhà bằng điện thoại Android có người chăm sóc ở gần; đã đọc được câu ngắn nhưng đôi lúc cần đọc lại yêu cầu.
- **Mục tiêu:** Hiểu việc cần làm, hoàn thành một hoạt động và biết bước tiếp theo.
- **Trở ngại cần kiểm chứng:** Hướng dẫn dài; không phân biệt nghe lại với gợi ý nội dung; không biết bài đã được lưu hay chưa.
- **Thiết kế đề xuất:** Một câu hỏi ở một bước, nhãn dễ hiểu, nghe đoạn/câu hiện tại, phản hồi lưu rõ và nút trợ giúp/ nghỉ ổn định.
- **Không được giả định:** Tuổi tự xác định mức bài; nghe đọc đồng nghĩa với làm bài có người giúp.
- **Kiểm chứng:** Trẻ nói/diễn đạt được cần làm gì, tự chọn đáp án và nhận biết thông báo lưu; ghi lại bước cần người lớn chỉ thao tác.

### P02 — Bình, 10 tuổi: cần tùy chỉnh trình bày và khả năng tạm nghỉ

- **Bối cảnh giả định:** Dùng máy tính bảng; muốn chữ lớn hơn hoặc dùng TalkBack theo nhu cầu, có thể chọn học không âm thanh ngoài nội dung được chủ động phát.
- **Mục tiêu:** Thực hiện tác vụ bằng cấu hình phù hợp và quay lại được sau nghỉ.
- **Trở ngại cần kiểm chứng:** Điều khiển thiếu nhãn, chữ bị cắt khi phóng lớn, thông tin chỉ có ở màu hoặc âm thanh.
- **Thiết kế đề xuất:** Nhãn/trạng thái cho TalkBack, vùng chạm rõ, chữ co giãn, nội dung văn bản tương đương và khôi phục bước đã lưu.
- **Không được giả định:** Người dùng chữ lớn luôn dùng TalkBack; một cấu hình phù hợp mọi trẻ có cùng đặc điểm.
- **Kiểm chứng:** Hoàn thành luồng bằng cấu hình cá nhân cần thiết; công bố chính xác thiết bị, cấu hình và phạm vi đã thử.

### P03 — Chị Mai, người chăm sóc: cần hiểu tiến độ có bối cảnh

- **Bối cảnh giả định:** Đồng hành cùng trẻ tại nhà; không muốn mất nhiều thời gian thiết lập mỗi phiên.
- **Mục tiêu:** Chọn mục tiêu/cấu hình, hiểu trẻ đã làm gì và cân nhắc hoạt động tiếp theo.
- **Trở ngại cần kiểm chứng:** Tổng điểm không giải thích trợ giúp; khó phân biệt hoàn thành với đúng; không rõ lý do đề xuất chuyển mức.
- **Thiết kế đề xuất:** Lưu cấu hình theo hồ sơ, bảng có số câu/chế độ/trợ giúp, lý do gợi ý và lựa chọn điều chỉnh.
- **Không được giả định:** Người chăm sóc ghi chính xác mọi mức trợ giúp; vì vậy cần lựa chọn chưa rõ.
- **Kiểm chứng:** Người lớn đọc báo cáo mẫu, nêu đúng ý nghĩa và lý do gợi ý, lựa chọn hành động có thể giải thích.

### P04 — Cô Linh, giáo viên: cần xem đúng lớp và rà soát nội dung

- **Bối cảnh giả định:** Có thời gian hạn chế để xem tiến độ và góp ý học liệu cho nhóm.
- **Mục tiêu:** Nhận biết kỹ năng cần củng cố, câu hỏi cần xem lại và giới hạn của kết quả.
- **Trở ngại cần kiểm chứng:** Báo cáo tổng hợp che khuất chế độ học/trợ giúp; nhiều biểu đồ nhưng không hỗ trợ quyết định.
- **Thiết kế đề xuất:** Báo cáo lớp được cấp quyền, số liệu có ngữ cảnh và quy trình rà soát học liệu tối thiểu.
- **Không được giả định:** Giáo viên cần toàn bộ chức năng quản lý trường/lớp hoặc đã cam kết duyệt học liệu.
- **Kiểm chứng:** Trao đổi quyết định thường gặp và thử tìm thông tin trên báo cáo mẫu; xác nhận khả năng tham gia rà soát.

## 6. Kịch bản và tác vụ chính

| Mã | Tình huống / luồng đề xuất | Kết quả mong đợi | Trường hợp cần quan sát |
|---|---|---|---|
| SC01 | Người chăm sóc đăng nhập, mở hồ sơ và cùng trẻ chọn mục tiêu, mức bài, cấu hình; trẻ chọn hoạt động | Đúng hồ sơ/cấu hình; trẻ nhận biết được hoạt động bắt đầu | Hai hồ sơ có cấu hình khác nhau; hết phiên; người lớn không có quyền |
| SC02 | Trẻ đọc hoặc nghe đoạn văn, trả lời từng câu, nhờ hướng dẫn khi cần, gửi bài; người lớn xác nhận mức trợ giúp nếu biết | Chấm/lưu ở server; thông báo đã lưu rõ; chế độ trình bày không bị ghi thành trợ giúp nội dung | Trẻ chọn sai nội dung nhưng thao tác đúng; dữ liệu trợ giúp UNKNOWN; gửi thiếu câu |
| SC03 | Trẻ chọn tạm nghỉ giữa hoạt động, ứng dụng dừng âm thanh; sau đó tiếp tục hoặc kết thúc | Không ép trẻ làm tiếp; khôi phục đúng bước trong phạm vi đã thiết kế | Chuyển nền, mở lại, phiên hết hạn, thời gian nghỉ không cộng vào thời gian học |
| SC04 | Gửi bài khi kết nối gián đoạn; ứng dụng giữ lượt gửi và thử lại với cùng mã | Không báo hoàn thành trước xác nhận; không mất/trùng kết quả đã lưu | Server đã lưu nhưng phản hồi mất; thoát/mở lại; đổi tài khoản |
| SC05 | Người lớn xem kết quả và lý do gợi ý; trẻ chọn bài tiếp, đổi bài hoặc nghỉ; thử mức mở rộng cần trẻ muốn và người lớn xác nhận | Hiểu số liệu và giữ quyền chọn; dữ liệu thiếu không được diễn giải như năng lực thấp | Hồ sơ mới, có trợ giúp, 3/5 câu hợp lệ, ngưỡng 60%/80%, nhiều kỹ năng |
| SC06 | Giáo viên mở lớp được phân công, xem tổng hợp và đánh dấu nội dung cần rà soát | Chỉ thấy dữ liệu trong quyền; xác định được hành động rà soát | Lớp ngoài quyền, mẫu nhỏ, câu đã đổi phiên bản |

Đây là kịch bản thiết kế để CR02 chuyển thành tác vụ thử; chưa có tỷ lệ hoàn thành hoặc thời gian quan sát thực tế.

## 7. Yêu cầu ưu tiên và cách nghiệm thu

P0: cần cho luồng cốt lõi/bằng chứng của bản nộp. P1: nhóm cần chốt phạm vi theo báo cáo. Các mã bên dưới truy ngược về danh sách tính năng; chưa thay cho quyết định thống nhất của nhóm.

| Mã | Yêu cầu đề xuất | Căn cứ | Ưu tiên / liên kết | Tiêu chí nghiệm thu |
|---|---|---|---|---|
| U01 | Người lớn truy cập đúng hồ sơ/lớp được liên kết | S01/S02; P03/P04 | P0 — F01–F04, CR04 | Đọc/sửa đúng quyền; yêu cầu ngoài quyền bị server từ chối |
| U02 | Mục tiêu, mức bài và hỗ trợ lưu theo từng hồ sơ | S02; H02; P01–P03 | P0 — F05, CR04/CR05 | Hai hồ sơ giữ cấu hình khác nhau; mở lại đọc đúng, không ấn định chỉ bằng tuổi |
| U03 | Luồng trẻ học có hướng dẫn ngắn và từng câu rõ | H01; SC02 | P0 — F07/F11, CR02/CR11 | Trẻ nhận biết thao tác; kiểm tra qua tác vụ, ghi lỗi và số lần được chỉ thao tác |
| U04 | Đọc/nghe và nội dung thay thế phù hợp cấu hình | S02/S04/S05; H02 | P0 — F12/F15, CR06/CR11 | Luồng chính dùng được khi tắt tiếng, chữ lớn hoặc TalkBack trong phạm vi thử; nội dung tương đương |
| U05 | Trợ giúp rõ loại, không mặc định UNKNOWN thành NONE | H03; SC02 | P0 — F13/F19, CR07 | Ghi/hiển thị được hướng dẫn thao tác, trợ giúp nội dung và chưa rõ; không tính sai vào gợi ý |
| U06 | Trẻ có thể nghỉ/dừng và trở lại bước được lưu | H04; SC03 | P0 — F14/F18/F20, CR07/CR08 | Âm thanh dừng; trạng thái khôi phục theo phạm vi công bố; thời gian nghỉ tách riêng |
| U07 | Chấm/lưu ở server, gửi lại không trùng | S01/S02; SC04 | P0 — F10/F17/F18, CR07/CR08/CR13 | Chỉ báo hoàn thành sau lưu; gửi lại/đồng thời không trùng; kết quả đối chiếu đúng phiên bản |
| U08 | Tiến độ tách hoàn thành, tỷ lệ đúng và trợ giúp | H03; P03; SC05 | P0 — F21/F22, CR09 | Có số đếm/mẫu số/chế độ/trợ giúp, dữ liệu thiếu rõ; ví dụ tính tay khớp |
| U09 | Gợi ý dựa trên quy tắc có thể kiểm tra và giải thích | S02; H06 | P0 — F23–F25, CR10 | Bộ đối chiếu các ngưỡng/dữ liệu biên khớp; người lớn diễn giải được căn cứ trong thử nghiệm |
| U10 | Trẻ cùng người lớn giữ quyền chọn hoạt động | S02; H06; SC05 | P0 — F24/F25, CR05/CR10 | Có đổi bài/nghỉ; không tự chuyển mức chỉ từ điểm; có ghi nhận lựa chọn |
| U11 | Giáo viên có báo cáo lớp và quy trình rà soát tối thiểu | S02/S03; H05 | P1 — F26, CR04/CR06/CR09 | Quyền đúng, thông tin giúp rà soát câu/kỹ năng; xác nhận khả năng dùng với giáo viên |
| U12 | Học liệu tiếng Việt có ma trận và lịch sử rà soát | S02; P01/P04 | P0 — F08–F10, CR06 | 12 bài/30 câu, ba kỹ năng/hai mức; đáp án/phiên bản/nguồn rõ, ghi tình trạng giáo viên duyệt |
| U13 | Đồng ý phù hợp, dừng/rút và xử lý dữ liệu liên kết | S01/S02; SC03 | P0 trước thử thật — F27/F28, CR12/CR14 | Có quy trình, quyền và người phụ trách; dữ liệu định danh không công khai trên repo |
| U14 | Đánh giá trên thiết bị và người dùng có bằng chứng | S01; tất cả giả định | P0 — R01/R03/R06, CR11/CR14 | Báo cáo số thực tế, cấu hình, số đếm/mẫu số, lỗi, trợ giúp, phản hồi và giới hạn |
| U15 | Cấu hình giảm chuyển động phù hợp nhu cầu | S02; H01/H02 | P1 — F16, CR05/CR11 | Rà soát hiệu ứng, lưu cấu hình; người dùng trong phạm vi thử thao tác được |

Các ngưỡng gợi ý trong báo cáo tiếp tục là cấu hình thử nghiệm: xem lượt đầu từng câu/phiên bản trong 14 ngày, trợ giúp hợp lệ, dưới 3 câu thì thiếu dữ liệu; từ 3 câu dưới 60% thì củng cố; cân nhắc mở rộng khi có ít nhất 5 câu khác nhau, từ 80%, trẻ muốn và người lớn xác nhận. Không coi đây là ngưỡng đã chứng minh hiệu quả học tập hoặc tiêu chuẩn chẩn đoán.

## 8. Phạm vi đề xuất để nhóm chốt

**Giữ trong bản nộp:** Android; hồ sơ/cấu hình; luồng học ba kỹ năng/hai mức; nghe đọc/chữ lớn/TalkBack trong phạm vi thử; trợ giúp/nghỉ; lưu chống trùng; nhật ký và tiến độ theo bối cảnh; gợi ý có giải thích; quản lý quyền/dữ liệu; kiểm thử và đánh giá.

**Thu gọn cách làm nếu cần:** Cấp tài khoản sẵn; công cụ nhập học liệu thay trang quản trị đầy đủ; vai trò giáo viên chỉ gồm lớp được phân công và quy trình rà soát tối thiểu. Thay đổi vai trò/phạm vi đã đăng ký cần trao đổi với giảng viên.

**Chưa đưa vào cốt lõi:** Mô hình dự báo/knowledge tracing, học hoàn toàn offline, đăng ký công khai/quên mật khẩu, thông báo đẩy, bảng xếp hạng và nhiều hiệu ứng. Không thu camera/micro/vị trí hoặc thực hiện chẩn đoán y khoa.

| Quyết định | Đề xuất từ CR01 | Phần còn phải xác nhận |
|---|---|---|
| Q01 — lịch | Giữ G1–G4 tương đối | Ngày nộp và ngày hạn thật do nhóm chốt |
| Q02 — quy mô | Tách khảo sát khám phá nhu cầu khỏi đánh giá sản phẩm; dùng bộ câu hỏi kèm theo trước khi tuyển | Đề bài khoảng 5–10 người phù hợp; báo cáo dự kiến 12–16 trẻ cùng người chăm sóc và 2–3 giáo viên. Nhóm xác nhận nguồn người tham gia và trao đổi với cô nếu điều chỉnh; chưa có ai được tuyển |
| Q03 — giáo viên | Giữ luồng tối thiểu U11 | Khả năng tiếp cận giáo viên và phần chức năng được nhóm/giảng viên thống nhất |
| Q04 — mục tiêu/tiếp cận | Giữ ba kỹ năng/hai mức; chọn cấu hình theo nhu cầu cá nhân | Giáo viên rà soát mức bài, thiết bị và nhu cầu thực tế có thể kiểm tra |

Đây là đề xuất nghiên cứu tài liệu, chưa phải biên bản nhóm đã đồng ý. Các quyết định trong [FEATURE_BACKLOG.md](../FEATURE_BACKLOG.md) tiếp tục để chưa chốt cho đến khi có xác nhận.

## 9. Phần đã có và phần cần bổ sung để đóng CR01

| Hạng mục | Trạng thái tại ngày soạn | Minh chứng / việc tiếp theo |
|---|---|---|
| Nguồn tài liệu và mức bằng chứng | Đã soạn | Mục 2; giữ nguồn và ngày truy cập |
| So sánh giải pháp | Đã soạn từ tài liệu chính thức | Mục 3; chưa có dùng thử thực tế các sản phẩm |
| Persona và kịch bản | Bản giả định đã soạn | Mục 5–6; kiểm chứng/sửa bằng khảo sát |
| Yêu cầu ưu tiên và truy vết | Bản đề xuất đã soạn | Mục 7; thống nhất với nhóm và cập nhật theo bằng chứng |
| Công cụ thu thập dữ liệu | Đã chuẩn bị | [CR01_FIELDWORK_KIT.md](CR01_FIELDWORK_KIT.md) |
| Khảo sát/quan sát thực tế | Chưa thực hiện trong bộ đầu ra này | Hoàng/Hùng tổ chức theo điều kiện đồng ý phù hợp, điền kết quả thật |
| Nhóm chốt phạm vi Q01–Q04 | Chưa có xác nhận | Ghi ngày, người xác nhận và quyết định vào backlog |

Chỉ đề nghị đóng toàn bộ CR01 khi người phụ trách và người kiểm tra đã xem đầu ra, nhóm đã chốt yêu cầu/phạm vi và phần khảo sát cần thiết có bằng chứng thực tế; hoặc có quyết định rõ điều chỉnh CR01 sang nghiên cứu tài liệu. Hiện có thể ghi nhận hoàn thành phần nghiên cứu tài liệu và chuẩn bị khảo sát.

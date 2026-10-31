# Kết quả kiểm tra bản mẫu

Ngày kiểm tra: 31/10/2026. Môi trường: Windows, Oracle JDK 22.0.2, Maven 3.9.9, Gradle 8.11.1, Android SDK Platform 35 / Build Tools 35.0.0.

| Kiểm tra | Kết quả |
|---|---|
| Backend Maven test | 11 ca đạt, 0 lỗi, 0 thất bại: 7 kiểm thử tích hợp và 4 kiểm thử quy tắc |
| Hai lượt gửi đồng thời | Cùng requestId/payload trả cùng kết quả; chỉ lưu 1 hoạt động và 3 câu trả lời |
| Đóng gói Spring Boot | Tạo được JAR thực thi |
| API thật trên cổng thử 18080, H2 in-memory | Đạt: health, đăng nhập, 3 hồ sơ, 12 học liệu, 3 trạng thái gợi ý, chấm 3/3, gửi lại không trùng, tiến độ và từ chối hồ sơ ngoài quyền |
| Android assembleDebug | Thành công; tạo APK debug, minSdk 26 / targetSdk 35 |
| Chữ ký APK | apksigner verify thành công, chữ ký v2 |
| Android lintDebug | Thành công, không có lỗi chặn build; còn cảnh báo cần rà soát khi phát triển tiếp |
| Gradle JVM 21 sau lỗi Android Studio chọn JDK 25 | Ghim daemon Java 21; kiểm tra Gradle nhận JVM 21.0.8 và assembleDebug thành công |

Các kiểm tra trên không sử dụng dữ liệu của trẻ. Backend tích hợp kiểm thử bằng H2, chưa kiểm tra kết nối/giao dịch với MySQL thật. Chưa chạy app trên máy ảo/điện thoại, chưa xác nhận giao diện bằng ảnh, chưa kiểm thử TalkBack/TTS trên thiết bị thật. Chưa đo hiệu năng 20 yêu cầu đồng thời, chưa tổ chức đánh giá người dùng. Các kết quả này chỉ phản ánh khả năng build và hành vi kỹ thuật đã kiểm tra.

Nhật ký kiểm tra cục bộ nằm trong `.tools/`, không kèm trong gói mã nguồn. Báo cáo JUnit nằm ở `backend/target/surefire-reports/`; APK gốc ở `android/app/build/outputs/apk/debug/app-debug.apk`. Các thư mục build được bỏ qua khi quản lý mã nguồn.

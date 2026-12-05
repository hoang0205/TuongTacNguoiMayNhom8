package vn.edu.uet.learning;

import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;

import static vn.edu.uet.learning.LearningService.error;

final class AccountInputs {
    private AccountInputs() {}

    static String username(String value) {
        String name = value == null ? "" : value.strip();
        if (!name.matches("[A-Za-z0-9._-]{3,64}")) {
            throw error(HttpStatus.BAD_REQUEST, "Tên đăng nhập cần 3–64 ký tự chữ, số, dấu chấm, gạch dưới hoặc gạch ngang.");
        }
        return name;
    }

    static String newPassword(String value) {
        if (value == null || value.isBlank() || value.codePointCount(0, value.length()) < 12
                || value.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw error(HttpStatus.BAD_REQUEST, "Mật khẩu mới cần ít nhất 12 ký tự và tối đa 72 byte UTF-8.");
        }
        return value;
    }
}

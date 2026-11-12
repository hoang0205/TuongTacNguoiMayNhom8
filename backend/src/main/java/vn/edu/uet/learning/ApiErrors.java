package vn.edu.uet.learning;

import java.util.Map;
import org.springframework.http.*;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
class ApiErrors {
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<?> status(ResponseStatusException e) { return ResponseEntity.status(e.getStatusCode()).body(Map.of("message", e.getReason())); }
    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    ResponseEntity<?> invalid(Exception e) { return ResponseEntity.badRequest().body(Map.of("message", "Dữ liệu gửi chưa hợp lệ. Kiểm tra câu hỏi, chế độ và mức trợ giúp.")); }
    // Two saves of the same settings racing past the version check.
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ResponseEntity<?> conflict(Exception e) { return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", "Cấu hình vừa được thay đổi ở nơi khác. Hãy tải lại rồi lưu lại.")); }
}

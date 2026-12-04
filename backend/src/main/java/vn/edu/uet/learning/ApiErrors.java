package vn.edu.uet.learning;

import com.fasterxml.jackson.databind.JsonMappingException;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
class ApiErrors {
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<?> status(ResponseStatusException e) { return ResponseEntity.status(e.getStatusCode()).body(Map.of("message", e.getReason())); }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<?> invalid(Exception e) { return ResponseEntity.badRequest().body(Map.of("message", "Dữ liệu gửi chưa hợp lệ. Kiểm tra câu hỏi, chế độ và mức trợ giúp.")); }
    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<?> invalidJson(HttpMessageNotReadableException e) {
        if (e.getCause() instanceof JsonMappingException mapping) {
            var path = mapping.getPath();
            if (!path.isEmpty() && path.get(path.size() - 1).getFieldName() != null)
                return ResponseEntity.badRequest().body(Map.of("message", "Giá trị của trường "
                    + path.get(path.size() - 1).getFieldName() + " không đúng định dạng."));
        }
        return ResponseEntity.badRequest().body(Map.of("message", "Nội dung yêu cầu thiếu hoặc sai định dạng JSON."));
    }
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<?> invalidParameter(MethodArgumentTypeMismatchException e) {
        return ResponseEntity.badRequest().body(Map.of("message", "Tham số " + e.getName() + " không đúng định dạng."));
    }
    // Two saves of the same settings racing past the version check.
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ResponseEntity<?> conflict(Exception e) { return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", "Cấu hình vừa được thay đổi ở nơi khác. Hãy tải lại rồi lưu lại.")); }
}

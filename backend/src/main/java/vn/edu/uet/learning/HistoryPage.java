package vn.edu.uet.learning;

import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.function.Function;
import org.springframework.http.HttpStatus;

record HistoryPage<T>(List<T> items, int page, int size, boolean hasNext) {
    static <S, T> HistoryPage<T> read(TypedQuery<S> query, int page, int size, Function<S, T> view) {
        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE - size) {
            throw LearningService.error(HttpStatus.BAD_REQUEST, "Trang phải từ 0 trở lên và mỗi trang có 1–100 mục.");
        }
        var rows = query.setFirstResult(page * size).setMaxResults(size + 1).getResultList();
        return new HistoryPage<>(rows.stream().limit(size).map(view).toList(), page, size, rows.size() > size);
    }
}

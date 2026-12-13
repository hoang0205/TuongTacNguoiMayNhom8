package vn.edu.uet.learning;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static vn.edu.uet.learning.LearningService.error;

@Service
class SubmissionHistoryService {
    private static final ZoneId REPORT_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    record Entry(long submissionId, String lessonId, String mode, String assistance,
                 int correct, int total, Instant createdAt) {}
    record Detail(Entry submission, List<LearningService.Choice> answers, List<LearningService.Feedback> feedback) {}

    private final ProfileAccess access;
    private final EntityManager entities;
    private final ObjectMapper mapper;

    SubmissionHistoryService(ProfileAccess access, EntityManager entities, ObjectMapper mapper) {
        this.access = access;
        this.entities = entities;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public HistoryPage<Entry> list(String profileId, String username, String lessonId, LocalDate from, LocalDate to,
                                   int page, int size) {
        access.checkRead(profileId, username);
        if (from != null && to != null && from.isAfter(to)) {
            throw error(HttpStatus.BAD_REQUEST, "Ngày bắt đầu không được sau ngày kết thúc.");
        }
        var jpql = new StringBuilder("select s from Submission s where s.profileId = :profileId and s.result is not null");
        Map<String, Object> parameters = new LinkedHashMap<>();
        parameters.put("profileId", profileId);
        if (lessonId != null) {
            jpql.append(" and s.lessonId = :lessonId");
            parameters.put("lessonId", lessonId);
        }
        if (from != null) {
            jpql.append(" and s.createdAt >= :from");
            parameters.put("from", from.atStartOfDay(REPORT_ZONE).toInstant());
        }
        if (to != null && !to.equals(LocalDate.MAX)) {
            jpql.append(" and s.createdAt < :until");
            parameters.put("until", to.plusDays(1).atStartOfDay(REPORT_ZONE).toInstant());
        }
        var query = entities.createQuery(jpql.append(" order by s.createdAt desc, s.id desc").toString(), Submission.class);
        parameters.forEach(query::setParameter);
        return HistoryPage.read(query, page, size, row -> entry(row, result(row)));
    }

    @Transactional(readOnly = true)
    public Detail detail(String profileId, String username, long submissionId) {
        access.checkRead(profileId, username);
        var row = entities.createQuery("""
            select s from Submission s where s.profileId = :profileId and s.id = :id and s.result is not null
            """, Submission.class).setParameter("profileId", profileId).setParameter("id", submissionId)
            .getResultList().stream().findFirst()
            .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Không tìm thấy lượt nộp bài."));
        var result = result(row);
        var request = row.payload == null ? null : read(row.payload, LearningService.SubmitRequest.class);
        var answers = request == null || request.answers() == null ? List.<LearningService.Choice>of() : request.answers();
        return new Detail(entry(row, result), answers, result.feedback());
    }

    private Entry entry(Submission row, LearningService.SubmitResult result) {
        return new Entry(row.id, row.lessonId, row.mode, row.assistance, result.correct(), result.total(), row.createdAt);
    }

    private LearningService.SubmitResult result(Submission row) {
        return read(row.result, LearningService.SubmitResult.class);
    }

    private <T> T read(String json, Class<T> type) {
        try {
            return mapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot read stored submission", e);
        }
    }
}

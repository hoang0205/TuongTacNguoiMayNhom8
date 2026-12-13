package vn.edu.uet.learning;

import jakarta.persistence.EntityManager;
import java.security.Principal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import static vn.edu.uet.learning.LearningService.error;

@RestController
class PathResultHistoryController {
    record Entry(String clientId, String itemId, int sessionIndex, Integer sessionBaseNumber, Boolean sessionInserted,
                 PathResult.Step step, PathResult.Strand strand, PathResult.Observation observation, boolean transfer,
                 PathResult.ErrorType errorType, String example, int fluencyScore, long day, Instant createdAt) {}

    private final ProfileAccess access;
    private final EntityManager entities;

    PathResultHistoryController(ProfileAccess access, EntityManager entities) {
        this.access = access;
        this.entities = entities;
    }

    @GetMapping("/api/profiles/{id}/path-results")
    HistoryPage<Entry> list(@PathVariable String id, Principal user,
        @RequestParam(required = false) Integer sessionIndex,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        access.checkRead(id, user.getName());
        if (sessionIndex != null && sessionIndex < 0) {
            throw error(HttpStatus.BAD_REQUEST, "Chỉ số buổi học phải là số nguyên không âm.");
        }
        if (from != null && to != null && from.isAfter(to)) {
            throw error(HttpStatus.BAD_REQUEST, "Ngày bắt đầu không được sau ngày kết thúc.");
        }

        var jpql = new StringBuilder("select r from PathResult r where r.profileId = :id");
        Map<String, Object> parameters = new LinkedHashMap<>();
        parameters.put("id", id);
        if (sessionIndex != null) {
            jpql.append(" and r.sessionIndex = :sessionIndex");
            parameters.put("sessionIndex", sessionIndex);
        }
        if (from != null) {
            jpql.append(" and r.day >= :from");
            parameters.put("from", from.toEpochDay());
        }
        if (to != null) {
            jpql.append(" and r.day <= :to");
            parameters.put("to", to.toEpochDay());
        }
        var query = entities.createQuery(jpql.append(" order by r.day desc, r.id desc").toString(), PathResult.class);
        parameters.forEach(query::setParameter);
        return HistoryPage.read(query, page, size, row -> new Entry(row.clientId, row.itemId, row.sessionIndex,
            row.sessionBaseNumber, row.sessionInserted, row.step, row.strand, row.observation, row.transfer,
            row.errorType, row.example, row.fluencyScore, row.day, row.createdAt));
    }
}

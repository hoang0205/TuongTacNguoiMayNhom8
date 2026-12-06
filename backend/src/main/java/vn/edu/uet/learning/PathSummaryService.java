package vn.edu.uet.learning;

import static vn.edu.uet.learning.LearningService.error;
import static vn.edu.uet.learning.PathResult.*;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
class PathSummaryService {
    private static final int CHAPTER_ONE_SESSIONS = 8;
    private static final ZoneId REPORT_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final int MAX_EXAMPLES = 3;

    record Total(long yes, long help, long no) {}
    record Session(long index, String label, long day, long yes, long help, long no, boolean current) {}
    record ErrorObservations(long help, long no) {}
    record ErrorSummary(ErrorType type, long count, List<String> examples, ErrorObservations observations) {}
    record Summary(String scope, Total total, List<Session> sessions, List<ErrorSummary> errors, List<ErrorType> untouchedTypes) {}

    private record SessionIdentity(long baseNumber, boolean inserted) {
        String label() { return inserted ? "Ôn lại" : "Buổi " + baseNumber; }
    }

    private static class Counts {
        long yes;
        long help;
        long no;

        void add(Observation observation) {
            switch (observation) {
                case YES -> yes++;
                case HELP -> help++;
                case NO -> no++;
            }
        }
    }

    private static class SessionCounts extends Counts {
        long day;
        SessionCounts(long day) { this.day = day; }
    }

    private static class ErrorCounts extends Counts {
        final Set<String> examples = new LinkedHashSet<>();

        void add(PathResult result) {
            super.add(result.observation);
            if (examples.size() < MAX_EXAMPLES && result.example != null && !result.example.isBlank()) {
                examples.add(result.example);
            }
        }

        ErrorSummary view(ErrorType type) {
            return new ErrorSummary(type, help + no, List.copyOf(examples), new ErrorObservations(help, no));
        }
    }

    private final ProfileAccess access;
    private final PathStateRepository states;
    private final PathResultRepository results;
    private final ObjectMapper mapper;

    PathSummaryService(ProfileAccess access, PathStateRepository states, PathResultRepository results, ObjectMapper mapper) {
        this.access = access;
        this.states = states;
        this.results = results;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Summary summary(String profileId, String username, String scope, String chapter) {
        access.checkRead(profileId, username);
        if (!"WEEK".equals(scope) && !"CHAPTER".equals(scope))
            throw error(HttpStatus.BAD_REQUEST, "Phạm vi tiến độ phải là WEEK hoặc CHAPTER.");
        if ("CHAPTER".equals(scope) && !"1".equals(chapter))
            throw error(HttpStatus.BAD_REQUEST, "Hiện chỉ có dữ liệu tiến độ cho Chặng 1.");

        var state = states.findById(profileId);
        var stateInsertions = new TreeSet<Integer>();
        SessionIdentity current = null;
        if (state.isPresent()) {
            try {
                var tree = mapper.readTree(state.get().stateJson);
                var inserted = tree.path("inserted");
                if (inserted.isArray()) {
                    for (var base : inserted) {
                        if (base.isIntegralNumber() && base.canConvertToInt()
                                && base.intValue() >= 1 && base.intValue() <= CHAPTER_ONE_SESSIONS) {
                            stateInsertions.add(base.intValue());
                        }
                    }
                }
                var index = tree.path("sessionIndex");
                if (index.isIntegralNumber() && index.canConvertToInt() && index.intValue() >= 0)
                    current = identityAt(index.intValue(), stateInsertions);
            } catch (JsonProcessingException e) {
                throw new IllegalStateException("Cannot read path state for " + profileId, e);
            }
        }
        var insertions = new TreeSet<>(stateInsertions);
        insertions.addAll(results.insertedSessions(profileId));
        long today = LocalDate.now(REPORT_ZONE).toEpochDay();
        List<PathResult> rows = "WEEK".equals(scope)
            ? results.findByProfileIdAndDayBetweenOrderByDayAscIdAsc(profileId, today - 6, today)
            : results.chapterOne(profileId, CHAPTER_ONE_SESSIONS + insertions.size());

        var total = new Counts();
        var bySession = new TreeMap<Long, SessionCounts>();
        var byError = new EnumMap<ErrorType, ErrorCounts>(ErrorType.class);
        for (var row : rows) {
            total.add(row.observation);
            long index = row.sessionBaseNumber == null ? row.sessionIndex
                : indexOf(new SessionIdentity(row.sessionBaseNumber, row.sessionInserted), insertions);
            var session = bySession.computeIfAbsent(index, ignored -> new SessionCounts(row.day));
            session.add(row.observation);
            session.day = row.day;
            if (row.errorType != null && row.observation != Observation.YES)
                byError.computeIfAbsent(row.errorType, ignored -> new ErrorCounts()).add(row);
        }

        long currentIndex = current == null ? -1 : indexOf(current, insertions);
        var sessions = bySession.entrySet().stream().map(entry -> {
            long index = entry.getKey();
            var counts = entry.getValue();
            return new Session(index, identityAt(index, insertions).label(), counts.day,
                counts.yes, counts.help, counts.no, index == currentIndex);
        }).toList();
        var errors = byError.entrySet().stream().map(entry -> entry.getValue().view(entry.getKey()))
            .sorted(Comparator.comparingLong(ErrorSummary::count).reversed().thenComparing(ErrorSummary::type)).toList();
        var untouched = Arrays.stream(ErrorType.values()).filter(type -> !byError.containsKey(type)).toList();
        return new Summary(scope, new Total(total.yes, total.help, total.no), sessions, errors, untouched);
    }

    private static long indexOf(SessionIdentity session, NavigableSet<Integer> insertions) {
        long base = session.baseNumber();
        int preceding = base > Integer.MAX_VALUE ? insertions.size() : insertions.headSet((int) base).size();
        return base - 1 + preceding + (session.inserted() ? 1 : 0);
    }

    private static SessionIdentity identityAt(long index, NavigableSet<Integer> insertions) {
        long base = index + 1;
        for (int insertion : insertions) {
            if (base == insertion + 1L) return new SessionIdentity(insertion, true);
            if (base <= insertion) break;
            base--;
        }
        return new SessionIdentity(base, false);
    }
}

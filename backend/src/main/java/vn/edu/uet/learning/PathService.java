package vn.edu.uet.learning;

import static vn.edu.uet.learning.LearningService.error;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
class PathService {
    private static final int MAX_STATE_BYTES = 256 * 1024;

    record StateInput(String stateJson, String contentVersion, JsonNode version) {}
    record StateView(String stateJson, String contentVersion, Instant updatedAt, int version) {}
    record ConflictView(String message, StateView current) {}

    static class StateConflict extends RuntimeException {
        final StateView current;
        StateConflict(StateView current) { this.current = current; }
    }

    record ResultInput(String clientId, String itemId, Integer sessionIndex, String step, String strand,
                       String observation, Boolean transfer, String errorType, String example, Integer fluencyScore,
                       Long day, Integer sessionBaseNumber, Boolean sessionInserted) {}

    private final ProfileAccess access;
    private final ProfileRepository profiles;
    private final PathStateRepository states;
    private final PathResultRepository results;
    private final ObjectMapper mapper;

    PathService(ProfileAccess access, ProfileRepository profiles, PathStateRepository states,
                PathResultRepository results, ObjectMapper mapper) {
        this.access = access;
        this.profiles = profiles;
        this.states = states;
        this.results = results;
        this.mapper = mapper;
    }

    Optional<StateView> state(String profileId, String username) {
        access.checkRead(profileId, username);
        return states.findById(profileId).map(PathService::view);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public StateView saveState(String profileId, String username, StateInput input) {
        checkWriteAndLock(profileId, username);
        String json = input.stateJson();
        if (json == null || json.isBlank())
            throw error(HttpStatus.BAD_REQUEST, "Cần gửi trạng thái lộ trình trong stateJson.");
        if (json.length() > MAX_STATE_BYTES || json.getBytes(StandardCharsets.UTF_8).length > MAX_STATE_BYTES)
            throw error(HttpStatus.BAD_REQUEST, "Trạng thái lộ trình có kích thước tối đa 256 KB.");
        try {
            JsonNode tree = mapper.reader().with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).readTree(json);
            if (tree == null || !tree.isObject())
                throw error(HttpStatus.BAD_REQUEST, "stateJson phải chứa một đối tượng JSON.");
        } catch (JsonProcessingException e) {
            throw error(HttpStatus.BAD_REQUEST, "stateJson phải chứa một đối tượng JSON hợp lệ.");
        }
        String contentVersion = requiredText(input.contentVersion(), 80, "Phiên bản gói nội dung");
        Integer version = null;
        if (input.version() != null && !input.version().isNull()) {
            if (!input.version().isIntegralNumber() || !input.version().canConvertToInt() || input.version().intValue() < 0)
                throw error(HttpStatus.BAD_REQUEST, "Phiên bản trạng thái phải là số nguyên không âm hoặc null.");
            version = input.version().intValue();
        }
        PathState state = states.findById(profileId).orElseGet(() -> new PathState(profileId));
        if (!Objects.equals(state.version, version))
            throw new StateConflict(state.version == null ? null : view(state));

        state.stateJson = json;
        state.contentVersion = contentVersion;
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        state.updatedAt = state.updatedAt == null || now.isAfter(state.updatedAt)
            ? now : state.updatedAt.plus(1, ChronoUnit.MICROS);
        return view(states.saveAndFlush(state));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public int saveResults(String profileId, String username, List<ResultInput> inputs) {
        checkWriteAndLock(profileId, username);
        if (inputs.size() > 200)
            throw error(HttpStatus.BAD_REQUEST, "Mỗi lần chỉ gửi tối đa 200 kết quả lộ trình.");

        Map<String, ResultInput> batch = new LinkedHashMap<>();
        for (var input : inputs) {
            if (input == null) throw error(HttpStatus.BAD_REQUEST, "Kết quả lộ trình không được bỏ trống.");
            batch.putIfAbsent(requiredText(input.clientId(), 128, "Mã kết quả"), input);
        }
        if (batch.isEmpty()) return 0;

        results.existingClientIds(profileId, batch.keySet()).forEach(batch::remove);
        Instant now = Instant.now();
        var rows = batch.entrySet().stream()
            .map(entry -> result(profileId, entry.getKey(), entry.getValue(), now)).toList();
        results.saveAll(rows);
        return rows.size();
    }

    private void checkWriteAndLock(String profileId, String username) {
        access.checkWrite(profileId, username);
        profiles.lockById(profileId).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Không tìm thấy hồ sơ."));
    }

    private static StateView view(PathState state) {
        return new StateView(state.stateJson, state.contentVersion, state.updatedAt, state.version);
    }

    private static PathResult result(String profileId, String clientId, ResultInput input, Instant now) {
        if (input.sessionIndex() == null || input.sessionIndex() < 0)
            throw error(HttpStatus.BAD_REQUEST, "Chỉ số buổi học phải là số nguyên không âm.");
        if (input.day() == null)
            throw error(HttpStatus.BAD_REQUEST, "Cần gửi ngày học dưới dạng số ngày kể từ 01/01/1970.");
        if (input.transfer() == null)
            throw error(HttpStatus.BAD_REQUEST, "Cần xác định kết quả có thuộc bài vận dụng hay không.");
        if (input.fluencyScore() != null && input.fluencyScore() < 0)
            throw error(HttpStatus.BAD_REQUEST, "Điểm đọc trôi chảy phải là số nguyên không âm.");
        if ((input.sessionBaseNumber() == null) != (input.sessionInserted() == null)
                || (input.sessionBaseNumber() != null && input.sessionBaseNumber() <= 0))
            throw error(HttpStatus.BAD_REQUEST, "Số buổi gốc phải lớn hơn 0 và gửi cùng cờ buổi chèn.");
        if (input.example() != null && input.example().length() > 160)
            throw error(HttpStatus.BAD_REQUEST, "Ví dụ lỗi có tối đa 160 ký tự.");

        var row = new PathResult();
        row.profileId = profileId;
        row.clientId = clientId;
        row.itemId = requiredText(input.itemId(), 160, "Mã mục học");
        row.sessionIndex = input.sessionIndex();
        row.sessionBaseNumber = input.sessionBaseNumber();
        row.sessionInserted = input.sessionInserted();
        row.step = value(PathResult.Step.class, input.step(), "Bước học phải là REVIEW, FOCUS hoặc STORY.");
        row.strand = value(PathResult.Strand.class, input.strand(), "Mạch học phải từ M1 đến M5.");
        row.observation = value(PathResult.Observation.class, input.observation(), "Kết quả phải là YES, HELP hoặc NO.");
        row.transfer = input.transfer();
        row.errorType = input.errorType() == null ? null : value(PathResult.ErrorType.class, input.errorType(),
            "Loại lỗi phải là TONE, ONSET, RHYME, SENTENCE hoặc STORY.");
        row.example = input.example();
        row.fluencyScore = input.fluencyScore() == null ? 0 : input.fluencyScore();
        row.day = input.day();
        row.createdAt = now;
        return row;
    }

    private static String requiredText(String value, int max, String field) {
        if (value == null || value.isBlank() || value.length() > max)
            throw error(HttpStatus.BAD_REQUEST, field + " cần từ 1 đến " + max + " ký tự.");
        return value.strip();
    }

    private static <E extends Enum<E>> E value(Class<E> type, String value, String message) {
        if (value != null) {
            try { return Enum.valueOf(type, value); }
            catch (IllegalArgumentException e) { throw error(HttpStatus.BAD_REQUEST, message); }
        }
        throw error(HttpStatus.BAD_REQUEST, message);
    }
}

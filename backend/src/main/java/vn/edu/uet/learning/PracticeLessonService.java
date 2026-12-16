package vn.edu.uet.learning;

import static vn.edu.uet.learning.LearningService.error;
import static vn.edu.uet.learning.PracticeLesson.Status;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class PracticeLessonService {
    private static final String PREFIX = "practice-";

    record QuestionInput(String prompt, List<String> options, Integer correctIndex) {}
    record Input(UUID requestId, String title, String passage, String question, List<String> options, Integer correctIndex,
                 List<QuestionInput> questions, String status, String focusTag) {
        Input(UUID requestId, String title, String passage, String question, List<String> options, Integer correctIndex) {
            this(requestId, title, passage, question, options, correctIndex, null, null, null);
        }
    }
    record Edit(String title, String passage, List<QuestionInput> questions, String status, JsonNode focusTag) {}
    record QuestionView(String id, int version, String prompt, List<String> options,
                        @JsonInclude(JsonInclude.Include.NON_NULL) Integer correctIndex, List<String> hints) {}
    record View(String id, String title, String skill, String skillLabel, String level, String content,
                List<QuestionView> questions, Status status, String focusTag, Instant assignedAt, Instant updatedAt, boolean aiGenerated) {}

    private final PracticeLessonRepository lessons;
    private final ProfileRepository profiles;
    private final ProfileAccess access;
    private final Catalog catalog;
    private final ObjectMapper mapper;

    PracticeLessonService(PracticeLessonRepository lessons, ProfileRepository profiles,
                          ProfileAccess access, Catalog catalog, ObjectMapper mapper) {
        this.lessons = lessons;
        this.profiles = profiles;
        this.access = access;
        this.catalog = catalog;
        this.mapper = mapper;
    }

    List<View> list(String profileId, String username, boolean authoring) {
        if (authoring) access.checkWrite(profileId, username);
        else access.checkRead(profileId, username);
        return lessons.findByProfileIdOrderByCreatedAtDescId(profileId).stream()
            .filter(row -> authoring || row.status != Status.DRAFT)
            .map(row -> view(row, decode(row), authoring)).toList();
    }

    View detail(String profileId, String username, String lessonId, boolean authoring) {
        if (authoring) access.checkWrite(profileId, username);
        else access.checkRead(profileId, username);
        var row = requireLesson(profileId, lessonId);
        if (!authoring && row.status == Status.DRAFT) throw error(HttpStatus.NOT_FOUND, "Không tìm thấy bài đọc.");
        return view(row, decode(row), authoring);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public View generate(String profileId, String username, AiCoachController.Draft request, List<String> examples) {
        checkWriteAndLock(profileId, username);
        String id = practiceId(profileId, request.requestId());
        String signature = request.topic().name() + "/" + request.questionCount();
        var existing = lessons.findByIdAndProfileId(id, profileId);
        if (existing.isPresent()) {
            var row = existing.get();
            if (!signature.equals(row.aiRequest)) throw requestConflict();
            // A late retry must not overwrite a parent's edit, approval or newer observations.
            return view(row, decode(row), true);
        }
        var input = PracticeComposer.compose(request.requestId(), request.topic(), request.questionCount(), examples);
        return save(profileId, id, input, signature);
    }

    private static String practiceId(String profileId, UUID requestId) {
        String key = profileId + "/" + requestId;
        return PREFIX + UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8));
    }

    private static ResponseStatusException requestConflict() {
        return error(HttpStatus.CONFLICT, "Mã tạo bài đã được dùng cho nội dung khác.");
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public View create(String profileId, String username, Input input) {
        checkWriteAndLock(profileId, username);
        if (input.requestId() == null) throw error(HttpStatus.BAD_REQUEST, "Cần gửi mã tạo bài requestId.");
        return save(profileId, practiceId(profileId, input.requestId()), input, null);
    }

    private View save(String profileId, String id, Input input, String aiRequest) {
        String title = requiredText(input.title(), 60, "Tên bài");
        String passage = requiredText(input.passage(), 600, "Đoạn đọc");
        var requested = input.questions() == null
            ? List.of(new QuestionInput(input.question(), input.options(), input.correctIndex()))
            : input.questions();
        var questions = questions(id, requested, 1);
        Status status = aiRequest != null ? Status.DRAFT
            : (input.status() == null ? Status.ASSIGNED : status(input.status()));
        String tag = focusTag(input.focusTag());

        var content = new Catalog.Lesson(id, title, "DETAIL", RecommendationEngine.label("DETAIL"), "BASIC", passage, questions, null);
        var previous = lessons.findByIdAndProfileId(id, profileId);
        if (previous.isPresent()) {
            var row = previous.get();
            var saved = decode(row);
            if (row.aiRequest != null || !saved.equals(content) || !Objects.equals(row.focusTag, tag)) throw requestConflict();
            return view(row, saved, false);
        }
        var row = new PracticeLesson(id, profileId, encode(content), status, tag);
        row.aiRequest = aiRequest;
        if (aiRequest != null) row.aiHints = makeHints(content);
        return view(lessons.save(row), content, aiRequest != null);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public View update(String profileId, String username, String lessonId, Edit edit) {
        checkWriteAndLock(profileId, username);
        var row = requireLesson(profileId, lessonId);
        boolean generated = row.aiRequest != null;
        if (generated && edit.status() != null && status(edit.status()) != Status.DRAFT)
            throw error(HttpStatus.CONFLICT, "Hãy lưu nháp và duyệt bài trước khi giao.");
        var previous = decode(row);
        var title = edit.title() == null ? previous.title() : requiredText(edit.title(), 60, "Tên bài");
        var passage = edit.passage() == null ? previous.content() : requiredText(edit.passage(), 600, "Đoạn đọc");
        int version = previous.questions().get(0).version();
        var questions = edit.questions() == null ? previous.questions() : questions(lessonId, edit.questions(), version);
        if (generated || !questions.equals(previous.questions()) || !passage.equals(previous.content())) {
            questions = questions.stream().map(q -> new Catalog.Question(q.id(), version + 1,
                q.prompt(), q.options(), q.correctIndex(), q.explanation())).toList();
        }
        var updated = new Catalog.Lesson(lessonId, title, previous.skill(), previous.skillLabel(),
            previous.level(), passage, questions, previous.source());
        if (edit.focusTag() != null) {
            if (!edit.focusTag().isNull() && !edit.focusTag().isTextual())
                throw error(HttpStatus.BAD_REQUEST, "Nhãn trọng tâm phải là chuỗi hoặc null.");
            row.focusTag = focusTag(edit.focusTag().textValue());
        }
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        if (generated) {
            setStatus(row, Status.DRAFT, now);
            row.aiHints = makeHints(updated);
        } else if (edit.status() != null) setStatus(row, status(edit.status()), now);
        row.contentJson = encode(updated);
        row.updatedAt = now;
        return view(row, updated, generated);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public View assign(String profileId, String username, String lessonId, Integer reviewedVersion) {
        checkWriteAndLock(profileId, username);
        var row = requireLesson(profileId, lessonId);
        var content = decode(row);
        if (row.aiRequest != null && !Objects.equals(content.questions().get(0).version(), reviewedVersion))
            throw error(HttpStatus.CONFLICT, "Hãy xem và duyệt phiên bản mới nhất của bài luyện.");
        if (row.status != Status.ASSIGNED) {
            Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
            if (row.aiRequest != null) {
                row.reviewedBy = username;
                row.reviewedAt = now;
                row.reviewedVersion = reviewedVersion;
            }
            setStatus(row, Status.ASSIGNED, now);
            row.updatedAt = now;
        }
        return view(row, content, false);
    }

    Catalog.Lesson resolve(String profileId, String lessonId) {
        if (!lessonId.startsWith(PREFIX)) return catalog.get(lessonId);
        var row = requireLesson(profileId, lessonId);
        if (row.status == Status.DRAFT) throw error(HttpStatus.NOT_FOUND, "Bài luyện chưa được giao.");
        return decode(row);
    }

    void complete(String profileId, String lessonId, Instant now) {
        if (!lessonId.startsWith(PREFIX)) return;
        var row = requireLesson(profileId, lessonId);
        if (row.status == Status.ASSIGNED) {
            row.status = Status.DONE;
            row.updatedAt = now.truncatedTo(ChronoUnit.MICROS);
        }
    }

    void resetAssignments(String profileId) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        for (var lesson : lessons.findByProfileIdOrderByCreatedAtDescId(profileId)) {
            if (lesson.status != Status.DRAFT) setStatus(lesson, Status.DRAFT, now);
        }
    }

    private void checkWriteAndLock(String profileId, String username) {
        access.checkWrite(profileId, username);
        profiles.lockById(profileId).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Không tìm thấy hồ sơ."));
    }

    private PracticeLesson requireLesson(String profileId, String lessonId) {
        return lessons.findByIdAndProfileId(lessonId, profileId)
            .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Không tìm thấy bài đọc."));
    }

    private static void setStatus(PracticeLesson row, Status status, Instant now) {
        if (row.status == status) return;
        if (status == Status.DRAFT) {
            row.assignedAt = null;
            row.reviewedAt = null;
            row.reviewedBy = null;
            row.reviewedVersion = null;
        }
        if (status == Status.ASSIGNED || (status == Status.DONE && row.assignedAt == null)) row.assignedAt = now;
        row.status = status;
    }

    private static Status status(String value) {
        try { return Status.valueOf(value); }
        catch (IllegalArgumentException e) {
            throw error(HttpStatus.BAD_REQUEST, "Trạng thái bài luyện phải là DRAFT, ASSIGNED hoặc DONE.");
        }
    }

    private static String focusTag(String tag) {
        return tag == null ? null : requiredText(tag, 40, "Nhãn trọng tâm");
    }

    private static String requiredText(String value, int max, String field) {
        String trimmed = value == null ? "" : value.strip();
        if (trimmed.isEmpty() || trimmed.length() > max)
            throw error(HttpStatus.BAD_REQUEST, field + " cần từ 1 đến " + max + " ký tự.");
        return trimmed;
    }

    private static List<Catalog.Question> questions(String id, List<QuestionInput> inputs, int version) {
        if (inputs.isEmpty() || inputs.size() > 3)
            throw error(HttpStatus.BAD_REQUEST, "Mỗi bài luyện cần từ 1 đến 3 câu hỏi.");
        var questions = new ArrayList<Catalog.Question>();
        for (int i = 0; i < inputs.size(); i++) {
            var input = inputs.get(i);
            String field = "Câu " + (i + 1);
            if (input == null || input.options() == null || input.options().size() < 2 || input.options().size() > 3)
                throw error(HttpStatus.BAD_REQUEST, field + " cần 1 đáp án đúng và 1–2 đáp án nhiễu.");
            var prompt = requiredText(input.prompt(), 240, field);
            var options = input.options().stream().map(option -> requiredText(option, 120, "Đáp án của " + field)).toList();
            var correctIndex = input.correctIndex();
            if (correctIndex == null || correctIndex < 0 || correctIndex >= options.size())
                throw error(HttpStatus.BAD_REQUEST, "Chỉ số đáp án đúng của " + field + " không hợp lệ.");
            if (options.stream().distinct().count() != options.size())
                throw error(HttpStatus.BAD_REQUEST, "Các đáp án của " + field + " cần khác nhau.");
            questions.add(new Catalog.Question(id + "-q" + (i + 1), version, prompt, options,
                correctIndex, "Đáp án đúng: " + options.get(correctIndex)));
        }
        return questions;
    }

    private String makeHints(Catalog.Lesson content) {
        try {
            var byId = new LinkedHashMap<String, List<String>>();
            for (var q : content.questions()) {
                var levels = PracticeComposer.hints(content.content(), q.prompt(), q.options(), q.correctIndex());
                if (levels.size() != 3)
                    throw error(HttpStatus.BAD_REQUEST, "Không thể tạo đủ gợi ý mà không lộ lựa chọn. Hãy chỉnh câu hỏi hoặc các đáp án.");
                byId.put(q.id(), levels);
            }
            return mapper.writeValueAsString(byId);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot save practice hints", e);
        }
    }

    private View view(PracticeLesson row, Catalog.Lesson content, boolean includeAnswers) {
        // Persist the exact hints the adult saw. Model changes never alter an approved version.
        Map<String, List<String>> hints;
        try {
            hints = row.aiHints == null ? Map.of() : mapper.readValue(row.aiHints, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot read practice hints", e);
        }
        return new View(content.id(), content.title(), content.skill(), content.skillLabel(), content.level(), content.content(),
            content.questions().stream().map(q -> new QuestionView(q.id(), q.version(), q.prompt(), q.options(),
                includeAnswers ? q.correctIndex() : null, hints.getOrDefault(q.id(), List.of()))).toList(),
            row.status, row.focusTag, row.assignedAt, row.updatedAt, row.aiRequest != null);
    }

    private Catalog.Lesson decode(PracticeLesson lesson) {
        try {
            return mapper.readValue(lesson.contentJson, Catalog.Lesson.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot read practice lesson " + lesson.id, e);
        }
    }

    private String encode(Catalog.Lesson lesson) {
        try {
            return mapper.writeValueAsString(lesson);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot save practice lesson " + lesson.id(), e);
        }
    }
}

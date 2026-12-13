package vn.edu.uet.learning;

import static vn.edu.uet.learning.LearningService.error;
import static vn.edu.uet.learning.PracticeLesson.Status;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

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
                        @JsonInclude(JsonInclude.Include.NON_NULL) Integer correctIndex) {}
    record View(String id, String title, String skill, String skillLabel, String level, String content,
                List<QuestionView> questions, Status status, String focusTag, Instant assignedAt, Instant updatedAt) {}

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

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public View create(String profileId, String username, Input input) {
        checkWriteAndLock(profileId, username);
        if (input.requestId() == null) throw error(HttpStatus.BAD_REQUEST, "Cần gửi mã tạo bài requestId.");
        String key = profileId + "/" + input.requestId();
        String id = PREFIX + UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8));

        String title = requiredText(input.title(), 60, "Tên bài");
        String passage = requiredText(input.passage(), 600, "Đoạn đọc");
        var requested = input.questions() == null
            ? List.of(new QuestionInput(input.question(), input.options(), input.correctIndex()))
            : input.questions();
        var questions = questions(id, requested, 1);
        Status status = input.status() == null ? Status.ASSIGNED : status(input.status());
        String tag = focusTag(input.focusTag());

        var content = new Catalog.Lesson(id, title, "DETAIL", RecommendationEngine.label("DETAIL"), "BASIC", passage, questions, null);
        var previous = lessons.findByIdAndProfileId(id, profileId);
        if (previous.isPresent()) {
            var row = previous.get();
            var saved = decode(row);
            if (!saved.equals(content) || !Objects.equals(row.focusTag, tag)) {
                throw error(HttpStatus.CONFLICT, "Mã tạo bài đã được dùng cho nội dung khác.");
            }
            return view(row, saved, false);
        }
        var row = lessons.save(new PracticeLesson(id, profileId, encode(content), status, tag));
        return view(row, content, false);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public View update(String profileId, String username, String lessonId, Edit edit) {
        checkWriteAndLock(profileId, username);
        var row = requireLesson(profileId, lessonId);
        var previous = decode(row);
        var title = edit.title() == null ? previous.title() : requiredText(edit.title(), 60, "Tên bài");
        var passage = edit.passage() == null ? previous.content() : requiredText(edit.passage(), 600, "Đoạn đọc");
        int version = previous.questions().get(0).version();
        var questions = edit.questions() == null ? previous.questions() : questions(lessonId, edit.questions(), version);
        if (!questions.equals(previous.questions()) || !passage.equals(previous.content())) {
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
        if (edit.status() != null) setStatus(row, status(edit.status()), now);
        row.contentJson = encode(updated);
        row.updatedAt = now;
        return view(row, updated, false);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public View assign(String profileId, String username, String lessonId) {
        checkWriteAndLock(profileId, username);
        var row = requireLesson(profileId, lessonId);
        if (row.status != Status.ASSIGNED) {
            Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
            setStatus(row, Status.ASSIGNED, now);
            row.updatedAt = now;
        }
        return view(row, decode(row), false);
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
        if (status == Status.DRAFT) row.assignedAt = null;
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

    private static View view(PracticeLesson row, Catalog.Lesson content, boolean includeAnswers) {
        return new View(content.id(), content.title(), content.skill(), content.skillLabel(), content.level(), content.content(),
            content.questions().stream().map(q -> new QuestionView(q.id(), q.version(), q.prompt(), q.options(),
                includeAnswers ? q.correctIndex() : null)).toList(), row.status, row.focusTag, row.assignedAt, row.updatedAt);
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

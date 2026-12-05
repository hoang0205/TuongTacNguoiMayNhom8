package vn.edu.uet.learning;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import static vn.edu.uet.learning.LearningService.error;

@Component
class Catalog {
    record Question(String id, int version, String prompt, List<String> options, int correctIndex, String explanation) {}
    record Lesson(String id, String title, String skill, String skillLabel, String level, String content, List<Question> questions, String source) {}
    record PublicQuestion(String id, int version, String prompt, List<String> options) {}
    record PublicLesson(String id, String title, String skill, String skillLabel, String level, String content, List<PublicQuestion> questions, String source) {}
    record Edition(int version, boolean archived, Lesson lesson) {}
    record QuestionInput(String prompt, List<String> options, Integer correctIndex, String explanation) {}
    record LessonInput(String title, String skill, String level, String content, List<QuestionInput> questions, String source) {}

    private final List<Lesson> bundledLessons;
    private final Map<String, Lesson> bundled;
    private final ObjectMapper mapper;
    private final JdbcTemplate jdbc;

    Catalog(ObjectMapper mapper, JdbcTemplate jdbc) throws IOException {
        this.mapper = mapper;
        this.jdbc = jdbc;
        try (var in = new ClassPathResource("lessons.json").getInputStream()) {
            bundledLessons = List.copyOf(mapper.readValue(in, new TypeReference<List<Lesson>>() {}));
        }
        var indexed = new LinkedHashMap<String, Lesson>();
        for (var lesson : bundledLessons) indexed.put(lesson.id(), lesson);
        bundled = Collections.unmodifiableMap(indexed);
    }

    List<Edition> latest() {
        Map<String, Edition> result = new LinkedHashMap<>();
        bundled.forEach((id, lesson) -> result.put(id, new Edition(1, false, lesson)));
        jdbc.query("""
            select r.edition, r.archived, r.lesson_json from lesson_catalog_revisions r
            where not exists (select 1 from lesson_catalog_revisions n
                where n.lesson_id = r.lesson_id and n.edition > r.edition)
            order by r.lesson_id
            """, this::readEdition).forEach(row -> result.put(row.lesson().id(), row));
        return List.copyOf(result.values());
    }

    List<Lesson> activeLessons() {
        return latest().stream().filter(row -> !row.archived()).map(Edition::lesson).toList();
    }

    List<Lesson> historicalLessons() {
        var history = new ArrayList<>(bundledLessons);
        jdbc.query("select edition, archived, lesson_json from lesson_catalog_revisions where archived = false",
            this::readEdition).forEach(row -> history.add(row.lesson()));
        return history;
    }

    Edition edition(String id) {
        var stored = jdbc.query("""
            select edition, archived, lesson_json from lesson_catalog_revisions where lesson_id = ?
            order by edition desc limit 1
            """, this::readEdition, id);
        if (!stored.isEmpty()) return stored.get(0);
        Lesson initial = bundled.get(id);
        if (initial == null) throw missing();
        return new Edition(1, false, initial);
    }

    Edition edition(String id, int version) {
        var rows = jdbc.query("""
            select edition, archived, lesson_json from lesson_catalog_revisions where lesson_id = ? and edition = ?
            """, this::readEdition, id, version);
        if (!rows.isEmpty()) return rows.get(0);
        Lesson initial = bundled.get(id);
        if (version != 1 || initial == null) throw missing();
        return new Edition(1, false, initial);
    }

    Lesson get(String id) {
        Edition edition = edition(id);
        if (edition.archived()) throw missing();
        return edition.lesson();
    }

    @Transactional
    public Edition create(String id, LessonInput input) {
        if (id == null || !id.matches("[a-z][a-z0-9-]{2,63}")) {
            throw error(HttpStatus.BAD_REQUEST, "Mã bài cần 3–64 ký tự, bắt đầu bằng chữ thường.");
        }
        if (bundled.containsKey(id)) throw error(HttpStatus.CONFLICT, "Mã bài đã tồn tại.");
        // Every custom lesson starts at version 1, so the key also rejects reuse of a removed ID.
        return insert(new Edition(1, false, lesson(id, 1, input)));
    }

    @Transactional
    public Edition update(String id, Integer version, LessonInput input) {
        Edition previous = requireActiveEdition(id, version);
        int next = previous.version() + 1;
        return insert(new Edition(next, false, lesson(id, next, input)));
    }

    @Transactional
    public void archive(String id, Integer version) {
        Edition previous = requireActiveEdition(id, version);
        insert(new Edition(previous.version() + 1, true, previous.lesson()));
    }

    private Edition requireActiveEdition(String id, Integer expected) {
        if (expected == null || expected < 1) throw error(HttpStatus.BAD_REQUEST, "Cần phiên bản bài hiện tại.");
        Edition current = edition(id);
        if (current.archived()) throw missing();
        if (current.version() != expected) {
            throw error(HttpStatus.CONFLICT, "Bài đã được thay đổi. Hãy tải lại trước khi lưu.");
        }
        return current;
    }

    private Edition insert(Edition row) {
        try {
            jdbc.update("insert into lesson_catalog_revisions (lesson_id, edition, archived, lesson_json) values (?, ?, ?, ?)",
                row.lesson().id(), row.version(), row.archived(), mapper.writeValueAsString(row.lesson()));
            return row;
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot encode lesson", e);
        } catch (DuplicateKeyException e) {
            throw error(HttpStatus.CONFLICT, "Mã hoặc phiên bản bài vừa được sử dụng. Hãy tải lại.");
        }
    }

    private Edition readEdition(ResultSet row, int index) throws SQLException {
        try {
            return new Edition(row.getInt("edition"), row.getBoolean("archived"),
                mapper.readValue(row.getString("lesson_json"), Lesson.class));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot decode stored lesson", e);
        }
    }

    private static Lesson lesson(String id, int version, LessonInput input) {
        if (input == null) throw error(HttpStatus.BAD_REQUEST, "Thiếu dữ liệu bài.");
        if (input.skill() == null || !ProfileService.SKILLS.contains(input.skill())
                || input.level() == null || !ProfileService.LEVELS.contains(input.level())) {
            throw error(HttpStatus.BAD_REQUEST, "Kỹ năng hoặc mức bài không hợp lệ.");
        }
        if (input.questions() == null || input.questions().isEmpty() || input.questions().size() > 30) {
            throw error(HttpStatus.BAD_REQUEST, "Mỗi bài cần từ 1 đến 30 câu hỏi.");
        }
        var questions = new ArrayList<Question>();
        for (var item : input.questions()) {
            if (item == null || item.options() == null || item.options().size() < 2 || item.options().size() > 6
                    || item.correctIndex() == null || item.correctIndex() < 0 || item.correctIndex() >= item.options().size()) {
                throw error(HttpStatus.BAD_REQUEST, "Mỗi câu cần 2–6 lựa chọn và chỉ số đáp án hợp lệ.");
            }
            var options = item.options().stream().map(option -> required(option, 255, "Lựa chọn")).toList();
            if (options.stream().distinct().count() != options.size()) {
                throw error(HttpStatus.BAD_REQUEST, "Các lựa chọn phải khác nhau.");
            }
            questions.add(new Question(id + "-q" + (questions.size() + 1), version,
                required(item.prompt(), 500, "Câu hỏi"), options, item.correctIndex(),
                required(item.explanation(), 2000, "Giải thích")));
        }
        String source = input.source() == null || input.source().isBlank() ? null : required(input.source(), 500, "Nguồn");
        return new Lesson(id, required(input.title(), 150, "Tên bài"), input.skill(), RecommendationEngine.label(input.skill()),
            input.level(), required(input.content(), 12000, "Nội dung"), List.copyOf(questions), source);
    }

    private static String required(String value, int max, String label) {
        String trimmed = value == null ? "" : value.strip();
        if (trimmed.isEmpty() || trimmed.length() > max) {
            throw error(HttpStatus.BAD_REQUEST, label + " cần từ 1 đến " + max + " ký tự.");
        }
        return trimmed;
    }

    private static RuntimeException missing() {
        return error(HttpStatus.NOT_FOUND, "Không tìm thấy học liệu.");
    }

    PublicLesson publicLesson(Lesson l) {
        return new PublicLesson(l.id(), l.title(), l.skill(), l.skillLabel(), l.level(), l.content(),
            l.questions().stream().map(q -> new PublicQuestion(q.id(), q.version(), q.prompt(), q.options())).toList(), l.source());
    }
}

package vn.edu.uet.learning;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.io.IOException;
import java.util.*;

@Component
class Catalog {
    record Question(String id, int version, String prompt, List<String> options, int correctIndex, String explanation) {}
    record Lesson(String id, String title, String skill, String skillLabel, String level, String content, List<Question> questions, String source) {}
    record PublicQuestion(String id, int version, String prompt, List<String> options) {}
    record PublicLesson(String id, String title, String skill, String skillLabel, String level, String content, List<PublicQuestion> questions, String source) {}
    final List<Lesson> lessons;
    Catalog(ObjectMapper mapper) throws IOException {
        try (var in = new ClassPathResource("lessons.json").getInputStream()) {
            lessons = mapper.readValue(in, new TypeReference<List<Lesson>>() {});
        }
    }
    Lesson get(String id) {
        return lessons.stream().filter(l -> l.id().equals(id)).findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy học liệu."));
    }
    PublicLesson publicLesson(Lesson l) {
        return new PublicLesson(l.id(), l.title(), l.skill(), l.skillLabel(), l.level(), l.content(),
            l.questions().stream().map(q -> new PublicQuestion(q.id(), q.version(), q.prompt(), q.options())).toList(), l.source());
    }
}

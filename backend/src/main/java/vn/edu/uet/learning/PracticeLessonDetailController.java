package vn.edu.uet.learning;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import static vn.edu.uet.learning.LearningService.error;

@RestController
class PracticeLessonDetailController {
    private final ProfileAccess access;
    private final PracticeLessonRepository lessons;
    private final ObjectMapper mapper;

    PracticeLessonDetailController(ProfileAccess access, PracticeLessonRepository lessons, ObjectMapper mapper) {
        this.access = access;
        this.lessons = lessons;
        this.mapper = mapper;
    }

    @GetMapping("/api/profiles/{id}/practice-lessons/{lessonId}")
    PracticeLessonService.View detail(@PathVariable String id, @PathVariable String lessonId,
                                      @RequestParam(defaultValue = "false") boolean authoring, Principal user) {
        if (authoring) access.checkWrite(id, user.getName());
        else access.checkRead(id, user.getName());

        var row = lessons.findByIdAndProfileId(lessonId, id)
            .filter(lesson -> authoring || lesson.status != PracticeLesson.Status.DRAFT)
            .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Không tìm thấy bài đọc."));
        Catalog.Lesson content;
        try {
            content = mapper.readValue(row.contentJson, Catalog.Lesson.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot read practice lesson " + lessonId, e);
        }
        var questions = content.questions().stream().map(question -> new PracticeLessonService.QuestionView(
            question.id(), question.version(), question.prompt(), question.options(),
            authoring ? question.correctIndex() : null)).toList();
        return new PracticeLessonService.View(content.id(), content.title(), content.skill(), content.skillLabel(),
            content.level(), content.content(), questions, row.status, row.focusTag, row.assignedAt, row.updatedAt);
    }
}

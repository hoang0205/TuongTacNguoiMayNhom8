package vn.edu.uet.learning;

import java.security.Principal;
import org.springframework.web.bind.annotation.*;

@RestController
class PracticeLessonDetailController {
    private final PracticeLessonService lessons;

    PracticeLessonDetailController(PracticeLessonService lessons) {
        this.lessons = lessons;
    }

    @GetMapping("/api/profiles/{id}/practice-lessons/{lessonId}")
    PracticeLessonService.View detail(@PathVariable String id, @PathVariable String lessonId,
                                      @RequestParam(defaultValue = "false") boolean authoring, Principal user) {
        return lessons.detail(id, user.getName(), lessonId, authoring);
    }
}

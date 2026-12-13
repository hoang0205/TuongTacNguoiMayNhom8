package vn.edu.uet.learning;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Transactional
class SubmissionHistoryIntegrationTest extends ManagementApiTest {
    private static final String HISTORY = "/api/profiles/new/submissions";
    private static final String PASSWORD = "demo12345";
    @Autowired SubmissionRepository submissions;
    @Autowired LearningService learning;
    @Autowired Catalog catalog;

    @Test
    void pagesAndFiltersScoredSubmissionsByLocalDateAndLesson() throws Exception {
        var parent = httpBasic("parent", PASSWORD);
        var lesson = catalog.activeLessons().get(0);
        long first = submit(lesson, "2025-02-01T17:00:00Z");
        long second = submit(lesson, "2025-02-02T12:00:00Z");
        submit(lesson, "2025-02-02T17:00:00Z");
        submit(catalog.activeLessons().get(1), "2025-02-02T13:00:00Z");

        var request = get(HISTORY).with(parent).param("lessonId", lesson.id())
            .param("from", "2025-02-02").param("to", "2025-02-02").param("size", "1");
        mvc.perform(request).andExpect(status().isOk())
            .andExpect(jsonPath("$.hasNext").value(true))
            .andExpect(jsonPath("$.items[0].submissionId").value((int) second));
        mvc.perform(request.param("page", "1")).andExpect(status().isOk())
            .andExpect(jsonPath("$.hasNext").value(false))
            .andExpect(jsonPath("$.items[0].submissionId").value((int) first));
        mvc.perform(get(HISTORY).with(parent).param("from", "2025-02-03").param("to", "2025-02-02"))
            .andExpect(status().isBadRequest());
        mvc.perform(get(HISTORY).with(parent).param("size", "101")).andExpect(status().isBadRequest());
        mvc.perform(get(HISTORY).with(parent).param("page", "-1")).andExpect(status().isBadRequest());
    }

    @Test
    void returnsStoredFeedbackOnlyWithinTheAuthorizedProfile() throws Exception {
        var lesson = catalog.activeLessons().get(0);
        long id = submit(lesson, "2025-03-01T10:00:00Z");
        mvc.perform(get(HISTORY + "/" + id).with(httpBasic("parent", PASSWORD)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.submission.lessonId").value(lesson.id()))
            .andExpect(jsonPath("$.answers[0].questionId").value(lesson.questions().get(0).id()))
            .andExpect(jsonPath("$.feedback[0].correct").value(true));
        mvc.perform(get(HISTORY + "/" + id).with(httpBasic("other-parent", PASSWORD)))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/profiles/practice/submissions/" + id).with(httpBasic("parent", PASSWORD)))
            .andExpect(status().isNotFound());
        mvc.perform(get("/api/profiles/practice/submissions").with(httpBasic("teacher", PASSWORD)))
            .andExpect(status().isOk());
        mvc.perform(get(HISTORY)).andExpect(status().isUnauthorized());
    }

    private long submit(Catalog.Lesson lesson, String timestamp) {
        var answers = lesson.questions().stream()
            .map(q -> new LearningService.Choice(q.id(), q.version(), q.correctIndex())).toList();
        var result = learning.submit("new", "parent", new LearningService.SubmitRequest(
            UUID.randomUUID(), lesson.id(), LearningService.Mode.TEXT, LearningService.Assistance.NONE, answers));
        submissions.findById(result.submissionId()).orElseThrow().createdAt = Instant.parse(timestamp);
        return result.submissionId();
    }
}

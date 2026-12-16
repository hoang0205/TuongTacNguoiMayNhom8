package vn.edu.uet.learning;

import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static vn.edu.uet.learning.LearningService.*;

@Transactional
class AnswerSupportIntegrationTest extends ManagementApiTest {
    @Autowired LearningService service;
    @Autowired Catalog catalog;
    @Autowired SubmissionRepository submissions;
    @Autowired AnswerRepository answers;

    @Test void preservesIndependentQuestionsAndFirstChoiceAcrossRetry() {
        var lesson = catalog.activeLessons().stream().filter(l -> l.questions().size() > 1).findFirst().orElseThrow();
        var first = lesson.questions().get(0);
        var choices = lesson.questions().stream().map(q -> q == first
                ? new Choice(q.id(), q.version(), q.correctIndex(), 2, (q.correctIndex()+1)%q.options().size())
                : new Choice(q.id(), q.version(), q.correctIndex())).toList();
        var request = new SubmitRequest(UUID.randomUUID(), lesson.id(), Mode.TEXT, Assistance.NONE, choices);
        var result = service.submit("new", "parent", request);
        assertEquals(result, service.submit("new", "parent", request));
        var row = submissions.findById(result.submissionId()).orElseThrow();
        assertEquals("HINT", row.assistance);
        assertTrue(row.payload.contains("\"firstSelectedIndex\""));
        var saved = answers.findAll().stream().filter(a -> a.submissionId.equals(row.id)).toList();
        assertEquals(choices.size(), saved.size());
        for (var a : saved) assertEquals(first.id().equals(a.questionId) ? "HINT" : "NONE", a.assistance);
        assertEquals(Assistance.ADULT, choices.get(0).effective(Assistance.ADULT));
        assertEquals(Assistance.HINT, choices.get(0).effective(Assistance.UNKNOWN));
        var invalid = new ArrayList<>(choices);
        invalid.set(0, new Choice(first.id(), first.version(), 0, 4, 0));
        assertEquals(400, assertThrows(ResponseStatusException.class, () -> service.submit("new", "parent",
                new SubmitRequest(UUID.randomUUID(), lesson.id(), Mode.TEXT, Assistance.NONE, invalid))).getStatusCode().value());
        invalid.set(0, new Choice(first.id(), first.version(), first.correctIndex(), 3, 0));
        assertEquals(409, assertThrows(ResponseStatusException.class, () -> service.submit("new", "parent",
                new SubmitRequest(request.requestId(), lesson.id(), Mode.TEXT, Assistance.NONE, invalid))).getStatusCode().value());
    }

    @Autowired PracticeLessonService practice;

    @Test void titleBelongsToTheSubmittedVersion() {
        var input = new PracticeLessonService.Input(UUID.randomUUID(), "Hoa sen", "Bé hái sen.", "Bé hái gì?",
                List.of("Sen", "Hồng"), 0);
        var draft = practice.create("new", "parent", input);
        var q = draft.questions().get(0);
        service.submit("new", "parent", new SubmitRequest(UUID.randomUUID(), draft.id(), Mode.TEXT,
                Assistance.NONE, List.of(new Choice(q.id(), q.version(), 0))));
        assertEquals("Hoa sen", service.progress("new", "parent").recentSubmissions().get(0).lessonTitle());
        practice.update("new", "parent", draft.id(), new PracticeLessonService.Edit("Bài mới", "Bé mua sen.", null, null, null));
        assertEquals("Bài luyện (bản 1)", service.progress("new", "parent").recentSubmissions().get(0).lessonTitle());
    }

    @Test void legacyPayloadMatchesBeforeOptionalFields() throws Exception {
        var choice = new Choice("item", 1, 0);
        assertEquals("{\"questionId\":\"item\",\"version\":1,\"selectedIndex\":0}", mapper.writeValueAsString(choice));
        assertEquals(Assistance.UNKNOWN, choice.effective(Assistance.UNKNOWN));
    }
}

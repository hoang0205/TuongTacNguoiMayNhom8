package vn.edu.uet.learning;

import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;

class RecommendationEngineTest {
    final RecommendationEngine engine = new RecommendationEngine();
    final Instant now = Instant.parse("2026-10-31T00:00:00Z");
    final Catalog catalog;
    RecommendationEngineTest() throws Exception { catalog = new Catalog(new ObjectMapper(), org.mockito.Mockito.mock(org.springframework.jdbc.core.JdbcTemplate.class)); }
    @Test void assistedFirstAnswerCannotBeReplacedWithUnassistedRetry() {
        var first = answer("q1", "HINT", true, now.minusSeconds(20));
        var retry = answer("q1", "NONE", true, now);
        assertTrue(engine.metrics(List.of(first, retry), now).isEmpty());
    }
    @Test void firstAnswerOutsideWindowCannotBeReplacedWithRetryInsideWindow() {
        assertTrue(engine.metrics(List.of(answer("q1", "NONE", false, now.minus(Duration.ofDays(15))),
            answer("q1", "NONE", true, now)), now).isEmpty());
    }
    @Test void separatesModesLevelsAndUnknownAssistance() {
        var audio = answer("q2", "NONE", true, now); audio.mode = "AUDIO";
        var extended = answer("q3", "NONE", true, now); extended.level = "EXTENDED";
        var rows = engine.metrics(List.of(answer("q1", "NONE", false, now), audio, extended, answer("q4", "UNKNOWN", true, now)), now);
        assertEquals(3, rows.size()); assertTrue(rows.stream().allMatch(m -> m.validAnswers() == 1));
    }
    @Test void rulesRespectThresholdsAndNoAdvanceFromExtendedLevel() {
        assertEquals("INSUFFICIENT_DATA", suggestion(2, 0, "BASIC").type());
        assertEquals("REINFORCE", suggestion(3, 1, "BASIC").type());
        assertEquals("PRACTICE", suggestion(5, 3, "BASIC").type()); // exactly 60%
        assertEquals("PRACTICE", suggestion(4, 4, "BASIC").type());
        assertEquals("ADVANCE", suggestion(5, 4, "BASIC").type()); // exactly 80%
        assertTrue(suggestion(5, 4, "BASIC").needsAdultConfirmation());
        assertEquals("PRACTICE", suggestion(5, 5, "EXTENDED").type());
    }
    @Test void goalChoosesStartingLessonOnlyWhileDataIsInsufficient() {
        var start = engine.suggest(List.of(), catalog, "MAIN_IDEA", "BASIC");
        var lesson = catalog.get(start.lessonId());
        assertEquals("INSUFFICIENT_DATA", start.type());
        assertEquals("MAIN_IDEA", lesson.skill()); assertEquals("BASIC", lesson.level());
        assertTrue(start.reason().contains("mục tiêu"));
        // With enough results the rules decide, whatever the goal.
        var reinforce = engine.suggest(List.of(new RecommendationEngine.Metric("DETAIL", "Tìm thông tin", "BASIC", "TEXT", 3, 1, 1 / 3.0)),
            catalog, "MAIN_IDEA", "BASIC");
        assertEquals("REINFORCE", reinforce.type());
        assertEquals("DETAIL", catalog.get(reinforce.lessonId()).skill());
    }
    private RecommendationEngine.Suggestion suggestion(int n, int correct, String level) {
        return engine.suggest(List.of(new RecommendationEngine.Metric("DETAIL", "Tìm thông tin", level, "TEXT", n, correct, (double) correct / n)), catalog);
    }
    private Answer answer(String q, String help, boolean correct, Instant at) {
        var a = new Answer(); a.questionId = q; a.version = 1; a.skill = "DETAIL"; a.level = "BASIC";
        a.mode = "TEXT"; a.assistance = help; a.correct = correct; a.createdAt = at; return a;
    }
}

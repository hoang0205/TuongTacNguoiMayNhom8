package vn.edu.uet.learning;

import java.util.*;
import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;

class RecommendationEngineTest {
    final RecommendationEngine engine = new RecommendationEngine();
    final Catalog catalog;
    RecommendationEngineTest() throws Exception { catalog = new Catalog(new ObjectMapper()); }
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
}

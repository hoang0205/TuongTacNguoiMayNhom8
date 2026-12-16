package vn.edu.uet.learning;

import static vn.edu.uet.learning.PathResult.ErrorType;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.security.Principal;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profiles/{id}")
class AiCoachController {
    private final PathSummaryService summaries;
    private final PracticeLessonService lessons;
    private final ProfileAccess access;

    AiCoachController(PathSummaryService summaries, PracticeLessonService lessons, ProfileAccess access) {
        this.summaries = summaries;
        this.lessons = lessons;
        this.access = access;
    }

    record Advice(ErrorType topic, String focusTag, String message, String reason, String source,
                  long yes, long help, long no, List<String> examples) {}
    record Draft(@NotNull UUID requestId, @NotNull ErrorType topic, @Min(1) @Max(3) int questionCount) {}
    record QuestionHints(String id, int version, List<String> hints) {}
    record Hints(String lessonId, List<QuestionHints> questions) {}

    @GetMapping("/ai/advice")
    Advice advice(@PathVariable String id, Principal user) {
        access.checkWrite(id, user.getName());
        return advise(summaries.summary(id, user.getName(), "WEEK", "1"));
    }

    static Advice advise(PathSummaryService.Summary week) {
        var total = week.total();
        long observed = total.yes() + total.help() + total.no();
        var best = week.errors().stream().max(Comparator.comparingDouble(group ->
            AdviceRanker.score(group.observations().help(), group.observations().no())));
        if (best.isEmpty()) {
            return new Advice(null, null, "Ba mẹ hãy cùng con đọc một đoạn ngắn và ghi lại cách con tự làm.",
                observed == 0 ? "Trong 7 ngày qua chưa có kết quả đồng bộ."
                    : "Trong 7 ngày qua có " + observed + " lượt nhưng chưa đủ thông tin để chọn nhóm cần ôn.",
                "Chưa đủ dữ liệu", total.yes(), total.help(), total.no(), List.of());
        }
        var group = best.get();
        var counts = group.observations();
        String topic = PracticeComposer.label(group.type());
        String message = switch (group.type()) {
            case TONE -> "Chọn hai tiếng khác dấu. Ba mẹ đọc mẫu rồi để con thử đọc lại từng tiếng.";
            case ONSET -> "Cùng con tìm hai tiếng có âm đầu dễ nhầm. Đọc chậm từng tiếng rồi để con tự thử.";
            case RHYME -> "Chọn một vần con còn vướng. Cùng tìm hai tiếng chứa vần đó rồi để con tự đọc.";
            case SENTENCE -> "Đọc mẫu một câu ngắn, nghỉ ở dấu câu. Mời con đọc lại rồi thử một câu mới.";
            case STORY -> "Cùng đọc một đoạn ngắn. Mời con tìm chi tiết trả lời câu hỏi rồi chỉ vào câu chứa chi tiết đó.";
        };
        String reason = "Trong 7 ngày qua, phần “" + topic + "” có " + counts.help()
            + " lượt cần hỗ trợ và " + counts.no() + " lượt chưa làm được.";
        return new Advice(group.type(), topic, message, reason, "Mô hình Bayes cục bộ",
            total.yes(), total.help(), total.no(), group.examples());
    }

    @PostMapping("/ai/practice-drafts")
    @ResponseStatus(HttpStatus.CREATED)
    PracticeLessonService.View generate(@PathVariable String id, @Valid @RequestBody Draft draft, Principal user) {
        access.checkWrite(id, user.getName());
        var examples = summaries.summary(id, user.getName(), "WEEK", "1").errors().stream()
            .filter(group -> group.type() == draft.topic()).flatMap(group -> group.examples().stream()).toList();
        return lessons.generate(id, user.getName(), draft, examples);
    }

    @GetMapping("/practice-lessons/{lessonId}/hints")
    Hints hints(@PathVariable String id, @PathVariable String lessonId, Principal user) {
        var lesson = lessons.detail(id, user.getName(), lessonId, false);
        return new Hints(lesson.id(), lesson.questions().stream()
            .map(q -> new QuestionHints(q.id(), q.version(), q.hints())).toList());
    }
}

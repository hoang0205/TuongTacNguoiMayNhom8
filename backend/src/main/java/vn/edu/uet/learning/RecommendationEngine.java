package vn.edu.uet.learning;

import java.time.*;
import java.util.*;
import org.springframework.stereotype.Component;

@Component
class RecommendationEngine {
    record Metric(String skill, String skillLabel, String level, String mode, int validAnswers, int correctAnswers, double accuracy) {}
    record Suggestion(String type, String lessonId, String title, String childMessage, String reason, boolean needsAdultConfirmation) {}

    List<Metric> metrics(List<Answer> answers, Instant now) {
        // Select the FIRST response across all time BEFORE applying eligibility/window.
        // A later retry must never overwrite an assisted or incorrect first response.
        Map<String, Answer> first = new LinkedHashMap<>();
        answers.stream().sorted(Comparator.comparing((Answer a) -> a.createdAt)
                .thenComparing(a -> a.id == null ? 0L : a.id))
            .forEach(a -> first.putIfAbsent(a.questionId + ":" + a.version, a));
        Map<String, List<Answer>> groups = new TreeMap<>();
        first.values().stream().filter(a -> !a.createdAt.isBefore(now.minus(Duration.ofDays(14))))
            .filter(a -> "NONE".equals(a.assistance))
            .forEach(a -> groups.computeIfAbsent(a.skill + ":" + a.level + ":" + a.mode, k -> new ArrayList<>()).add(a));
        return groups.values().stream().map(group -> {
            var a = group.get(0);
            int correct = (int) group.stream().filter(x -> x.correct).count();
            return new Metric(a.skill, label(a.skill), a.level, a.mode, group.size(), correct, (double) correct / group.size());
        }).toList();
    }

    Suggestion suggest(List<Metric> metrics, Catalog catalog) { return suggest(metrics, catalog, null, null); }
    // goalSkill/goalLevel come from the profile settings (F05). They only choose the starting lesson while
    // data is insufficient; once results exist the rules below decide, as the explanation says.
    Suggestion suggest(List<Metric> metrics, Catalog catalog, String goalSkill, String goalLevel) {
        var active = catalog.activeLessons();
        if (active.isEmpty()) {
            return new Suggestion("INSUFFICIENT_DATA", "", "Chưa có bài đọc", "Chưa có bài để luyện.",
                "Danh mục hiện chưa có bài đang mở.", false);
        }
        var targets = new HashMap<String, Catalog.Lesson>();
        for (var lesson : active) targets.putIfAbsent(lesson.skill() + ":" + lesson.level(), lesson);
        var low = metrics.stream().filter(m -> m.validAnswers >= 3 && m.accuracy < .6)
            .filter(m -> targets.containsKey(m.skill + ":" + m.level)).findFirst();
        if (low.isPresent()) {
            Metric m = low.get();
            return build("REINFORCE", m, false, "Mình cùng luyện thêm nhé!", targets.get(m.skill + ":" + m.level));
        }
        var high = metrics.stream().filter(m -> m.level.equals("BASIC") && m.validAnswers >= 5 && m.accuracy >= .8)
            .filter(m -> targets.containsKey(m.skill + ":EXTENDED")).findFirst();
        if (high.isPresent()) {
            Metric m = high.get();
            return build("ADVANCE", m, true, "Em có muốn thử bài mới không?", targets.get(m.skill + ":EXTENDED"));
        }
        var practice = metrics.stream().filter(m -> m.validAnswers >= 3)
            .filter(m -> targets.containsKey(m.skill + ":" + m.level)).findFirst();
        if (practice.isPresent()) {
            Metric m = practice.get();
            return build("PRACTICE", m, false, "Mình tiếp tục luyện tập nhé!", targets.get(m.skill + ":" + m.level));
        }
        String noData = metrics.stream().anyMatch(m -> m.validAnswers >= 3)
            ? "Chưa có bài đang mở phù hợp với kết quả gần đây."
            : "Chưa có nhóm kỹ năng, mức bài và chế độ nào đủ 3 câu hợp lệ trong 14 ngày.";
        var goalLesson = active.stream()
            .filter(l -> (goalSkill == null || l.skill().equals(goalSkill)) && (goalLevel == null || l.level().equals(goalLevel)))
            .findFirst();
        if ((goalSkill != null || goalLevel != null) && goalLesson.isPresent()) {
            var l = goalLesson.get();
            return new Suggestion("INSUFFICIENT_DATA", l.id(), l.title(), "Mình bắt đầu với mục tiêu người lớn đã chọn nhé!",
                noData + " Bài đầu tiên theo mục tiêu người lớn chọn: " + label(l.skill()) + " • " + (l.level().equals("BASIC") ? "Cơ bản" : "Mở rộng") + ".", false);
        }
        var lesson = active.get(0);
        return new Suggestion("INSUFFICIENT_DATA", lesson.id(), lesson.title(), "Em cùng người lớn chọn một bài nhé!",
            noData + " Hãy chọn lộ trình cùng người lớn.", false);
    }
    private Suggestion build(String type, Metric m, boolean confirm, String message, Catalog.Lesson lesson) {
        String reason = "%s • %s • %s: %d/%d câu đầu hợp lệ đúng trong 14 ngày (%.0f%%).".formatted(
            m.skillLabel, m.level.equals("BASIC") ? "Cơ bản" : "Mở rộng", m.mode.equals("TEXT") ? "Đọc văn bản" : "Nghe kèm văn bản",
            m.correctAnswers, m.validAnswers, m.accuracy * 100);
        if (confirm) reason += " Chỉ thử mức mở rộng khi trẻ muốn tiếp tục và người lớn xác nhận.";
        return new Suggestion(type, lesson.id(), lesson.title(), message, reason, confirm);
    }
    static String label(String skill) {
        return switch (skill) { case "DETAIL" -> "Tìm thông tin"; case "SEQUENCE" -> "Nhận biết trình tự"; default -> "Xác định ý chính"; };
    }
}

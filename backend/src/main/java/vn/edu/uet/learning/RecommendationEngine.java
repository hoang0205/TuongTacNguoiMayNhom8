package vn.edu.uet.learning;

import java.util.*;
import org.springframework.stereotype.Component;

@Component
class RecommendationEngine {
    record Metric(String skill, String skillLabel, String level, String mode, int validAnswers, int correctAnswers, double accuracy) {}
    record Suggestion(String type, String lessonId, String title, String childMessage, String reason, boolean needsAdultConfirmation) {}

    Suggestion suggest(List<Metric> metrics, Catalog catalog) { return suggest(metrics, catalog, null, null); }
    // goalSkill/goalLevel come from the profile settings (F05). They only choose the starting lesson while
    // data is insufficient; once results exist the rules below decide, as the explanation says.
    Suggestion suggest(List<Metric> metrics, Catalog catalog, String goalSkill, String goalLevel) {
        // Demo policy: prioritize a basic-level skill needing reinforcement; otherwise
        // suggest a possible advance, then current practice. Metrics remain separated by mode.
        var low = metrics.stream().filter(m -> m.validAnswers >= 3 && m.accuracy < .6).findFirst();
        if (low.isPresent()) return build("REINFORCE", low.get(), low.get().level, false, "Mình cùng luyện thêm nhé!", catalog);
        var high = metrics.stream().filter(m -> m.level.equals("BASIC") && m.validAnswers >= 5 && m.accuracy >= .8).findFirst();
        if (high.isPresent()) return build("ADVANCE", high.get(), "EXTENDED", true, "Em có muốn thử bài mới không?", catalog);
        var practice = metrics.stream().filter(m -> m.validAnswers >= 3).findFirst();
        if (practice.isPresent()) return build("PRACTICE", practice.get(), practice.get().level, false, "Mình tiếp tục luyện tập nhé!", catalog);
        String noData = "Chưa có nhóm kỹ năng, mức bài và chế độ nào đủ 3 câu hợp lệ trong 14 ngày.";
        var goalLesson = catalog.lessons.stream()
            .filter(l -> (goalSkill == null || l.skill().equals(goalSkill)) && (goalLevel == null || l.level().equals(goalLevel)))
            .findFirst();
        if ((goalSkill != null || goalLevel != null) && goalLesson.isPresent()) {
            var l = goalLesson.get();
            return new Suggestion("INSUFFICIENT_DATA", l.id(), l.title(), "Mình bắt đầu với mục tiêu người lớn đã chọn nhé!",
                noData + " Bài đầu tiên theo mục tiêu người lớn chọn: " + label(l.skill()) + " • " + (l.level().equals("BASIC") ? "Cơ bản" : "Mở rộng") + ".", false);
        }
        var lesson = catalog.lessons.get(0);
        return new Suggestion("INSUFFICIENT_DATA", lesson.id(), lesson.title(), "Em cùng người lớn chọn một bài nhé!",
            noData + " Hãy chọn lộ trình cùng người lớn.", false);
    }
    private Suggestion build(String type, Metric m, String target, boolean confirm, String message, Catalog catalog) {
        var lesson = catalog.lessons.stream().filter(l -> l.skill().equals(m.skill) && l.level().equals(target)).findFirst().orElseThrow();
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

package vn.edu.uet.learning;

import static org.junit.jupiter.api.Assertions.*;
import static vn.edu.uet.learning.PathResult.ErrorType.*;
import static vn.edu.uet.learning.PathSummaryService.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/** Fixed engineering probes, not responses from learners or expert ratings. */
@EnabledIfSystemProperty(named = "may.evaluate", matches = "true")
class CoachEvaluationTest {
    private static final Path OUT = Path.of("target/ai-evaluation");
    private static final PathResult.ErrorType[] TOPICS = {TONE, ONSET, RHYME, SENTENCE, STORY};

    @Test void chapterWords() throws Exception {
        var units = new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(Path.of("../android/app/src/main/assets/path/demo.json").toFile()).get("units");
        var rows = new ArrayList<>(List.of("unit,word,story,with_cue,without_cue"));
        assertFalse(AdviceRanker.rimes("hộp khăn").contains("op"));
        for (var unit : units) {
            var rime = unit.get("rhyme").asText();
            for (var entry : unit.at("/grid/real")) {
                String word = entry.asText();
                var request = UUID.nameUUIDFromBytes(("rime-"+word).getBytes(StandardCharsets.UTF_8));
                var lesson = PracticeComposer.compose(request, RHYME, 3, List.of("sai → "+word));
                var control = PracticeComposer.compose(request, RHYME, 3, List.of());
                rows.add(rime+","+word+","+lesson.title()+","+AdviceRanker.rimes(lesson.passage()).contains(rime)
                        +","+AdviceRanker.rimes(control.passage()).contains(rime));
            }
        }
        Files.createDirectories(OUT);
        Files.write(OUT.resolve("rimes.csv"), rows);
    }

    @Test void weeklyCases() throws Exception {
        var rows = new ArrayList<>(List.of("case,yes,help,no,focus_help,focus_no,other_help,other_no,expected,chosen,correct_counts"));
        for (int i = 0; i < 30; i++) {
            var focus = TOPICS[i%5];
            var other = TOPICS[(i+1)%5];
            // Empty, all independent, missing error tags, HELP only, NO only, mixed priorities.
            int group = i/5;
            int yes = group == 0 ? 0 : i%5+1;
            int help = group == 3 ? i%5+1 : 0;
            int no = group == 4 ? i%5+1 : group == 5 ? 3 : 0;
            int untyped = group == 2 ? i%5+1 : 0;
            int second = group == 5 ? 4 : 0;
            List<ErrorSummary> errors = new ArrayList<>();
            if (second > 0) errors.add(new ErrorSummary(other, second, List.of(), new ErrorObservations(second,0)));
            if (help+no>0) errors.add(new ErrorSummary(focus, help+no, List.of(), new ErrorObservations(help,no)));
            var total = new Total(yes, help+second+untyped, no);
            var advice = AiCoachController.advise(new Summary("WEEK", total, List.of(), errors, List.of()));
            String expected = group < 3 ? "null" : focus.name();
            boolean correct = total.yes()==advice.yes() && total.help()==advice.help() && total.no()==advice.no()
                    && (group < 3 || (advice.reason().contains(help+" lượt cần hỗ trợ")
                    && advice.reason().contains(no+" lượt chưa làm được")));
            rows.add(String.join(",", "P"+(i+1), ""+yes, ""+total.help(), ""+no, ""+help, ""+no, ""+second,
                    "0", expected, String.valueOf(advice.topic()), ""+correct));
            assertEquals(expected, String.valueOf(advice.topic()));
            assertTrue(correct);
        }
        Files.createDirectories(OUT);
        Files.write(OUT.resolve("advice.csv"), rows);
    }

    @Test void independentDraftAndHintChecks() throws Exception {
        // One intended story for each literal cue, short fragment or related-word probe.
        String[][] cues = {
            {"ổi","tai thỏ","táo","cá đỏ","quả","ao cá"},
            {"lá vàng","sách mới","chim","rau dền","lá non","lớp"},
            {"ngan","diều","hoa hồng","khăn len","len","đan"},
            {"chanh","truyện tranh","bóng","bát","lá xanh","thư viện"},
            {"thiệp","ô","mũ","mèo","tặng bà","trời mưa"}
        };
        String[][] titles = {
            {"Giỏ quả","Bé vẽ","Bữa sáng","Chú cá nhỏ","Giỏ quả","Chú cá nhỏ"},
            {"Lá non","Sân trường","Trời trong","Vườn rau","Lá non","Sân trường"},
            {"Đàn ngan","Cánh diều","Bông hồng","Chiếc khăn len","Chiếc khăn len","Chiếc khăn len"},
            {"Chăm cây","Giờ đọc","Giờ chơi","Mâm cơm","Chăm cây","Giờ đọc"},
            {"Quà tặng bà","Ngày mưa","Tìm chủ","Chú mèo đói","Quà tặng bà","Ngày mưa"}
        };
        var rows = new ArrayList<>(List.of("case,topic,cue,expected,actual,without_cue,match,control_match,structure_ok"));
        var hints = new ArrayList<>(List.of("case,question,distinct_levels,option_leaked,target_sentence,points_to_target"));
        var review = new ArrayList<String>();
        var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        for (int i = 0; i < 30; i++) {
            int t = i/6, j = i%6;
            String id = "D"+(i+1), cue = cues[t][j], expected = titles[t][j];
            var request = UUID.nameUUIDFromBytes(("may-eval-"+i).getBytes(StandardCharsets.UTF_8));
            var lesson = PracticeComposer.compose(request, TOPICS[t], 3, List.of(cue));
            var control = PracticeComposer.compose(request, TOPICS[t], 3, List.of());
            boolean shape = lesson.status().equals("DRAFT") && lesson.questions().size()==3 &&
                    lesson.passage().length()<=600 && lesson.title().length()<=60;
            var audit = new ArrayList<Object>();
            int number = 0;
            for (var q : lesson.questions()) {
                number++;
                var options = q.options();
                String answer = options.get(q.correctIndex());
                shape &= options.size()==3 && new HashSet<>(options).size()==3 && lesson.passage().contains(answer);
                var levels = PracticeComposer.hints(lesson.passage(), q.prompt(), options, q.correctIndex());
                boolean leaked = levels.stream().anyMatch(h -> options.stream().anyMatch(o ->
                        Collections.indexOfSubList(AdviceRanker.tokens(h), AdviceRanker.tokens(o))>=0));
                // Every generated scene introduces the location first and the action second.
                int target = q.prompt().endsWith("ở đâu?") ? 1 : 2;
                boolean points = levels.size()==3 && levels.get(2).contains("câu thứ "+target+" ");
                int distinct = new HashSet<>(levels).size();
                hints.add(id+","+number+","+distinct+","+leaked+","+target+","+points);
                audit.add(Map.of("question",q,"hints",levels));
                assertFalse(leaked);
                assertEquals(3,distinct);
            }
            rows.add(String.join(",", id, TOPICS[t].name(), cue, expected, lesson.title(), control.title(),
                    ""+lesson.title().equals(expected), ""+control.title().equals(expected), ""+shape));
            review.add(mapper.writeValueAsString(new TreeMap<>(Map.of("id",id,"passage",lesson.passage(),"items",audit))));
            assertTrue(shape);
        }
        Files.createDirectories(OUT);
        Files.write(OUT.resolve("drafts.csv"),rows);
        Files.write(OUT.resolve("hints.csv"),hints);
        Files.write(OUT.resolve("review.jsonl"), review);
    }
}

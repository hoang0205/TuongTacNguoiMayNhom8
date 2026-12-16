package vn.edu.uet.learning;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import static org.junit.jupiter.api.Assertions.*;

/** Reproducible, offline pairwise logistic regression. No personal data. */
class EvidenceRankerTest {
    record Example(String story, String id, String query, List<String> sentences, int gold) {
        double[] vector(int index) {
            return AdviceRanker.features(query, sentences.get(index), sentences);
        }
    }

    static double[] train(List<Example> examples) {
        // Prefer the annotated evidence sentence to every other sentence in the same story.
        List<double[]> differences = new ArrayList<>();
        for (var e : examples) {
            for (int i = 0; i < e.sentences.size(); i++) {
                if (i == e.gold) continue;
                double[] d = e.vector(e.gold), other = e.vector(i);
                for (int k = 0; k < d.length; k++) d[k] -= other[k];
                differences.add(d);
            }
        }
        double[] w = new double[6];
        for (int epoch = 0; epoch < 500; epoch++) {
            double[] gradient = new double[w.length];
            for (double[] d : differences) {
                double prob = 1.0 / (1.0 + Math.exp(AdviceRanker.dot(w, d)));
                for (int k = 0; k < w.length; k++) gradient[k] += prob * d[k];
            }
            for (int k = 0; k < w.length; k++)
                w[k] += 0.2 * (gradient[k] / differences.size() - 0.03 * w[k]);
        }
        return w;
    }

    @Test void ranksByEvidenceAndPreservesVietnamese() {
        assertTrue(AdviceRanker.score(0, 3) > AdviceRanker.score(3, 0));
        assertEquals(0, AdviceRanker.score(0, 0));
        assertEquals(1, AdviceRanker.select("Mẹ hái gì?", List.of("Trời mưa.", "Mẹ hái hoa."), 0));
        assertEquals(1, AdviceRanker.select("Vần khăn len", List.of("Cánh diều", "Chiếc khăn len"), 99));
        assertEquals(AdviceRanker.tokens("thứ"), AdviceRanker.tokens("THU\u031b\u0301"));
    }

    @Test @EnabledIfSystemProperty(named = "may.evaluate", matches = "true")
    void newPromptsOnOtherPassages() throws Exception {
        // Frozen probes on eight other passages. Do not use these for fitting.
        record Probe(String id, int sentence, String prompt) {}
        List<Probe> probes = List.of(
                new Probe("sequence-basic-1",1,"Hà làm gì ngay khi ngủ dậy?"),
                new Probe("sequence-basic-1",3,"Hà đeo gì để đến trường?"),
                new Probe("sequence-basic-2",2,"Minh đặt hạt gì vào đất?"),
                new Probe("sequence-basic-2",3,"Minh làm gì ở bước cuối?"),
                new Probe("sequence-extended-1",2,"Vy viết lời chúc ở đâu?"),
                new Probe("sequence-extended-1",3,"Khi nào Vy cho thiệp vào phong bì?"),
                new Probe("sequence-extended-2",1,"Đức tra tên sách ở đâu?"),
                new Probe("sequence-extended-2",2,"Ai ghi nhận sách Đức mượn?"),
                new Probe("main_idea-basic-1",2,"Ai xếp ghế trong lớp?"),
                new Probe("main_idea-basic-1",3,"Lớp học trông ra sao khi các bạn đã dọn xong?"),
                new Probe("main_idea-basic-2",1,"Hoa thay gì mỗi ngày cho mèo?"),
                new Probe("main_idea-basic-2",3,"Vì sao Hoa đóng cổng?"),
                new Probe("main_idea-extended-1",1,"Các bạn lớp 3A mang gì theo?"),
                new Probe("main_idea-extended-1",3,"Cuối tuần số chai nhựa trong thùng thay đổi thế nào?"),
                new Probe("main_idea-extended-2",2,"Bố dùng vật gì để bắc cầu?"),
                new Probe("main_idea-extended-2",3,"Ai nhắc mọi người đi chậm?")
        );
        var stories = new HashMap<String,List<String>>();
        var lessons = new ObjectMapper().readTree(Path.of("src/main/resources/lessons.json").toFile());
        for (var lesson : lessons)
            stories.put(lesson.get("id").asText(), List.of(lesson.get("content").asText().split("[.?!]+")));
        var rows = new ArrayList<>(List.of("story,question,gold_sentence,word_overlap,model_sentence"));
        for (var p : probes) {
            var sentences = stories.get(p.id);
            int model = AdviceRanker.select(p.prompt, sentences, 0L);
            double best = -1;
            int baseline = -1;
            for (int i = 0; i < sentences.size(); i++) {
                double overlap = AdviceRanker.features(p.prompt, sentences.get(i), sentences)[0];
                if (overlap > best) { best = overlap; baseline = i; }
            }
            rows.add(p.id+","+p.prompt+","+p.sentence+","+(baseline+1)+","+(model+1));
        }
        var out = Files.createDirectories(Path.of("target/ai-evaluation"));
        Files.write(out.resolve("transfer.csv"), rows);
    }

    @Test @EnabledIfSystemProperty(named = "may.evaluate", matches = "true")
    void leaveOneStoryOut() throws Exception {
        var stories = new ObjectMapper().readTree(Path.of("../android/app/src/main/assets/path/demo.json").toFile()).get("stories");
        List<Example> data = new ArrayList<>();
        for (var story : stories) {
            List<String> sentences = new ArrayList<>();
            story.get("sentences").forEach(s -> sentences.add(s.asText()));
            for (String group : List.of("listenQuestions", "readQuestions")) {
                for (var q : story.get(group)) {
                    assertTrue(q.has("evidence"));
                    data.add(new Example(story.get("id").asText(), q.get("id").asText(),
                            q.get("prompt").asText(), sentences, q.get("evidence").asInt()));
                }
            }
        }
        var report = new ArrayList<>(List.of("story,question,gold_sentence,word_overlap,model_sentence"));
        for (var story : stories) {
            String id = story.get("id").asText();
            var weights = train(data.stream().filter(e -> !id.equals(e.story)).toList());
            for (var e : data) {
                if (!id.equals(e.story)) continue;
                double best = Double.NEGATIVE_INFINITY, overlap = -1;
                int model = -1, simple = -1;
                for (int i = 0; i < e.sentences.size(); i++) {
                    var f = e.vector(i);
                    double score = AdviceRanker.dot(weights, f);
                    if (score > best) { best = score; model = i; }
                    if (f[0] > overlap) { overlap = f[0]; simple = i; }
                }
                report.add(id+","+e.id+","+(e.gold+1)+","+(simple+1)+","+(model+1));
            }
        }
        var out = Files.createDirectories(Path.of("target/ai-evaluation"));
        Files.write(out.resolve("evidence.csv"), report);
        String model = Arrays.stream(train(data)).mapToObj(v -> String.format(Locale.ROOT, "%.12f", v))
                .collect(Collectors.joining(","));
        Files.writeString(out.resolve("may-ranker-v1.csv"), model+"\n");
        assertEquals(data.size()+1, report.size());
    }
}

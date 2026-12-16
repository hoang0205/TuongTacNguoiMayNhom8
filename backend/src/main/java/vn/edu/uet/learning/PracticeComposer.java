package vn.edu.uet.learning;

import static vn.edu.uet.learning.PathResult.ErrorType;
import static vn.edu.uet.learning.PracticeLessonService.QuestionInput;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Controlled Vietnamese composition. Examples are retrieval signals only, never
 * interpolated into the child's text. Answers come from the same slots as the story.
 */
final class PracticeComposer {
    private PracticeComposer() {}

    static String label(ErrorType topic) {
        return switch (topic) {
            case TONE -> "Dấu thanh";
            case ONSET -> "Âm đầu";
            case RHYME -> "Vần";
            case SENTENCE -> "Đọc câu";
            case STORY -> "Đọc hiểu";
        };
    }

    private record Scene(String title, String place, String action, String item, String alternative1, String alternative2, String ending) {
        String candidate() { return title + " " + place + " " + action + " " + item + " " + ending; }
    }

    private static final Map<ErrorType, List<Scene>> BANK = Map.of(
        ErrorType.TONE, List.of(
            new Scene("Giỏ quả", "ngoài vườn", "hái", "quả ổi", "quả cam", "quả xoài", "Bà rửa ổi rồi bổ từng miếng nhỏ."),
            new Scene("Bé vẽ", "trong lớp", "vẽ", "chú thỏ", "chú gà", "chú vịt", "Hai tai thỏ dài, cái đuôi nhỏ xíu."),
            new Scene("Bữa sáng", "trong bếp", "rửa", "quả táo", "quả lê", "quả đào", "Mẹ xếp táo vào đĩa để cả nhà cùng ăn."),
            new Scene("Chú cá nhỏ", "bên hồ", "ngắm", "cá đỏ", "cá đen", "cá vàng", "Cá quẫy đuôi rồi lặn xuống nước.")
        ),
        ErrorType.ONSET, List.of(
            new Scene("Lá non", "ngoài sân", "nhặt", "lá vàng", "lá xanh", "lá nâu", "Làn gió nhẹ làm rung những chiếc lá non."),
            new Scene("Sân trường", "trước lớp", "xếp", "sách mới", "bút màu", "vở ô li", "Sách được đặt ngay ngắn trên kệ."),
            new Scene("Trời trong", "trên đồi", "chụp ảnh", "chú chim", "chú sóc", "chú bướm", "Chim chuyền từ cành tre sang cây trúc."),
            new Scene("Vườn rau", "sau nhà", "tưới", "rau dền", "rau cải", "rau muống", "Dưới nắng, từng giọt nước rơi rất khẽ.")
        ),
        ErrorType.RHYME, List.of(
            new Scene("Đàn ngan", "bên ao", "cho ăn", "đàn ngan", "đàn gà", "đàn vịt", "Đàn ngan con lon ton theo mẹ ra hàng rào."),
            new Scene("Bãi cát", "bên bờ biển", "xây", "lâu đài cát", "ngôi nhà gỗ", "tháp đá", "Gió mát thổi qua bãi cát vàng."),
            new Scene("Làng xóm", "ở đầu xóm", "trồng", "khóm hoa", "cây cam", "cây ổi", "Cả xóm cùng chăm cho khóm hoa mau lớn."),
            new Scene("Góp sách", "trong lớp", "góp", "sách tranh", "sổ tay", "bút chì", "Cả lớp họp bàn cách góp sách cho thư viện."),
            new Scene("Cánh diều", "trên đê", "thả", "diều xanh", "diều vàng", "diều tím", "Gió chiều nâng cánh diều lên cao."),
            new Scene("Bông hồng", "ngoài vườn", "trồng", "hoa hồng", "hoa cúc", "hoa mai", "Ông vun đất quanh gốc hồng."),
            new Scene("Chiếc khăn len", "trong phòng", "gấp", "khăn len", "áo len", "mũ len", "Bên cửa sổ, mẹ đan thêm một chiếc khăn màu đen.")
        ),
        ErrorType.SENTENCE, List.of(
            new Scene("Chăm cây", "sau nhà", "tưới", "cây chanh", "cây cam", "cây bưởi", "Đất ẩm dần. Mấy chiếc lá xanh rung rinh."),
            new Scene("Giờ đọc", "trong thư viện", "đọc", "truyện tranh", "sách thơ", "báo thiếu nhi", "Tranh có nhiều màu. Cả nhóm cùng xem."),
            new Scene("Giờ chơi", "ngoài sân", "đá", "quả bóng", "quả cầu", "lon rỗng", "Bóng lăn đi. Các bạn vỗ tay."),
            new Scene("Mâm cơm", "trong bếp", "xếp", "bát nhỏ", "đĩa lớn", "đũa tre", "Bố bưng canh ra. Cả nhà ngồi vào bàn.")
        ),
        ErrorType.STORY, List.of(
            new Scene("Quà tặng bà", "trong lớp", "làm", "tấm thiệp", "bông hoa", "chiếc vòng", "Tan học, bạn mang thiệp về tặng bà. Bà mỉm cười."),
            new Scene("Ngày mưa", "trước cổng trường", "mở", "chiếc ô", "túi xách", "hộp bút", "Một bạn đứng đợi dưới mái hiên. Hai bạn cùng che ô về nhà."),
            new Scene("Tìm chủ", "ở sân chơi", "nhặt được", "chiếc mũ", "chiếc ví", "chiếc khăn", "Bạn đưa mũ cho cô giáo. Cô tìm được người làm rơi mũ."),
            new Scene("Chú mèo đói", "bên hiên", "đặt xuống", "bát cơm", "bát sữa", "đĩa cá", "Chú mèo chạy tới ăn. Ăn xong, mèo cuộn tròn ngủ.")
        )
    );
    private static final List<String> NAMES = List.of("Lan", "Minh", "Nam", "Hà", "An", "Mai");
    private static final List<String> TIMES = List.of("Sáng nay", "Sáng thứ hai", "Sáng hôm qua");
    private static final List<String> PLACES = List.of("ngoài công viên", "bên giếng", "ở nhà sách", "trên bãi biển");

    static PracticeLessonService.Input compose(UUID requestId, ErrorType topic, int questionCount, List<String> examples) {
        if (questionCount < 1 || questionCount > 3) throw new IllegalArgumentException("questionCount");
        long seed = requestId.getLeastSignificantBits() ^ requestId.getMostSignificantBits();
        Random random = new Random(seed);
        List<Scene> scenes = BANK.get(topic);
        String query = label(topic) + " " + String.join(" ", examples.stream()
                .map(s -> s.substring(s.lastIndexOf('→') + 1).strip()).toList());
        int index = AdviceRanker.select(query, scenes.stream().map(Scene::candidate).toList(), seed == 0 ? 1 : seed);
        Scene scene = scenes.get(index);
        String name = pick(NAMES, random);
        String start = pick(TIMES, random) + ", " + name + " có mặt " + scene.place() + ".";
        String action = scene.action().equals("cho ăn") ? "cho " + scene.item() + " ăn"
                : scene.action() + " " + scene.item();
        String passage = start + " " + name + " " + action + ". " + scene.ending();
        String what = scene.action().equals("cho ăn") ? name + " cho con gì ăn?"
                : name + " " + scene.action() + (scene.item().equals("chú chim") || scene.item().equals("cá đỏ")
                    ? " con gì?" : " gì?");
        List<QuestionInput> questions = new ArrayList<>();
        questions.add(question(what, scene.item(), List.of(scene.alternative1(), scene.alternative2()), random));
        questions.add(question("Ai " + action + "?", name, NAMES, random));
        questions.add(question(name + " có mặt ở đâu?", scene.place(), PLACES, random));
        Collections.shuffle(questions, random);
        return new PracticeLessonService.Input(requestId, scene.title(), passage, null, null, null,
            List.copyOf(questions.subList(0, questionCount)), "DRAFT", label(topic));
    }

    private static String pick(List<String> words, Random random) {
        return words.get(random.nextInt(words.size()));
    }

    private static QuestionInput question(String prompt, String answer, List<String> distractors, Random random) {
        List<String> choices = new ArrayList<>(distractors);
        choices.remove(answer);
        Collections.shuffle(choices, random);
        List<String> options = new ArrayList<>(choices.subList(0, 2));
        int key = random.nextInt(3);
        options.add(key, answer);
        return new QuestionInput(prompt, options, key);
    }

    private static final Pattern SENTENCES = Pattern.compile("[.?!…\\n]+");
    private static final Pattern SPACE = Pattern.compile("[^\\p{L}\\p{N}]+");

    private static String words(String s) {
        return " " + SPACE.matcher(Normalizer.normalize(s, Normalizer.Form.NFC).toLowerCase(Locale.ROOT)).replaceAll(" ").strip() + " ";
    }

    // Locate evidence, but never send the evidence sentence, solution or answer index as a hint.
    static List<String> hints(String passage, String prompt, List<String> options, int correctIndex) {
        String query = words(prompt);
        List<String> sentences = SENTENCES.splitAsStream(passage).map(String::strip).filter(s -> !s.isEmpty()).toList();
        List<String> matches = sentences.stream().filter(s -> words(s).contains(words(options.get(correctIndex)))).toList();
        String guide = query.contains(" ai ") ? "Con tìm tên một người trong bài nhé."
            : query.contains(" con gì ") ? "Con tìm tên con vật trong bài nhé."
            : query.contains(" ở đâu ") ? "Con tìm nơi diễn ra sự việc nhé."
            : query.contains(" khi nào ") ? "Con tìm lúc sự việc diễn ra nhé."
            : query.contains(" vì sao ") || query.contains(" tại sao ") ? "Con tìm lí do của sự việc nhé."
            : query.contains(" gì ") ? "Con tìm tên một sự vật trong bài nhé."
            : "Con thử tìm chi tiết mà câu hỏi nhắc tới nhé.";
        String action = query.contains(" ai ") ? "Tìm từ chỉ việc làm trong câu hỏi. Người nào làm việc đó?"
            : query.contains(" ở đâu ") ? "Tìm nhân vật trong câu hỏi rồi xem bạn ấy đang ở chỗ nào."
            : query.contains(" con gì ") ? "Tìm câu kể việc bạn làm. Con vật nào xuất hiện trong câu ấy?"
            : query.contains(" gì ") ? "Đọc chậm phần ngay sau từ chỉ việc làm của bạn."
            : "Tìm một từ có trong cả câu hỏi và bài đọc.";
        String evidence = "Đọc lại từng câu rồi thử đối chiếu với mỗi lựa chọn.";
        if (!matches.isEmpty()) {
            int rank = AdviceRanker.select(prompt, matches, 0L);
            int number = sentences.indexOf(matches.get(rank)) + 1;
            evidence = "Đọc lại câu thứ " + number + " trong bài. Con thử chọn ý phù hợp nhé.";
        }
        List<String> safe = new ArrayList<>();
        for (String hint : List.of(guide, action, evidence, "Con thử đọc lại câu hỏi nhé.",
                "Hãy so sánh từng lựa chọn với bài đọc.", "Con có thể nhờ người lớn đọc cùng.",
                "Mình tìm từ khóa trước.", "Hãy tự kể lại bằng lời của mình.", "Thử loại ý chưa khớp.")) {
            if (options.stream().noneMatch(option -> words(hint).contains(words(option)))) safe.add(hint);
            if (safe.size() == 3) break;
        }
        return List.copyOf(safe);
    }
}

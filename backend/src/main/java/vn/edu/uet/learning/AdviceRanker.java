package vn.edu.uet.learning;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;

/** Offline models. No learner records or credentials are needed at startup. */
final class AdviceRanker {
    private AdviceRanker() {}

    // Among observed difficulties only, estimate P(NO | HELP or NO) with a
    // Beta(1,1) prior. Each difficulty counts once, unresolved ones up to twice.
    // This score is a triage priority, never a mastery or accuracy percentage.
    static double score(long help, long no) {
        if (help < 0 || no < 0) throw new IllegalArgumentException("Negative observations");
        double count = (double) help + no;
        return count * (1 + (no + 1.0) / (count + 2));
    }

    private static final Pattern SEPARATOR = Pattern.compile("[^\\p{L}\\p{M}\\p{N}]+");
    private static final Set<String> COMMON = Set.of("gì","nào","có","là","được","những","một","của","ai","mấy","ở","thế","điều","làm","để","khi","bao","nhiêu");
    static List<String> tokens(String text) {
        return Arrays.stream(SEPARATOR.split(Normalizer.normalize(text, Normalizer.Form.NFC).toLowerCase(Locale.ROOT)))
                .filter(s -> !s.isBlank()).toList();
    }

    // Shared feature definition for pairwise training and inference.
    static double[] features(String query, String candidate, List<String> corpus) {
        var q = tokens(query);
        var c = tokens(candidate);
        var shared = new HashSet<>(q);
        shared.retainAll(c);
        double content = 0, rare = 0, pairs = 0;
        for (String word : shared) {
            if (!COMMON.contains(word)) content++;
            long df = corpus.stream().filter(s -> tokens(s).contains(word)).count();
            rare += Math.log((corpus.size() + 1.0) / (df + 1.0));
        }
        for (int i = 1; i < q.size(); i++) {
            if (Collections.indexOfSubList(c, q.subList(i-1, i+1)) >= 0) pairs++;
        }
        return new double[]{shared.size(), content, rare, pairs,
                content / Math.sqrt(Math.max(1, c.size())), Math.log1p(c.size())};
    }

    private static final double[] WEIGHTS = loadWeights();
    private static double[] loadWeights() {
        try (var in = AdviceRanker.class.getResourceAsStream("/may-ranker-v1.csv")) {
            if (in == null) throw new IllegalStateException("Missing May ranker weights");
            var weights = Arrays.stream(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)
                    .trim().split(",")).mapToDouble(Double::parseDouble).toArray();
            if (weights.length != 6 || Arrays.stream(weights).anyMatch(v -> !Double.isFinite(v)))
                throw new IllegalStateException("Invalid May ranker weights");
            return weights;
        } catch (java.io.IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    static double dot(double[] w, double[] features) {
        double value = 0;
        for (int i = 0; i < w.length; i++) value += w[i] * features[i];
        return value;
    }

    // The four first-chapter rimes. Strip tone marks only: ô/ơ and ă/â
    // must remain distinct from o and a (hộp is not an example of op).
    private static final Pattern TONES = Pattern.compile("[\u0300\u0301\u0303\u0309\u0323]");
    private static final Pattern CHAPTER = Pattern.compile("^(?:b|c|ch|d|đ|g|gh|gi|h|k|kh|l|m|n|ng|ngh|nh|ph|q|r|s|t|th|tr|v|x)?(an|at|om|op)$");

    static Set<String> rimes(String text) {
        String untoned = TONES.matcher(Normalizer.normalize(text, Normalizer.Form.NFD)).replaceAll("");
        var result = new HashSet<String>();
        for (String word : tokens(untoned)) {
            var match = CHAPTER.matcher(word);
            if (match.matches()) result.add(match.group(1));
        }
        return result;
    }

    static int select(String query, List<String> candidates, long seed) {
        if (candidates.isEmpty()) throw new IllegalArgumentException("No candidates");
        // Drafts use a request seed for ties. For sentences, preserve reading order.
        int best = 0;
        double high = Double.NEGATIVE_INFINITY;
        var rng = new Random(seed);
        var focus = seed == 0 ? query : query.replaceFirst("^(Dấu thanh|Âm đầu|Vần|Đọc câu|Đọc hiểu)\\s*", "");
        var requested = query.startsWith("Vần ") && seed != 0 ? rimes(focus) : Set.<String>of();
        boolean hasMatch = candidates.stream().anyMatch(s -> !Collections.disjoint(requested, rimes(s)));
        for (int i = 0; i < candidates.size(); i++) {
            if (hasMatch && Collections.disjoint(requested, rimes(candidates.get(i)))) continue;
            var f = features(focus, candidates.get(i), candidates);
            // Do not prefer a longer passage when there is no matching example.
            double value = seed != 0 && f[0] == 0 ? 0 : dot(WEIGHTS, f);
            if (seed != 0) value += rng.nextDouble() * 1e-6;
            if (value > high) { high = value; best = i; }
        }
        return best;
    }
}

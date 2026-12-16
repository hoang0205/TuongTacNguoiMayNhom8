package vn.edu.uet.learning;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
class LearningService {
    private static final ZoneId REPORT_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final int CHART_DAYS = 7;
    // Omit absent fields so retries from earlier Android versions keep identical JSON.
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    record Choice(@NotBlank String questionId, @Min(1) int version, @Min(0) int selectedIndex,
                  @Min(0) @Max(3) Integer hintLevel, @Min(0) Integer firstSelectedIndex) {
        Choice(String questionId, int version, int selectedIndex) {
            this(questionId, version, selectedIndex, null, null);
        }

        Assistance effective(Assistance declared) {
            if (declared == Assistance.ADULT || declared == Assistance.HINT) return declared;
            return hintLevel != null && hintLevel > 0 ? Assistance.HINT : declared;
        }
    }
    record SubmitRequest(@NotNull UUID requestId, @NotBlank String lessonId,
        @NotNull Mode mode, @NotNull Assistance assistance, @NotEmpty List<@Valid Choice> answers) {}
    enum Mode { TEXT, AUDIO }
    enum Assistance { NONE, HINT, ADULT, UNKNOWN }
    record Feedback(String questionId, boolean correct, int correctIndex, String explanation) {}
    record SubmitResult(long submissionId, String requestId, int correct, int total, boolean saved, List<Feedback> feedback) {}
    record Progress(long completedActivities, int allAnswers, int assistedAnswers, int unknownAssistanceAnswers,
        List<RecommendationEngine.Metric> metrics, RecommendationEngine.Suggestion recommendation, List<LessonResult> lessons,
        List<RecentSubmission> recentSubmissions, ChartStats charts) {}
    record ChartStats(int correctAnswers, int incorrectAnswers, List<DailyCompletion> completions) {}
    record DailyCompletion(LocalDate date, long completedActivities) {}
    // Latest score of each lesson done at least once, for the lesson list and the journey.
    record LessonResult(String lessonId, int correct, int total, int attempts) {}
    // Most recent scored submissions (newest first) for the adult progress history.
    record RecentSubmission(long submissionId, String lessonId, String lessonTitle, String skill, String level,
        String mode, String assistance, int correct, int total, Instant createdAt) {}
    // Class-level analytics for teachers (F26).
    record ClassSkillStat(String skill, String skillLabel, int validAnswers, int correctAnswers, double accuracy) {}
    record StudentAlert(String profileId, String name, String reason) {}
    private record QuestionVersion(String id, int version) {}
    private record LessonVersion(String id, int version) {}
    record HardQuestion(String questionId, String lessonTitle, String prompt, int attempts, int wrongCount) {}
    record ClassOverview(long classId, String className, int studentCount, int activeStudents, long totalActivities,
        List<ClassSkillStat> skills, List<StudentAlert> needsSupport, List<HardQuestion> hardestQuestions) {}

    final ProfileRepository profiles;
    final SubmissionRepository submissions;
    final AnswerRepository answers;
    final Catalog catalog;
    final PracticeLessonService practiceLessons;
    final RecommendationEngine engine;
    final ObjectMapper mapper;
    final ProfileAccess access;
    final ProfileSettingsRepository settings;
    final PathStateRepository pathStates;
    final PathResultRepository pathResults;
    LearningService(ProfileRepository p, SubmissionRepository s, AnswerRepository a, Catalog c, RecommendationEngine e, ObjectMapper m,
                    ProfileAccess x, ProfileSettingsRepository ps, PracticeLessonService practiceLessons,
                    PathStateRepository pathStates, PathResultRepository pathResults) {
        profiles = p; submissions = s; answers = a; catalog = c; engine = e; mapper = m; access = x; settings = ps;
        this.practiceLessons = practiceLessons; this.pathStates = pathStates; this.pathResults = pathResults;
    }
    @Transactional
    public SubmitResult submit(String profileId, String user, SubmitRequest req) {
        // Serialize submissions per profile; the DB constraint also enforces uniqueness.
        profiles.lockById(profileId).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Không tìm thấy hồ sơ."));
        access.checkWrite(profileId, user);
        if (submissions.countRetiredRequest(profileId, req.requestId.toString()) > 0) {
            throw error(HttpStatus.CONFLICT, "Lượt này thuộc lịch sử đã xóa. Hãy bắt đầu một lượt làm bài mới.");
        }
        String payload = json(req);
        var previous = submissions.findByProfileIdAndRequestId(profileId, req.requestId.toString());
        if (previous.isPresent()) {
            if (!previous.get().payload.equals(payload)) throw error(HttpStatus.CONFLICT, "Mã gửi đã được dùng cho nội dung khác.");
            try { return mapper.readValue(previous.get().result, SubmitResult.class); }
            catch (Exception e) { throw new IllegalStateException(e); }
        }
        var lesson = practiceLessons.resolve(profileId, req.lessonId);
        Map<String, Choice> choices = new HashMap<>();
        for (var choice : req.answers) {
            if (choices.put(choice.questionId, choice) != null) throw error(HttpStatus.BAD_REQUEST, "Câu trả lời bị lặp.");
        }
        if (choices.size() != lesson.questions().size()) throw error(HttpStatus.BAD_REQUEST, "Cần trả lời đủ câu hỏi của hoạt động.");
        List<Feedback> feedback = new ArrayList<>();
        for (var q : lesson.questions()) {
            var choice = choices.get(q.id());
            if (choice == null || choice.version != q.version() || choice.selectedIndex < 0
                    || choice.selectedIndex >= q.options().size()
                    || (choice.hintLevel != null && (choice.hintLevel < 0 || choice.hintLevel > 3))
                    || (choice.firstSelectedIndex != null && (choice.firstSelectedIndex < 0
                        || choice.firstSelectedIndex >= q.options().size())))
                throw error(HttpStatus.BAD_REQUEST, "Câu hỏi, phiên bản hoặc đáp án không hợp lệ.");
            feedback.add(new Feedback(q.id(), choice.selectedIndex == q.correctIndex(), q.correctIndex(), q.explanation()));
        }
        var submission = new Submission();
        submission.profileId = profileId; submission.requestId = req.requestId.toString(); submission.lessonId = lesson.id();
        submission.mode = req.mode.name();
        submission.assistance = req.answers.stream().anyMatch(c -> c.effective(req.assistance) == Assistance.HINT)
                ? Assistance.HINT.name() : req.assistance.name();
        submission.createdAt = Instant.now(); submission.payload = payload;
        submissions.saveAndFlush(submission);
        for (int i = 0; i < lesson.questions().size(); i++) {
            var q = lesson.questions().get(i); var a = new Answer();
            a.profileId = profileId; a.questionId = q.id(); a.version = q.version(); a.skill = lesson.skill(); a.level = lesson.level();
            a.mode = req.mode.name(); a.assistance = choices.get(q.id()).effective(req.assistance).name(); a.correct = feedback.get(i).correct;
            a.createdAt = submission.createdAt; a.submissionId = submission.id; answers.save(a);
        }
        var result = new SubmitResult(submission.id, submission.requestId, (int) feedback.stream().filter(Feedback::correct).count(), feedback.size(), true, feedback);
        submission.result = json(result); submissions.save(submission);
        practiceLessons.complete(profileId, lesson.id(), submission.createdAt);
        return result;
    }
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Progress progress(String id, String user) {
        access.checkRead(id, user);
        var now = Instant.now();
        long total = 0, correct = 0, assisted = 0, unknown = 0;
        for (var group : answers.countByAssistance(id)) {
            total += group.getTotal();
            correct += group.getCorrect();
            if ("HINT".equals(group.getAssistance()) || "ADULT".equals(group.getAssistance())) {
                assisted += group.getTotal();
            } else if ("UNKNOWN".equals(group.getAssistance())) {
                unknown += group.getTotal();
            }
        }

        var since = now.minus(Duration.ofDays(14));
        var metrics = answers.countEligibleFirstAnswers(id, since).stream()
            .map(row -> new RecommendationEngine.Metric(row.getSkill(), RecommendationEngine.label(row.getSkill()),
                row.getLevel(), row.getMode(), Math.toIntExact(row.getTotal()), Math.toIntExact(row.getCorrect()),
                (double) row.getCorrect() / row.getTotal()))
            .toList();
        var goal = settings.findById(id);
        var scored = submissions.findByProfileIdAndResultIsNotNullOrderByIdAsc(id);
        return new Progress(submissions.countByProfileId(id), Math.toIntExact(total),
            Math.toIntExact(assisted), Math.toIntExact(unknown), metrics,
            engine.suggest(metrics, catalog, goal.map(s -> s.goalSkill).orElse(null), goal.map(s -> s.goalLevel).orElse(null)),
            lessonResults(id), recentSubmissions(scored),
            new ChartStats(Math.toIntExact(correct), Math.toIntExact(total - correct), dailyCompletions(id, now)));
    }
    @Transactional
    public void resetProgress(String profileId, String username) {
        var profile = profiles.lockById(profileId)
            .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Không tìm thấy hồ sơ."));
        access.checkWrite(profileId, username);
        if (!username.equals(profile.owner)) {
            throw error(HttpStatus.FORBIDDEN, "Chỉ người tạo hồ sơ được xóa lịch sử học.");
        }
        submissions.retireRequests(profileId);
        answers.deleteByProfileId(profileId);
        submissions.deleteByProfileId(profileId);
        practiceLessons.resetAssignments(profileId);
        pathResults.deleteByProfileId(profileId);
        pathStates.deleteById(profileId);
    }

    @Transactional(readOnly = true)
    public ClassOverview classOverview(long classId, String user) {
        var schoolClass = access.requireClass(classId, user);
        var members = access.classProfiles(classId, user);
        var now = Instant.now();
        int activeStudents = 0;
        long totalActivities = 0;
        Map<String, int[]> skillTotals = new LinkedHashMap<>();
        for (var s : List.of("DETAIL", "SEQUENCE", "MAIN_IDEA")) skillTotals.put(s, new int[2]);
        List<StudentAlert> needsSupport = new ArrayList<>();
        // Track first response per student+question so retries do not skew class difficulty.
        Map<QuestionVersion, int[]> questionTotals = new HashMap<>();
        for (var p : members) {
            long count = submissions.countByProfileId(p.id);
            if (count > 0) { activeStudents++; totalActivities += count; }
            var all = answers.findByProfileIdOrderByCreatedAtAscIdAsc(p.id);
            var metrics = engine.metrics(all, now);
            for (var m : metrics) {
                var totals = skillTotals.computeIfAbsent(m.skill(), k -> new int[2]);
                totals[0] += m.validAnswers();
                totals[1] += m.correctAnswers();
            }
            var goal = settings.findById(p.id);
            var suggestion = engine.suggest(metrics, catalog, goal.map(s -> s.goalSkill).orElse(null), goal.map(s -> s.goalLevel).orElse(null));
            if ("REINFORCE".equals(suggestion.type())) {
                needsSupport.add(new StudentAlert(p.id, p.name, suggestion.reason()));
            }
            Map<QuestionVersion, Answer> firstPerQuestion = new LinkedHashMap<>();
            for (var a : all) firstPerQuestion.putIfAbsent(new QuestionVersion(a.questionId, a.version), a);
            for (var a : firstPerQuestion.values()) {
                var qt = questionTotals.computeIfAbsent(new QuestionVersion(a.questionId, a.version), k -> new int[2]);
                qt[0]++;
                if (!a.correct) qt[1]++;
            }
        }
        List<ClassSkillStat> skills = skillTotals.entrySet().stream()
            .filter(e -> e.getValue()[0] > 0)
            .map(e -> {
                int valid = e.getValue()[0], correct = e.getValue()[1];
                return new ClassSkillStat(e.getKey(), RecommendationEngine.label(e.getKey()), valid, correct, (double) correct / valid);
            }).toList();
        Map<QuestionVersion, String[]> questionMeta = new HashMap<>();
        for (var l : catalog.historicalLessons()) {
            for (var q : l.questions()) {
                var version = new QuestionVersion(q.id(), q.version());
                if (questionTotals.containsKey(version)) questionMeta.put(version, new String[] { l.title(), q.prompt() });
            }
        }
        List<HardQuestion> hardest = questionTotals.entrySet().stream()
            .filter(e -> e.getValue()[1] > 0 && questionMeta.containsKey(e.getKey()))
            .sorted(Comparator.<Map.Entry<QuestionVersion, int[]>>comparingInt(e -> e.getValue()[1]).reversed()
                .thenComparingDouble(e -> (double) (e.getValue()[0] - e.getValue()[1]) / e.getValue()[0])
                .thenComparing(e -> e.getKey().id()).thenComparingInt(e -> e.getKey().version()))
            .limit(3)
            .map(e -> {
                var meta = questionMeta.get(e.getKey());
                return new HardQuestion(e.getKey().id(), meta[0], meta[1], e.getValue()[0], e.getValue()[1]);
            }).toList();
        return new ClassOverview(schoolClass.id, schoolClass.name, members.size(), activeStudents, totalActivities, skills, needsSupport, hardest);
    }

    private List<DailyCompletion> dailyCompletions(String profileId, Instant now) {
        var today = now.atZone(REPORT_ZONE).toLocalDate();
        var firstDay = today.minusDays(CHART_DAYS - 1L);
        var start = firstDay.atStartOfDay(REPORT_ZONE).toInstant();
        var end = today.plusDays(1).atStartOfDay(REPORT_ZONE).toInstant();
        var counts = new HashMap<LocalDate, Long>();
        for (var completedAt : submissions.completionTimes(profileId, start, end)) {
            counts.merge(completedAt.atZone(REPORT_ZONE).toLocalDate(), 1L, Long::sum);
        }
        return firstDay.datesUntil(today.plusDays(1))
            .map(date -> new DailyCompletion(date, counts.getOrDefault(date, 0L)))
            .toList();
    }

    private List<LessonResult> lessonResults(String profileId) {
        var attempts = submissions.lessonAttempts(profileId);
        if (attempts.isEmpty()) return List.of();
        var latestIds = attempts.stream().map(SubmissionRepository.LessonAttempts::getLatestId).toList();
        var results = new HashMap<Long, SubmitResult>();
        for (var row : submissions.scoredSubmissions(latestIds)) {
            try {
                results.put(row.getId(), mapper.readValue(row.getResult(), SubmitResult.class));
            } catch (Exception e) {
                throw new IllegalStateException("Cannot read the latest submission " + row.getId(), e);
            }
        }
        return attempts.stream().map(row -> {
            var result = results.get(row.getLatestId());
            return new LessonResult(row.getLessonId(), result.correct(), result.total(), Math.toIntExact(row.getAttempts()));
        }).toList();
    }
    private List<RecentSubmission> recentSubmissions(List<Submission> scored) {
        Map<LessonVersion, Catalog.Lesson> versions = new HashMap<>();
        List<RecentSubmission> list = new ArrayList<>();
        for (int i = scored.size() - 1; i >= 0 && list.size() < 10; i--) {
            var s = scored.get(i);
            try {
                var r = mapper.readValue(s.result, SubmitResult.class);
                var stored = s.payload == null ? null : mapper.readValue(s.payload, SubmitRequest.class);
                int version = stored == null || stored.answers() == null || stored.answers().isEmpty()
                    ? 1 : stored.answers().get(0).version();
                var key = new LessonVersion(s.lessonId, version);
                if (!versions.containsKey(key)) {
                    try {
                        if (key.id().startsWith("practice-")) {
                            var practice = practiceLessons.resolve(s.profileId, key.id());
                            // Never attribute an earlier result to a different, edited version.
                            versions.put(key, practice.questions().get(0).version() == version ? practice : null);
                        } else {
                            versions.put(key, catalog.edition(key.id(), key.version()).lesson());
                        }
                    }
                    catch (ResponseStatusException missing) {
                        if (missing.getStatusCode() != HttpStatus.NOT_FOUND) throw missing;
                        versions.put(key, null);
                    }
                }
                var l = versions.get(key);
                String fallback = s.lessonId.startsWith("practice-") ? "Bài luyện (bản " + version + ")" : s.lessonId;
                list.add(new RecentSubmission(s.id, s.lessonId, l != null ? l.title() : fallback,
                    l != null ? l.skill() : "DETAIL", l != null ? l.level() : "BASIC",
                    s.mode, s.assistance, r.correct(), r.total(), s.createdAt));
            } catch (Exception e) { throw new IllegalStateException(e); }
        }
        return list;
    }
    private String json(Object value) {
        try { return mapper.writeValueAsString(value); } catch (Exception e) { throw new IllegalStateException(e); }
    }
    static ResponseStatusException error(HttpStatus status, String message) { return new ResponseStatusException(status, message); }
}

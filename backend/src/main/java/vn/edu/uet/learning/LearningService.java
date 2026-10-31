package vn.edu.uet.learning;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
class LearningService {
    record Choice(@NotBlank String questionId, @Min(1) int version, @Min(0) int selectedIndex) {}
    record SubmitRequest(@NotNull UUID requestId, @NotBlank String lessonId,
        @NotNull Mode mode, @NotNull Assistance assistance, @NotEmpty List<@Valid Choice> answers) {}
    enum Mode { TEXT, AUDIO }
    enum Assistance { NONE, HINT, ADULT, UNKNOWN }
    record Feedback(String questionId, boolean correct, int correctIndex, String explanation) {}
    record SubmitResult(long submissionId, String requestId, int correct, int total, boolean saved, List<Feedback> feedback) {}
    record Progress(long completedActivities, int allAnswers, int assistedAnswers, int unknownAssistanceAnswers,
        List<RecommendationEngine.Metric> metrics, RecommendationEngine.Suggestion recommendation) {}

    final ProfileRepository profiles;
    final SubmissionRepository submissions;
    final AnswerRepository answers;
    final Catalog catalog;
    final RecommendationEngine engine;
    final ObjectMapper mapper;
    LearningService(ProfileRepository p, SubmissionRepository s, AnswerRepository a, Catalog c, RecommendationEngine e, ObjectMapper m) {
        profiles = p; submissions = s; answers = a; catalog = c; engine = e; mapper = m;
    }
    Profile owned(String id, String user) {
        var p = profiles.findById(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Không tìm thấy hồ sơ."));
        if (!p.owner.equals(user)) throw error(HttpStatus.FORBIDDEN, "Bạn không được truy cập hồ sơ này.");
        return p;
    }
    @Transactional
    public SubmitResult submit(String profileId, String user, SubmitRequest req) {
        // Serialize submissions per profile; the DB constraint also enforces uniqueness.
        var profile = profiles.lockById(profileId).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Không tìm thấy hồ sơ."));
        if (!profile.owner.equals(user)) throw error(HttpStatus.FORBIDDEN, "Bạn không được truy cập hồ sơ này.");
        String payload = json(req);
        var previous = submissions.findByProfileIdAndRequestId(profileId, req.requestId.toString());
        if (previous.isPresent()) {
            if (!previous.get().payload.equals(payload)) throw error(HttpStatus.CONFLICT, "Mã gửi đã được dùng cho nội dung khác.");
            try { return mapper.readValue(previous.get().result, SubmitResult.class); }
            catch (Exception e) { throw new IllegalStateException(e); }
        }
        var lesson = catalog.get(req.lessonId);
        Map<String, Choice> choices = new HashMap<>();
        for (var choice : req.answers) {
            if (choices.put(choice.questionId, choice) != null) throw error(HttpStatus.BAD_REQUEST, "Câu trả lời bị lặp.");
        }
        if (choices.size() != lesson.questions().size()) throw error(HttpStatus.BAD_REQUEST, "Cần trả lời đủ câu hỏi của hoạt động.");
        List<Feedback> feedback = new ArrayList<>();
        for (var q : lesson.questions()) {
            var choice = choices.get(q.id());
            if (choice == null || choice.version != q.version() || choice.selectedIndex >= q.options().size())
                throw error(HttpStatus.BAD_REQUEST, "Câu hỏi, phiên bản hoặc đáp án không hợp lệ.");
            feedback.add(new Feedback(q.id(), choice.selectedIndex == q.correctIndex(), q.correctIndex(), q.explanation()));
        }
        var submission = new Submission();
        submission.profileId = profileId; submission.requestId = req.requestId.toString(); submission.lessonId = lesson.id();
        submission.mode = req.mode.name(); submission.assistance = req.assistance.name(); submission.createdAt = Instant.now(); submission.payload = payload;
        submissions.saveAndFlush(submission);
        for (int i = 0; i < lesson.questions().size(); i++) {
            var q = lesson.questions().get(i); var a = new Answer();
            a.profileId = profileId; a.questionId = q.id(); a.version = q.version(); a.skill = lesson.skill(); a.level = lesson.level();
            a.mode = req.mode.name(); a.assistance = req.assistance.name(); a.correct = feedback.get(i).correct;
            a.createdAt = submission.createdAt; a.submissionId = submission.id; answers.save(a);
        }
        var result = new SubmitResult(submission.id, submission.requestId, (int) feedback.stream().filter(Feedback::correct).count(), feedback.size(), true, feedback);
        submission.result = json(result); submissions.save(submission);
        return result;
    }
    @Transactional(readOnly = true)
    public Progress progress(String id, String user) {
        owned(id, user);
        var all = answers.findByProfileIdOrderByCreatedAtAscIdAsc(id);
        var metrics = engine.metrics(all, Instant.now());
        return new Progress(submissions.countByProfileId(id), all.size(),
            (int) all.stream().filter(a -> Set.of("HINT", "ADULT").contains(a.assistance)).count(),
            (int) all.stream().filter(a -> "UNKNOWN".equals(a.assistance)).count(), metrics, engine.suggest(metrics, catalog));
    }
    private String json(Object value) {
        try { return mapper.writeValueAsString(value); } catch (Exception e) { throw new IllegalStateException(e); }
    }
    static ResponseStatusException error(HttpStatus status, String message) { return new ResponseStatusException(status, message); }
}

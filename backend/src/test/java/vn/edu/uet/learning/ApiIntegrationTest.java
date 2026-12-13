package vn.edu.uet.learning;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

// Schema comes from the Flyway migrations, the same way as a real start.
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:test;DB_CLOSE_DELAY=-1", "app.discovery.enabled=false"})
@AutoConfigureMockMvc
class ApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired Catalog catalog;
    @Autowired SubmissionRepository submissions;
    @Autowired AnswerRepository answers;
    @Autowired ProfileRepository profiles;
    @Autowired LearningService service;
    @Autowired AccountRepository accounts;
    @Autowired PasswordEncoder encoder;
    @Autowired DemoData demoData;
    @Autowired CaregiverLinkRepository caregivers;
    @Autowired SchoolClassRepository classes;
    @Autowired ClassMemberRepository members;

    private long accountId(String username) { return accounts.findByUsername(username).orElseThrow().id; }

    @Test void requiresAuthentication() throws Exception {
        mvc.perform(get("/api/profiles")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/profiles").with(httpBasic("parent", "wrong"))).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/profiles").with(httpBasic("nobody", "demo12345"))).andExpect(status().isUnauthorized());
    }
    @Test void meReturnsRoleStoredInDatabase() throws Exception {
        mvc.perform(get("/api/me").with(httpBasic("parent", "demo12345")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.username").value("parent")).andExpect(jsonPath("$.role").value("PARENT"));
        mvc.perform(get("/api/me").with(httpBasic("teacher", "demo12345")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("TEACHER")).andExpect(jsonPath("$.displayName").value("Giáo viên mẫu"));
        // A teacher cares for no profile; class members are listed under /classes instead.
        mvc.perform(get("/api/profiles").with(httpBasic("teacher", "demo12345"))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }
    @Test void accountsAreReadFromDatabase() throws Exception {
        accounts.save(new Account("db-parent", encoder.encode("another-pass-1"), "Tài khoản thêm", Account.PARENT));
        mvc.perform(get("/api/me").with(httpBasic("db-parent", "another-pass-1"))).andExpect(status().isOk()).andExpect(jsonPath("$.username").value("db-parent"));
        mvc.perform(get("/api/me").with(httpBasic("db-parent", "demo12345"))).andExpect(status().isUnauthorized());
    }
    @Test void disabledAccountCannotLogIn() throws Exception {
        var account = new Account("disabled-parent", encoder.encode("demo12345"), null, Account.PARENT);
        account.enabled = false;
        accounts.save(account);
        mvc.perform(get("/api/profiles").with(httpBasic("disabled-parent", "demo12345"))).andExpect(status().isUnauthorized());
    }
    @Test void demoAccountsAreHashedAndSeededOnce() throws Exception {
        long before = accounts.count(), linksBefore = caregivers.count(), classesBefore = classes.count();
        demoData.run();
        assertEquals(before, accounts.count());
        assertEquals(linksBefore, caregivers.count());
        assertEquals(classesBefore, classes.count());
        var hash = accounts.findByUsername("parent").orElseThrow().passwordHash;
        assertTrue(hash.startsWith("{bcrypt}"));
        assertFalse(hash.contains("demo12345"));
    }
    @Test void profilesAreScopedToParent() throws Exception {
        mvc.perform(get("/api/profiles").with(httpBasic("parent", "demo12345"))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(3));
        mvc.perform(get("/api/profiles/private/progress").with(httpBasic("parent", "demo12345"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/profiles/missing/progress").with(httpBasic("parent", "demo12345"))).andExpect(status().isNotFound());
    }
    @Test void secondCaregiverGetsAccessOnlyThroughLink() throws Exception {
        String profileId = "shared-" + UUID.randomUUID();
        var first = accounts.save(new Account("first-carer-" + UUID.randomUUID(), encoder.encode("demo12345"), null, Account.PARENT));
        profiles.save(new Profile(profileId, first.username, "Hồ sơ chung", "Test-only profile"));
        caregivers.save(new CaregiverLink(first.id, profileId));
        mvc.perform(get("/api/profiles/" + profileId + "/progress").with(httpBasic("other-parent", "demo12345"))).andExpect(status().isForbidden());
        caregivers.save(new CaregiverLink(accountId("other-parent"), profileId));
        mvc.perform(get("/api/profiles/" + profileId + "/progress").with(httpBasic("other-parent", "demo12345"))).andExpect(status().isOk());
        mvc.perform(get("/api/profiles").with(httpBasic("other-parent", "demo12345"))).andExpect(jsonPath("$[?(@.id == '" + profileId + "')]").exists());
        post(profileId, "other-parent", request(catalog.activeLessons().get(0), UUID.randomUUID(), true), 200);
    }
    @Test void teacherSeesOwnClassReadOnly() throws Exception {
        String classes = mvc.perform(get("/api/classes").with(httpBasic("teacher", "demo12345")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].name").value("Lớp 3A (mô phỏng)")).andExpect(jsonPath("$[0].profileCount").value(2))
            .andReturn().getResponse().getContentAsString();
        long classId = mapper.readTree(classes).get(0).get("id").asLong();
        mvc.perform(get("/api/classes/" + classId + "/profiles").with(httpBasic("teacher", "demo12345")))
            .andExpect(status().isOk()).andExpect(jsonPath("$[*].id").value(org.hamcrest.Matchers.contains("advance", "practice")));
        mvc.perform(get("/api/profiles/practice/progress").with(httpBasic("teacher", "demo12345"))).andExpect(status().isOk());
        // Not in the class, and teachers never write.
        mvc.perform(get("/api/profiles/new/progress").with(httpBasic("teacher", "demo12345"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/profiles/private/progress").with(httpBasic("teacher", "demo12345"))).andExpect(status().isForbidden());
        long before = submissions.countByProfileId("practice");
        post("practice", "teacher", request(catalog.activeLessons().get(0), UUID.randomUUID(), true), 403);
        assertEquals(before, submissions.countByProfileId("practice"));
        // Parents teach no class: empty list, and another teacher's class is forbidden.
        mvc.perform(get("/api/classes").with(httpBasic("parent", "demo12345"))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/classes/" + classId + "/profiles").with(httpBasic("parent", "demo12345"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/classes/999999/profiles").with(httpBasic("teacher", "demo12345"))).andExpect(status().isNotFound());
    }
    @Test void doesNotLeakAnswerKeys() throws Exception {
        mvc.perform(get("/api/lessons").with(httpBasic("parent", "demo12345")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(catalog.activeLessons().size()))
            .andExpect(jsonPath("$[0].questions[0].correctIndex").doesNotExist())
            .andExpect(jsonPath("$[0].questions[0].explanation").doesNotExist());
        mvc.perform(get("/api/lessons/poem-ban-tay-co-giao").with(httpBasic("parent", "demo12345")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.source").value(org.hamcrest.Matchers.containsString("trang 59")))
            .andExpect(jsonPath("$.questions[0].correctIndex").doesNotExist());
    }
    @Test void seedProfilesDemonstrateAllThreeStates() throws Exception {
        for (var entry : Map.of("new", "INSUFFICIENT_DATA", "practice", "REINFORCE", "advance", "ADVANCE").entrySet()) {
            mvc.perform(get("/api/profiles/" + entry.getKey() + "/progress").with(httpBasic("parent", "demo12345")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.recommendation.type").value(entry.getValue()));
        }
    }
    @Test void progressChartsCountAllAnswersAndBucketScoredAttemptsByVietnamDate() throws Exception {
        String profileId = "charts-" + UUID.randomUUID();
        profiles.save(new Profile(profileId, "parent", "Hồ sơ biểu đồ", "Test-only"));
        caregivers.save(new CaregiverLink(accountId("parent"), profileId));
        var lesson = catalog.activeLessons().get(0);
        var firstId = service.submit(profileId, "parent", request(lesson, UUID.randomUUID(), true)).submissionId();
        service.submit(profileId, "parent", request(lesson, UUID.randomUUID(), false));

        var zone = ZoneId.of("Asia/Ho_Chi_Minh");
        var today = LocalDate.now(zone);
        var first = submissions.findById(firstId).orElseThrow();
        first.createdAt = today.atStartOfDay(zone).toInstant().minusSeconds(1);
        submissions.save(first);
        var expired = new Submission();
        expired.profileId = profileId;
        expired.requestId = UUID.randomUUID().toString();
        expired.lessonId = lesson.id();
        expired.result = first.result;
        expired.createdAt = today.minusDays(7).atStartOfDay(zone).toInstant();
        submissions.save(expired);

        mvc.perform(get("/api/profiles/" + profileId + "/progress").with(httpBasic("parent", "demo12345")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.completedActivities").value(3))
            .andExpect(jsonPath("$.charts.correctAnswers").value(3))
            .andExpect(jsonPath("$.charts.incorrectAnswers").value(3))
            .andExpect(jsonPath("$.charts.completions.length()").value(7))
            .andExpect(jsonPath("$.charts.completions[0].date").value(today.minusDays(6).toString()))
            .andExpect(jsonPath("$.charts.completions[0].completedActivities").value(0))
            .andExpect(jsonPath("$.charts.completions[5].date").value(today.minusDays(1).toString()))
            .andExpect(jsonPath("$.charts.completions[5].completedActivities").value(1))
            .andExpect(jsonPath("$.charts.completions[6].completedActivities").value(1));
    }

    @Test void aggregatesFirstAttemptsBeforeApplyingEligibilityAndWindow() {
        String profile = "metric-" + UUID.randomUUID();
        Instant now = Instant.parse("2026-11-28T00:00:00Z");
        Instant since = now.minus(Duration.ofDays(14));
        answers.saveAll(List.of(
            metricAnswer(profile, "assisted", 1, "HINT", "TEXT", "BASIC", false, since.minusSeconds(10)),
            metricAnswer(profile, "assisted", 1, "NONE", "TEXT", "BASIC", true, now),
            metricAnswer(profile, "old", 1, "NONE", "TEXT", "BASIC", false, since.minusSeconds(1)),
            metricAnswer(profile, "old", 1, "NONE", "TEXT", "BASIC", true, now),
            metricAnswer(profile, "tie", 1, "NONE", "TEXT", "BASIC", false, since),
            metricAnswer(profile, "tie", 1, "NONE", "TEXT", "BASIC", true, since),
            metricAnswer(profile, "tie", 2, "NONE", "TEXT", "BASIC", true, now),
            metricAnswer(profile, "audio", 1, "NONE", "AUDIO", "BASIC", true, now),
            metricAnswer(profile, "extended", 1, "NONE", "TEXT", "EXTENDED", true, now),
            metricAnswer(profile, "unknown", 1, "UNKNOWN", "TEXT", "BASIC", true, now),
            metricAnswer("another-" + profile, "tie", 2, "ADULT", "TEXT", "BASIC", true, since.minusSeconds(1))
        ));
        var rows = answers.countEligibleFirstAnswers(profile, since);
        assertEquals(List.of("BASIC/AUDIO/1/1", "BASIC/TEXT/1/2", "EXTENDED/TEXT/1/1"),
            rows.stream().map(r -> r.getLevel() + "/" + r.getMode() + "/" + r.getCorrect() + "/" + r.getTotal()).toList());
        var counts = new HashMap<String, Long>();
        answers.countByAssistance(profile).forEach(r -> counts.put(r.getAssistance(), r.getTotal()));
        assertEquals(Map.of("NONE", 8L, "HINT", 1L, "UNKNOWN", 1L), counts);
    }

    private Answer metricAnswer(String profile, String question, int version, String assistance,
                                String mode, String level, boolean correct, Instant at) {
        var answer = new Answer();
        answer.profileId = profile;
        answer.questionId = question;
        answer.version = version;
        answer.skill = "DETAIL";
        answer.level = level;
        answer.mode = mode;
        answer.assistance = assistance;
        answer.correct = correct;
        answer.createdAt = at;
        return answer;
    }

    @Test void submitIsAtomicAndIdempotentAndCannotChangePayload() throws Exception {
        var lesson = catalog.activeLessons().get(0);
        var request = request(lesson, UUID.randomUUID(), true);
        long before = submissions.countByProfileId("private");
        long answerBefore = answers.count();
        String first = post("private", "other-parent", request, 200);
        String second = post("private", "other-parent", request, 200);
        assertEquals(mapper.readTree(first), mapper.readTree(second));
        assertEquals(before + 1, submissions.countByProfileId("private"));
        assertEquals(answerBefore + lesson.questions().size(), answers.count());
        assertTrue(mapper.readTree(first).get("saved").asBoolean());
        assertEquals(3, mapper.readTree(first).get("correct").asInt());
        post("private", "other-parent", request(lesson, request.requestId(), false), 409);
        // A lesson is listed once, with the score of its latest attempt.
        post("private", "other-parent", request(lesson, UUID.randomUUID(), false), 200);
        var lessons = mapper.readTree(mvc.perform(get("/api/profiles/private/progress").with(httpBasic("other-parent", "demo12345")))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("lessons");
        var mine = java.util.stream.StreamSupport.stream(lessons.spliterator(), false).filter(n -> n.get("lessonId").asText().equals(lesson.id())).toList();
        assertEquals(1, mine.size());
        assertEquals(0, mine.get(0).get("correct").asInt());
        assertEquals(lesson.questions().size(), mine.get(0).get("total").asInt());
        assertTrue(mine.get(0).get("attempts").asInt() >= 2);
    }
    @Test void invalidAndForbiddenSubmissionsCannotWrite() throws Exception {
        var lesson = catalog.activeLessons().get(0);
        long before = answers.count();
        post("private", "parent", request(lesson, UUID.randomUUID(), true), 403);
        var invalid = new LearningService.SubmitRequest(UUID.randomUUID(), lesson.id(), LearningService.Mode.TEXT,
            LearningService.Assistance.NONE, List.of(new LearningService.Choice("missing", 1, 0)));
        post("private", "other-parent", invalid, 400);
        var duplicate = new LearningService.SubmitRequest(UUID.randomUUID(), lesson.id(), LearningService.Mode.TEXT,
            LearningService.Assistance.NONE, Collections.nCopies(3, new LearningService.Choice(lesson.questions().get(0).id(), 1, 0)));
        post("private", "other-parent", duplicate, 400);
        assertEquals(before, answers.count());
    }
    @Test void concurrentRetryPersistsOnlyOneActivity() throws Exception {
        String profileId = "concurrent-" + UUID.randomUUID();
        profiles.save(new Profile(profileId, "other-parent", "Concurrent test", "Test-only profile"));
        caregivers.save(new CaregiverLink(accountId("other-parent"), profileId));
        var request = request(catalog.activeLessons().get(0), UUID.randomUUID(), true);
        var first = java.util.concurrent.CompletableFuture.supplyAsync(() -> service.submit(profileId, "other-parent", request));
        var retry = java.util.concurrent.CompletableFuture.supplyAsync(() -> service.submit(profileId, "other-parent", request));
        assertEquals(first.get(10, java.util.concurrent.TimeUnit.SECONDS), retry.get(10, java.util.concurrent.TimeUnit.SECONDS));
        assertEquals(1, submissions.countByProfileId(profileId));
        assertEquals(3, answers.countByProfileId(profileId));
    }
    @Test void createdProfileIsLinkedAndHasDefaultSettings() throws Exception {
        String user = newParent();
        var created = mapper.readTree(send("POST", "/api/profiles", user, Map.of("name", "  Bé Na  ", "avatar", "MINT", "ageGroup", "8-9"), 201));
        String id = created.get("id").asText();
        assertEquals("Bé Na", created.get("name").asText());
        assertEquals("8–9 tuổi", created.get("description").asText());
        assertFalse(created.get("simulated").asBoolean());
        mvc.perform(get("/api/profiles").with(httpBasic(user, "demo12345"))).andExpect(jsonPath("$[?(@.id == '" + id + "')]").exists());
        var settings = mapper.readTree(send("GET", "/api/profiles/" + id + "/settings", user, null, 200));
        assertFalse(settings.get("largeText").asBoolean());
        assertEquals("MEDIUM", settings.get("textSize").asText());
        assertTrue(settings.get("ttsEnabled").asBoolean());
        assertEquals(0, settings.get("version").asInt());
        send("GET", "/api/profiles/" + id + "/progress", user, null, 200);
        send("GET", "/api/profiles/" + id + "/progress", "other-parent", null, 403);
    }
    @Test void settingsAreSavedPerProfileWithVersionCheck() throws Exception {
        String user = newParent();
        String first = mapper.readTree(send("POST", "/api/profiles", user, Map.of("name", "Một"), 201)).get("id").asText();
        String second = mapper.readTree(send("POST", "/api/profiles", user, Map.of("name", "Hai"), 201)).get("id").asText();
        var saved = mapper.readTree(send("PUT", "/api/profiles/" + first + "/settings", user,
            settings(true, false, "DETAIL", "BASIC", 0), 200));
        assertEquals(1, saved.get("version").asInt());
        var reread = mapper.readTree(send("GET", "/api/profiles/" + first + "/settings", user, null, 200));
        assertTrue(reread.get("largeText").asBoolean());
        assertFalse(reread.get("ttsEnabled").asBoolean());
        assertEquals("DETAIL", reread.get("goalSkill").asText());
        // The other profile keeps its own defaults.
        assertFalse(mapper.readTree(send("GET", "/api/profiles/" + second + "/settings", user, null, 200)).get("largeText").asBoolean());
        // A save based on the old version is rejected, as are bad values and other accounts.
        send("PUT", "/api/profiles/" + first + "/settings", user, settings(false, true, null, null, 0), 409);
        send("PUT", "/api/profiles/" + first + "/settings", user, settings(false, true, "SPELLING", null, 1), 400);
        send("PUT", "/api/profiles/" + first + "/settings", "other-parent", settings(false, true, null, null, 1), 403);
        var badSize = settings(false, true, null, null, 1); badSize.put("textSize", "HUGE");
        send("PUT", "/api/profiles/" + first + "/settings", user, badSize, 400);
    }
    @Test void textSizeHasThreeStepsAndKeepsLargeTextInStep() throws Exception {
        String user = newParent();
        String id = mapper.readTree(send("POST", "/api/profiles", user, Map.of("name", "Cỡ"), 201)).get("id").asText();
        var small = settings(false, true, null, null, 0); small.remove("largeText"); small.put("textSize", "SMALL");
        var saved = mapper.readTree(send("PUT", "/api/profiles/" + id + "/settings", user, small, 200));
        assertEquals("SMALL", saved.get("textSize").asText());
        assertFalse(saved.get("largeText").asBoolean());
        // An older app that only knows largeText: off keeps SMALL, on means LARGE.
        assertEquals("SMALL", mapper.readTree(send("PUT", "/api/profiles/" + id + "/settings", user, settings(false, true, null, null, 1), 200)).get("textSize").asText());
        var large = mapper.readTree(send("PUT", "/api/profiles/" + id + "/settings", user, settings(true, true, null, null, 2), 200));
        assertEquals("LARGE", large.get("textSize").asText());
        assertTrue(large.get("largeText").asBoolean());
        assertEquals("MEDIUM", mapper.readTree(send("PUT", "/api/profiles/" + id + "/settings", user, settings(false, true, null, null, 3), 200)).get("textSize").asText());
    }
    @Test void profileEditsAreValidatedAndLimitedToCaregivers() throws Exception {
        String user = newParent();
        String id = mapper.readTree(send("POST", "/api/profiles", user, Map.of("name", "Cũ", "ageGroup", "6-7"), 201)).get("id").asText();
        var edited = mapper.readTree(send("PUT", "/api/profiles/" + id, user, Map.of("name", "Mới", "avatar", "PEACH", "ageGroup", "10-11"), 200));
        assertEquals("Mới", edited.get("name").asText());
        assertEquals("10–11 tuổi", edited.get("description").asText());
        send("POST", "/api/profiles", user, Map.of("name", " "), 400);
        send("POST", "/api/profiles", user, Map.of("name", "A".repeat(41)), 400);
        send("POST", "/api/profiles", user, Map.of("name", "Bé", "ageGroup", "12-13"), 400);
        send("POST", "/api/profiles", user, Map.of("name", "Bé", "avatar", "GOLD"), 400);
        send("PUT", "/api/profiles/" + id, "other-parent", Map.of("name", "Lạ"), 403);
        // Teachers create nothing and edit nothing, even in their own class.
        send("POST", "/api/profiles", "teacher", Map.of("name", "Bé"), 403);
        send("PUT", "/api/profiles/practice", "teacher", Map.of("name", "Đổi"), 403);
        // Demo profiles seeded before their settings existed get defaults on first read.
        send("GET", "/api/profiles/new/settings", "parent", null, 200);
    }
    @Test void accountCannotExceedProfileLimit() throws Exception {
        String user = newParent();
        for (int i = 0; i < ProfileService.MAX_PROFILES; i++) send("POST", "/api/profiles", user, Map.of("name", "Bé " + i), 201);
        send("POST", "/api/profiles", user, Map.of("name", "Bé thêm"), 400);
    }
    @Test void reduceMotionSettingPersistsAndDefaultsFalse() throws Exception {
        String user = newParent();
        String id = mapper.readTree(send("POST", "/api/profiles", user, Map.of("name", "Dịu mắt"), 201)).get("id").asText();
        assertFalse(mapper.readTree(send("GET", "/api/profiles/" + id + "/settings", user, null, 200)).get("reduceMotion").asBoolean());
        var body = settings(false, true, null, null, 0); body.put("reduceMotion", true);
        var saved = mapper.readTree(send("PUT", "/api/profiles/" + id + "/settings", user, body, 200));
        assertTrue(saved.get("reduceMotion").asBoolean());
        // Older client omitting reduceMotion keeps the existing value.
        var kept = mapper.readTree(send("PUT", "/api/profiles/" + id + "/settings", user, settings(false, true, null, null, 1), 200));
        assertTrue(kept.get("reduceMotion").asBoolean());
    }
    @Test void archiveProfileHidesItAndBlocksTeacher() throws Exception {
        String user = newParent();
        String id = mapper.readTree(send("POST", "/api/profiles", user, Map.of("name", "Tạm"), 201)).get("id").asText();
        send("DELETE", "/api/profiles/" + id, "other-parent", null, 403);
        send("DELETE", "/api/profiles/practice", "teacher", null, 403);
        send("DELETE", "/api/profiles/" + id, user, null, 204);
        assertEquals(0, mapper.readTree(send("GET", "/api/profiles", user, null, 200)).size());
        send("GET", "/api/profiles/" + id + "/progress", user, null, 404);
        send("PUT", "/api/profiles/" + id, user, Map.of("name", "Sửa"), 404);
    }
    @Test void progressIncludesRecentSubmissionsNewestFirst() throws Exception {
        String user = newParent();
        String id = mapper.readTree(send("POST", "/api/profiles", user, Map.of("name", "Lịch sử"), 201)).get("id").asText();
        var first = catalog.activeLessons().get(0);
        var second = catalog.activeLessons().get(1);
        post(id, user, request(first, UUID.randomUUID(), true), 200);
        post(id, user, request(second, UUID.randomUUID(), false), 200);
        var recent = mapper.readTree(send("GET", "/api/profiles/" + id + "/progress", user, null, 200)).get("recentSubmissions");
        assertEquals(2, recent.size());
        assertEquals(second.id(), recent.get(0).get("lessonId").asText());
        assertEquals(second.title(), recent.get(0).get("lessonTitle").asText());
        assertEquals(0, recent.get(0).get("correct").asInt());
        assertEquals(first.id(), recent.get(1).get("lessonId").asText());
        assertEquals(first.questions().size(), recent.get(1).get("correct").asInt());
    }
    @Test void teacherSeesClassOverviewAndParentIsForbidden() throws Exception {
        var classes = mapper.readTree(send("GET", "/api/classes", "teacher", null, 200));
        long classId = classes.get(0).get("id").asLong();
        var overview = mapper.readTree(send("GET", "/api/classes/" + classId + "/overview", "teacher", null, 200));
        assertEquals(classId, overview.get("classId").asLong());
        assertEquals(2, overview.get("studentCount").asInt());
        assertTrue(overview.get("skills").size() >= 1);
        assertTrue(overview.get("needsSupport").size() >= 1);
        assertEquals("practice", overview.get("needsSupport").get(0).get("profileId").asText());
        assertTrue(overview.get("hardestQuestions").size() >= 1);
        send("GET", "/api/classes/" + classId + "/overview", "parent", null, 403);
    }
    @Test void registrationCreatesAccountAndValidatesInput() throws Exception {
        String username = "newuser-" + UUID.randomUUID().toString().substring(0, 8);
        var created = mapper.readTree(mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(Map.of("username", username, "password", "secret123", "displayName", "Phụ huynh mới", "role", "PARENT"))))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
        assertEquals(username, created.get("username").asText());
        assertEquals("PARENT", created.get("role").asText());
        assertEquals("Phụ huynh mới", created.get("displayName").asText());
        // Can immediately authenticate with the new credentials.
        mvc.perform(get("/api/me").with(httpBasic(username, "secret123")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.username").value(username));
        // Duplicate username -> 409, invalid username/password/role -> 400.
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/register").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(Map.of("username", username, "password", "secret123"))))
            .andExpect(status().isConflict());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/register").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(Map.of("username", "ab", "password", "secret123"))))
            .andExpect(status().isBadRequest());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/register").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(Map.of("username", "valid_user", "password", "12345"))))
            .andExpect(status().isBadRequest());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/register").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(Map.of("username", "valid_user2", "password", "secret123", "role", "ADMIN"))))
            .andExpect(status().isBadRequest());
    }
    @Test void profileDetailRestoreAndPurgeRespectOwnership() throws Exception {
        String owner = newParent();
        String path = "/api/profiles/" + mapper.readTree(send("POST", "/api/profiles", owner,
            Map.of("name", "Hồ sơ vòng đời"), 201)).get("id").asText();
        assertEquals("Hồ sơ vòng đời", mapper.readTree(send("GET", path, owner, null, 200)).get("name").asText());
        send("GET", path, "other-parent", null, 403);
        send("DELETE", path + "/purge", owner, null, 409);
        send("DELETE", path, owner, null, 204);
        send("GET", path, owner, null, 404);
        assertEquals(1, mapper.readTree(send("GET", "/api/profiles/archived", owner, null, 200)).size());
        send("POST", path + "/restore", "other-parent", null, 403);
        send("POST", path + "/restore", owner, null, 200);
        String id = path.substring(path.lastIndexOf('/') + 1);
        post(id, owner, request(catalog.activeLessons().get(0), UUID.randomUUID(), true), 200);
        send("DELETE", path, owner, null, 204);
        send("DELETE", path + "/purge", owner, null, 204);
        assertFalse(profiles.existsById(id));
        assertEquals(0, submissions.countByProfileId(id));
        assertTrue(answers.findByProfileIdOrderByCreatedAtAscIdAsc(id).isEmpty());
        send("POST", path + "/restore", owner, null, 404);
    }

    @Test void resetSettingsRestoresDefaultsAndChecksVersion() throws Exception {
        String owner = newParent();
        String id = mapper.readTree(send("POST", "/api/profiles", owner, Map.of("name", "Cài đặt"), 201)).get("id").asText();
        String path = "/api/profiles/" + id + "/settings";
        var changed = settings(true, false, "DETAIL", "EXTENDED", 0);
        changed.put("reduceMotion", true);
        int version = mapper.readTree(send("PUT", path, owner, changed, 200)).get("version").asInt();
        send("POST", path + "/reset", "other-parent", Map.of("version", version), 403);
        send("POST", path + "/reset", owner, Map.of("version", 0), 409);
        var defaults = mapper.readTree(send("POST", path + "/reset", owner, Map.of("version", version), 200));
        assertEquals("MEDIUM", defaults.get("textSize").asText());
        assertTrue(defaults.get("ttsEnabled").asBoolean());
        assertFalse(defaults.get("largeText").asBoolean());
        assertFalse(defaults.get("reduceMotion").asBoolean());
        assertTrue(defaults.get("goalSkill").isNull());
        assertTrue(defaults.get("goalLevel").isNull());
        assertTrue(defaults.get("version").asInt() > version);
    }

    @Test void resetProgressClearsResultsAndRejectsOldRetries() throws Exception {
        String owner = newParent();
        String id = mapper.readTree(send("POST", "/api/profiles", owner, Map.of("name", "Tiến độ"), 201)).get("id").asText();
        var lesson = catalog.activeLessons().get(0);
        var old = request(lesson, UUID.randomUUID(), true);
        post(id, owner, old, 200);
        String path = "/api/profiles/" + id + "/progress";
        send("DELETE", path, "other-parent", null, 403);
        send("DELETE", path, owner, null, 204);
        send("DELETE", path, owner, null, 204);
        var reset = mapper.readTree(send("GET", path, owner, null, 200));
        assertEquals(0, reset.get("completedActivities").asLong());
        assertEquals(0, reset.get("allAnswers").asInt());
        assertTrue(reset.get("recentSubmissions").isEmpty());
        post(id, owner, old, 409);
        var fresh = request(lesson, UUID.randomUUID(), true);
        post(id, owner, fresh, 200);
        assertEquals(1, submissions.countByProfileId(id));
        send("DELETE", "/api/profiles/" + id, owner, null, 204);
        send("DELETE", "/api/profiles/" + id + "/purge", owner, null, 204);
        assertEquals(0, submissions.countRetiredRequest(id, old.requestId().toString()));
    }

    @Test void resetProgressReturnsPracticeLessonsToDraftForOnlyTheSelectedProfile() throws Exception {
        String owner = newParent();
        String profile = mapper.readTree(send("POST", "/api/profiles", owner, Map.of("name", "Meow"), 201)).path("id").asText();
        String sibling = mapper.readTree(send("POST", "/api/profiles", owner, Map.of("name", "Bạn khác"), 201)).path("id").asText();
        String base = "/api/profiles/" + profile;
        String lessonsUrl = base + "/practice-lessons";
        String siblingLessons = "/api/profiles/" + sibling + "/practice-lessons";
        var input = new PracticeLessonService.Input(UUID.randomUUID(), "Mèo Mướp",
            "Na cho mèo Mướp uống nước.", "Ai cho Mướp uống nước?", List.of("Tí", "Na", "Bà"), 1);
        var second = new PracticeLessonService.Input(UUID.randomUUID(), input.title(), input.passage(),
            input.question(), input.options(), 1);
        var finished = mapper.readTree(send("POST", lessonsUrl, owner, input, 201));
        var waiting = mapper.readTree(send("POST", lessonsUrl, owner, second, 201));
        send("POST", siblingLessons, owner, input, 201);
        String lessonId = finished.path("id").asText();
        var submission = new LearningService.SubmitRequest(UUID.randomUUID(), lessonId, LearningService.Mode.TEXT,
            LearningService.Assistance.NONE, List.of(new LearningService.Choice(
                finished.path("questions").get(0).path("id").asText(), 1, 1)));
        post(profile, owner, submission, 200);
        send("DELETE", base + "/progress", owner, null, 204);
        send("DELETE", base + "/progress", owner, null, 204);

        assertTrue(mapper.readTree(send("GET", lessonsUrl, owner, null, 200)).isEmpty());
        assertTrue(mapper.readTree(send("GET", base + "/progress", owner, null, 200)).path("lessons").isEmpty());
        assertEquals("ASSIGNED", mapper.readTree(send("GET", siblingLessons, owner, null, 200)).get(0).path("status").asText());
        var drafts = mapper.readTree(send("GET", lessonsUrl + "?authoring=true", owner, null, 200));
        assertEquals(2, drafts.size());
        for (var draft : drafts) {
            assertEquals("DRAFT", draft.path("status").asText());
            assertFalse(draft.hasNonNull("assignedAt"));
            assertEquals(input.passage(), draft.path("content").asText());
        }
        post(profile, owner, submission, 409);
        assertEquals(lessonId, mapper.readTree(send("POST", lessonsUrl, owner, input, 201)).path("id").asText());
        var reassigned = mapper.readTree(send("POST", lessonsUrl + "/" + lessonId + "/assign", owner, null, 200));
        assertEquals("ASSIGNED", reassigned.path("status").asText());
        assertTrue(reassigned.hasNonNull("assignedAt"));
        assertNotEquals(waiting.path("id").asText(), reassigned.path("id").asText());
    }

    @Test void parentCanCreateAndAssignAPracticeLessonToOneProfile() throws Exception {
        String user = newParent();
        String profileId = mapper.readTree(send("POST", "/api/profiles", user, Map.of("name", "Bé Na"), 201)).get("id").asText();
        String siblingId = mapper.readTree(send("POST", "/api/profiles", user, Map.of("name", "Bé Tí"), 201)).get("id").asText();
        String url = "/api/profiles/" + profileId + "/practice-lessons";
        var input = new PracticeLessonService.Input(UUID.randomUUID(), "  Mèo Mướp  ",
            "Na cho mèo Mướp uống nước.", "Ai cho Mướp uống nước?", List.of("Tí", "Na", "Bà"), 1);

        send("POST", url, "other-parent", input, 403);
        send("POST", url, "teacher", input, 403);
        send("POST", url, user, new PracticeLessonService.Input(UUID.randomUUID(), input.title(), input.passage(),
            input.question(), List.of("Tí", "Tí", "Bà"), 1), 400);
        var created = mapper.readTree(send("POST", url, user, input, 201));
        assertEquals("Mèo Mướp", created.get("title").asText());
        var question = created.get("questions").get(0);
        assertFalse(question.has("correctIndex"));
        assertFalse(question.has("explanation"));
        assertEquals(created, mapper.readTree(send("POST", url, user, input, 201)));
        send("POST", url, user, new PracticeLessonService.Input(input.requestId(), "Tên khác", input.passage(),
            input.question(), input.options(), 1), 409);

        var listed = mapper.readTree(send("GET", url, user, null, 200));
        assertEquals(1, listed.size());
        assertEquals(created, listed.get(0));
        send("GET", url, "other-parent", null, 403);
        assertTrue(mapper.readTree(send("GET", "/api/profiles/" + siblingId + "/practice-lessons", user, null, 200)).isEmpty());

        String lessonId = created.get("id").asText();
        var submission = new LearningService.SubmitRequest(UUID.randomUUID(), lessonId, LearningService.Mode.TEXT,
            LearningService.Assistance.NONE, List.of(new LearningService.Choice(question.get("id").asText(), 1, 1)));
        post(siblingId, user, submission, 404);
        assertEquals(1, mapper.readTree(post(profileId, user, submission, 200)).get("correct").asInt());
        var progress = mapper.readTree(send("GET", "/api/profiles/" + profileId + "/progress", user, null, 200));
        assertEquals(lessonId, progress.get("lessons").get(0).get("lessonId").asText());
    }

    @Test void pathStateUsesProfileAccessAndReturnsCurrentStateOnConflict() throws Exception {
        String url = "/api/profiles/practice/path-state";
        send("GET", url, "teacher", null, 204);
        send("GET", url, "other-parent", null, 403);
        send("GET", "/api/profiles/missing/path-state", "parent", null, 404);
        var input = new HashMap<String, Object>(Map.of("stateJson", "{\"sessionIndex\":0}", "contentVersion", "demo-1"));
        input.put("version", null);
        send("PUT", url, "teacher", input, 403);
        var created = mapper.readTree(send("PUT", url, "parent", input, 200));
        assertEquals(0, created.path("version").asInt());
        assertEquals(created, mapper.readTree(send("GET", url, "teacher", null, 200)));

        input.put("version", 0);
        input.put("stateJson", "{\"sessionIndex\":1,\"inserted\":[1]}");
        var saved = mapper.readTree(send("PUT", url, "parent", input, 200));
        assertEquals(1, saved.path("version").asInt());
        assertEquals(saved, mapper.readTree(send("PUT", url, "parent", input, 409)).path("current"));
        input.put("version", 1);
        input.put("stateJson", "{\"text\":\"" + "ấ".repeat(90_000) + "\"}");
        assertTrue(mapper.readTree(send("PUT", url, "parent", input, 400)).path("message").asText().contains("256 KB"));
        input.put("stateJson", "{} {}");
        send("PUT", url, "parent", input, 400);
    }

    @Test void pathResultsDeduplicateAndSummarizeWeekAndChapter() throws Exception {
        String user = newParent();
        String profileId = mapper.readTree(send("POST", "/api/profiles", user, Map.of("name", "Bé Na"), 201)).path("id").asText();
        String url = "/api/profiles/" + profileId;
        long today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).toEpochDay();
        send("PUT", url + "/path-state", user, Map.of("stateJson", "{\"sessionIndex\":1,\"inserted\":[1]}", "contentVersion", "demo-1"), 200);
        var yes = pathResult("a", 0, today, "YES", "TONE");
        var help = pathResult("b", 1, today - 6, "HELP", "TONE");
        help.put("sessionBaseNumber", 1);
        help.put("sessionInserted", true);
        help.put("example", "bàn → bán");
        var no = pathResult("c", 1, today, "NO", "TONE");
        no.put("example", "bàn → bán");
        var old = pathResult("d", 8, today - 7, "NO", "RHYME");
        var nextChapter = pathResult("e", 9, today, "YES", null);
        var nextDay = pathResult("f", 0, today + 1, "HELP", "ONSET");
        var batch = List.of(yes, help, no, old, nextChapter, nextDay, yes);
        assertEquals(6, mapper.readTree(send("POST", url + "/path-results", user, batch, 200)).path("inserted").asInt());
        assertEquals(0, mapper.readTree(send("POST", url + "/path-results", user, batch, 200)).path("inserted").asInt());
        send("POST", url + "/path-results", "other-parent", batch, 403);
        send("POST", "/api/profiles/practice/path-results", "teacher", batch, 403);
        send("POST", url + "/path-results", user, List.of(pathResult("skip", 0, today, "SKIP", null)), 400);
        send("POST", url + "/path-results", user, Collections.nCopies(201, yes), 400);

        var week = mapper.readTree(send("GET", url + "/path-summary?scope=WEEK", user, null, 200));
        assertEquals(mapper.valueToTree(Map.of("yes", 2, "help", 1, "no", 1)), week.path("total"));
        var current = week.path("sessions").get(1);
        assertTrue(current.path("current").asBoolean());
        assertEquals("Ôn lại", current.path("label").asText());
        assertEquals(today, current.path("day").asLong());
        assertEquals(1, current.path("help").asInt());
        assertEquals(1, current.path("no").asInt());
        var tone = week.path("errors").get(0);
        assertEquals("TONE", tone.path("type").asText());
        assertEquals(2, tone.path("count").asInt());
        assertEquals(mapper.valueToTree(List.of("bàn → bán")), tone.path("examples"));
        assertEquals(mapper.valueToTree(Map.of("help", 1, "no", 1)), tone.path("observations"));
        assertEquals(mapper.valueToTree(List.of("ONSET", "RHYME", "SENTENCE", "STORY")), week.path("untouchedTypes"));

        var chapter = mapper.readTree(send("GET", url + "/path-summary?scope=CHAPTER&chapter=1", user, null, 200));
        assertEquals(mapper.valueToTree(Map.of("yes", 1, "help", 2, "no", 2)), chapter.path("total"));
        assertEquals(8, chapter.path("sessions").get(2).path("index").asInt());
        assertEquals("TONE", chapter.path("errors").get(0).path("type").asText());
        send("GET", url + "/path-summary?scope=CHAPTER&chapter=2", user, null, 400);
        send("GET", "/api/profiles/practice/path-summary?scope=WEEK", "teacher", null, 200);
        send("GET", url + "/path-summary?scope=WEEK", "other-parent", null, 403);
    }

    @Test void readingSettingsKeepDefaultsAndPreserveNewFieldsForOldClients() throws Exception {
        String user = newParent();
        var profile = mapper.readTree(send("POST", "/api/profiles", user, Map.of("name", "Bé Na", "avatar", "SUN"), 201));
        assertEquals("SUN", profile.path("avatar").asText());
        String url = "/api/profiles/" + profile.path("id").asText() + "/settings";
        var defaults = mapper.readTree(send("GET", url, user, null, 200));
        assertEquals("NORMAL", defaults.path("readingSpeed").asText());
        assertTrue(defaults.path("voice").isNull());
        assertEquals("FULL", defaults.path("sessionLength").asText());
        assertEquals(10, defaults.path("adultUnlockMinutes").asInt());
        var input = settings(false, true, null, null, 0);
        for (var invalid : Map.<String, Object>of("readingSpeed", "RAPID", "voice", "x".repeat(81),
                "sessionLength", "LONG", "adultUnlockMinutes", 10.5).entrySet()) {
            input.put(invalid.getKey(), invalid.getValue());
            assertFalse(mapper.readTree(send("PUT", url, user, input, 400)).path("message").asText().isBlank());
            input.remove(invalid.getKey());
        }
        input.putAll(Map.of("readingSpeed", "SLOW", "voice", "mai_anh", "sessionLength", "SHORT", "adultUnlockMinutes", 30));
        send("PUT", url, user, input, 200);
        var saved = mapper.readTree(send("PUT", url, user, settings(false, true, null, null, 1), 200));
        assertEquals("SLOW", saved.path("readingSpeed").asText());
        assertEquals("mai_anh", saved.path("voice").asText());
        assertEquals("SHORT", saved.path("sessionLength").asText());
        assertEquals(30, saved.path("adultUnlockMinutes").asInt());
        var reset = settings(false, true, null, null, saved.path("version").asInt());
        reset.put("voice", null);
        assertTrue(mapper.readTree(send("PUT", url, user, reset, 200)).path("voice").isNull());
    }

    @Test void practiceLessonSupportsDraftEditingAssignmentAndCompletion() throws Exception {
        String user = newParent();
        String profileId = mapper.readTree(send("POST", "/api/profiles", user, Map.of("name", "Bé Na"), 201)).path("id").asText();
        String teacher = "practice-teacher-" + UUID.randomUUID();
        var teacherAccount = accounts.save(new Account(teacher, encoder.encode("demo12345"), null, Account.TEACHER));
        var schoolClass = classes.save(new SchoolClass("Lớp luyện đọc", teacherAccount.id));
        members.save(new ClassMember(schoolClass.id, profileId));
        String url = "/api/profiles/" + profileId + "/practice-lessons";
        var questions = List.of(
            Map.of("prompt", "Ai tưới cây?", "options", List.of("Na", "Tí"), "correctIndex", 0),
            Map.of("prompt", "Na dùng gì?", "options", List.of("Ca", "Bình", "Xô"), "correctIndex", 1));
        var input = Map.of("requestId", UUID.randomUUID(), "title", "Tưới cây", "passage", "Na tưới cây bằng bình.",
            "questions", questions, "status", "DRAFT", "focusTag", "TONE");
        var draft = mapper.readTree(send("POST", url, user, input, 201));
        assertEquals("DRAFT", draft.path("status").asText());
        assertTrue(draft.path("assignedAt").isNull());
        assertEquals(2, draft.path("questions").size());
        assertFalse(draft.path("questions").get(0).has("correctIndex"));
        var authoring = mapper.readTree(send("GET", url + "?authoring=true", user, null, 200));
        assertEquals(0, authoring.get(0).path("questions").get(0).path("correctIndex").asInt(-1));
        assertTrue(mapper.readTree(send("GET", url, teacher, null, 200)).isEmpty());

        String lessonId = draft.path("id").asText();
        String lessonUrl = url + "/" + lessonId;
        send("PUT", lessonUrl, teacher, Map.of("status", "ASSIGNED"), 403);
        send("POST", lessonUrl + "/assign", teacher, null, 403);
        send("POST", lessonUrl + "/assign", "other-parent", null, 403);
        send("PUT", lessonUrl, user, Map.of("title", "x".repeat(61)), 400);
        send("PUT", lessonUrl, user, Map.of("questions", List.of(
            Map.of("prompt", "Câu hỏi", "options", List.of("A", "B"), "correctIndex", 2))), 400);
        var edited = mapper.readTree(send("PUT", lessonUrl, user, Map.of("passage", "Na tưới cây bằng bình màu xanh."), 200));
        assertEquals(2, edited.path("questions").get(0).path("version").asInt());
        var assigned = mapper.readTree(send("POST", lessonUrl + "/assign", user, null, 200));
        assertEquals("ASSIGNED", assigned.path("status").asText());
        assertTrue(assigned.path("assignedAt").isTextual());
        assertEquals(assigned, mapper.readTree(send("POST", lessonUrl + "/assign", user, null, 200)));
        assertEquals(assigned, mapper.readTree(send("GET", url, teacher, null, 200)).get(0));

        var first = assigned.path("questions").get(0);
        var second = assigned.path("questions").get(1);
        var submission = new LearningService.SubmitRequest(UUID.randomUUID(), lessonId, LearningService.Mode.TEXT,
            LearningService.Assistance.NONE, List.of(new LearningService.Choice(first.path("id").asText(), 2, 0),
                new LearningService.Choice(second.path("id").asText(), 2, 1)));
        assertEquals(2, mapper.readTree(post(profileId, user, submission, 200)).path("correct").asInt());
        assertEquals("DONE", mapper.readTree(send("GET", url, user, null, 200)).get(0).path("status").asText());
    }

    private Map<String, Object> pathResult(String id, int sessionIndex, long day, String observation, String errorType) {
        var result = new HashMap<String, Object>(Map.of("clientId", id, "itemId", "an", "sessionIndex", sessionIndex,
            "day", day, "step", "FOCUS", "strand", "M1", "observation", observation, "transfer", false));
        result.put("errorType", errorType);
        return result;
    }

    private String newParent() {
        String username = "creator-" + UUID.randomUUID();
        accounts.save(new Account(username, encoder.encode("demo12345"), null, Account.PARENT));
        return username;
    }
    private Map<String, Object> settings(boolean largeText, boolean tts, String skill, String level, int version) {
        var body = new HashMap<String, Object>(Map.of("largeText", largeText, "ttsEnabled", tts, "version", version));
        body.put("goalSkill", skill); body.put("goalLevel", level);
        return body;
    }
    private String send(String method, String url, String user, Object body, int status) throws Exception {
        var builder = org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request(org.springframework.http.HttpMethod.valueOf(method), url)
            .with(httpBasic(user, "demo12345"));
        if (body != null) builder.contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(body));
        return mvc.perform(builder).andExpect(status().is(status)).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
    }
    private LearningService.SubmitRequest request(Catalog.Lesson lesson, UUID id, boolean correct) {
        return new LearningService.SubmitRequest(id, lesson.id(), LearningService.Mode.TEXT, LearningService.Assistance.NONE,
            lesson.questions().stream().map(q -> new LearningService.Choice(q.id(), q.version(), correct ? q.correctIndex() : (q.correctIndex() + 1) % q.options().size())).toList());
    }
    private String post(String profile, String user, LearningService.SubmitRequest request, int status) throws Exception {
        return mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/profiles/" + profile + "/submissions")
            .with(httpBasic(user, "demo12345")).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(request)))
            .andExpect(status().is(status)).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
    }
}

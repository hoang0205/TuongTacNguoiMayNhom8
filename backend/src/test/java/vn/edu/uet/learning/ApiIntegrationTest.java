package vn.edu.uet.learning;

import com.fasterxml.jackson.databind.ObjectMapper;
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
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:test;DB_CLOSE_DELAY=-1")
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
        post(profileId, "other-parent", request(catalog.lessons.get(0), UUID.randomUUID(), true), 200);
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
        post("practice", "teacher", request(catalog.lessons.get(0), UUID.randomUUID(), true), 403);
        assertEquals(before, submissions.countByProfileId("practice"));
        // Parents teach no class: empty list, and another teacher's class is forbidden.
        mvc.perform(get("/api/classes").with(httpBasic("parent", "demo12345"))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/classes/" + classId + "/profiles").with(httpBasic("parent", "demo12345"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/classes/999999/profiles").with(httpBasic("teacher", "demo12345"))).andExpect(status().isNotFound());
    }
    @Test void doesNotLeakAnswerKeys() throws Exception {
        mvc.perform(get("/api/lessons").with(httpBasic("parent", "demo12345")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(12))
            .andExpect(jsonPath("$[0].questions[0].correctIndex").doesNotExist())
            .andExpect(jsonPath("$[0].questions[0].explanation").doesNotExist());
    }
    @Test void seedProfilesDemonstrateAllThreeStates() throws Exception {
        for (var entry : Map.of("new", "INSUFFICIENT_DATA", "practice", "REINFORCE", "advance", "ADVANCE").entrySet()) {
            mvc.perform(get("/api/profiles/" + entry.getKey() + "/progress").with(httpBasic("parent", "demo12345")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.recommendation.type").value(entry.getValue()));
        }
    }
    @Test void submitIsAtomicAndIdempotentAndCannotChangePayload() throws Exception {
        var lesson = catalog.lessons.get(0);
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
    }
    @Test void invalidAndForbiddenSubmissionsCannotWrite() throws Exception {
        var lesson = catalog.lessons.get(0);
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
        var request = request(catalog.lessons.get(0), UUID.randomUUID(), true);
        var first = java.util.concurrent.CompletableFuture.supplyAsync(() -> service.submit(profileId, "other-parent", request));
        var retry = java.util.concurrent.CompletableFuture.supplyAsync(() -> service.submit(profileId, "other-parent", request));
        assertEquals(first.get(10, java.util.concurrent.TimeUnit.SECONDS), retry.get(10, java.util.concurrent.TimeUnit.SECONDS));
        assertEquals(1, submissions.countByProfileId(profileId));
        assertEquals(3, answers.findByProfileIdOrderByCreatedAtAscIdAsc(profileId).size());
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

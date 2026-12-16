package vn.edu.uet.learning;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Transactional
class AiCoachIntegrationTest extends ManagementApiTest {
    private static final String ROOT = "/api/profiles/new/";
    private static final String DRAFTS = ROOT + "ai/practice-drafts";
    private final RequestPostProcessor parent = httpBasic("parent", "demo12345");
    @Autowired PracticeLessonRepository lessons;

    @Test void adviceExcludesOldObservationsAndUsesEvidenceRatherThanRawFrequency() throws Exception {
        String advice = ROOT + "ai/advice";
        mvc.perform(get(advice).with(parent)).andExpect(status().isOk())
            .andExpect(jsonPath("$.topic").isEmpty()).andExpect(jsonPath("$.examples").isEmpty());

        long today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).toEpochDay();
        byte[] data = mapper.writeValueAsBytes(List.of(
            observation("a", "TONE", "HELP", today, "cá"),
            observation("b", "TONE", "HELP", today, "cá"),
            observation("c", "TONE", "HELP", today, "cá"),
            observation("d", "TONE", "HELP", today, "cá"),
            observation("e", "RHYME", "NO", today - 6, "khăn len"),
            observation("f", "RHYME", "NO", today - 6, "khăn len"),
            observation("g", "RHYME", "NO", today, "khăn len"),
            observation("h", "TONE", "NO", today - 7, "cũ")));
        mvc.perform(post(ROOT + "path-results").with(parent).contentType(APPLICATION_JSON).content(data))
            .andExpect(status().isOk()).andExpect(jsonPath("$.inserted").value(8));
        mvc.perform(get(advice).with(parent)).andExpect(status().isOk())
            .andExpect(jsonPath("$.topic").value("RHYME")).andExpect(jsonPath("$.focusTag").value("Vần"))
            .andExpect(jsonPath("$.help").value(4)).andExpect(jsonPath("$.no").value(3))
            .andExpect(jsonPath("$.examples[0]").value("khăn len"));

        mvc.perform(post(DRAFTS).with(parent).contentType(APPLICATION_JSON).content(draft(UUID.randomUUID(), 3)))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.title").value("Chiếc khăn len"));
    }

    @Test void onlyCaregiversMayAskForAdviceAndGenerate() throws Exception {
        for (String user : List.of("teacher", "other-parent")) {
            var auth = httpBasic(user, "demo12345");
            mvc.perform(get("/api/profiles/practice/ai/advice").with(auth)).andExpect(status().isForbidden());
            mvc.perform(post("/api/profiles/practice/ai/practice-drafts").with(auth)
                .contentType(APPLICATION_JSON).content(draft(UUID.randomUUID(), 2))).andExpect(status().isForbidden());
        }
        mvc.perform(get(ROOT + "ai/advice")).andExpect(status().isUnauthorized());
    }

    @Test void inputLimitsDuplicateRequestsAndHiddenDrafts() throws Exception {
        UUID request = UUID.randomUUID();
        for (int count : List.of(-1, 0, 4)) {
            mvc.perform(post(DRAFTS).with(parent).contentType(APPLICATION_JSON).content(draft(request, count)))
                .andExpect(status().isBadRequest());
        }
        mvc.perform(post(DRAFTS).with(parent).contentType(APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest());
        String id = generate(request);
        assertEquals(id, generate(request));
        mvc.perform(post(DRAFTS).with(parent).contentType(APPLICATION_JSON).content(draft(request, 1)))
            .andExpect(status().isConflict());
        String url = ROOT + "practice-lessons/" + id;
        mvc.perform(get(url).with(parent)).andExpect(status().isNotFound());
        mvc.perform(get(url + "/hints").with(parent)).andExpect(status().isNotFound());
        mvc.perform(get(url).with(parent).param("authoring","true")).andExpect(status().isOk())
            .andExpect(jsonPath("$.questions[0].correctIndex").isNumber());
    }

    @Test void assignmentNeedsCurrentVersionAndPreservesApprovedHintsWithoutAnswerKeys() throws Exception {
        String id = generate(UUID.randomUUID());
        String url = ROOT + "practice-lessons/" + id;
        mvc.perform(post(url + "/assign").with(parent)).andExpect(status().isConflict());
        for (String status : List.of("ASSIGNED", "DONE")) {
            mvc.perform(put(url).with(parent).contentType(APPLICATION_JSON)
                .content(mapper.writeValueAsBytes(Map.of("status", status)))).andExpect(status().isConflict());
        }
        byte[] edit = mapper.writeValueAsBytes(Map.of("passage","Bé ăn táo. Ba đọc sách.",
            "questions", List.of(Map.of("prompt", "Ba đọc gì?", "options", List.of("sách","báo"), "correctIndex",0))));
        var preview = mvc.perform(put(url).with(parent).contentType(APPLICATION_JSON).content(edit))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DRAFT"))
            .andExpect(jsonPath("$.questions[0].version").value(2))
            .andReturn().getResponse().getContentAsByteArray();
        var expected = mapper.readTree(preview).at("/questions/0/hints");
        assertTrue(expected.get(2).asText().contains("thứ 2"));
        mvc.perform(post(url + "/assign").with(parent).param("reviewedVersion","1")).andExpect(status().isConflict());
        mvc.perform(post(url + "/assign").with(parent).param("reviewedVersion","2"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ASSIGNED"))
            .andExpect(jsonPath("$.questions[0].correctIndex").doesNotExist());
        var saved = lessons.findById(id).orElseThrow();
        assertEquals(2, saved.reviewedVersion);
        assertEquals("parent", saved.reviewedBy);
        assertNotNull(saved.reviewedAt);
        for (String endpoint : List.of(url, url + "/hints")) {
            var publicView = mvc.perform(get(endpoint).with(parent)).andExpect(status().isOk())
                .andExpect(jsonPath("$.questions[0].correctIndex").doesNotExist())
                .andReturn().getResponse().getContentAsByteArray();
            assertEquals(expected, mapper.readTree(publicView).at("/questions/0/hints"));
            mvc.perform(get(endpoint).with(httpBasic("other-parent","demo12345"))).andExpect(status().isForbidden());
            mvc.perform(get(endpoint.replace("/new/","/practice/")).with(parent)).andExpect(status().isNotFound());
        }
        mvc.perform(put(url).with(parent).contentType(APPLICATION_JSON).content("{\"title\":\"Bài đã sửa\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DRAFT"));
        assertNull(lessons.findById(id).orElseThrow().reviewedAt);
        mvc.perform(get(url + "/hints").with(parent)).andExpect(status().isNotFound());
        mvc.perform(post(url + "/assign").with(parent).param("reviewedVersion","2")).andExpect(status().isConflict());
    }

    private String generate(UUID requestId) throws Exception {
        var result = mvc.perform(post(DRAFTS).with(parent).contentType(APPLICATION_JSON).content(draft(requestId, 3)))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("DRAFT"))
            .andExpect(jsonPath("$.aiGenerated").value(true)).andExpect(jsonPath("$.questions.length()").value(3))
            .andExpect(jsonPath("$.questions[0].hints.length()").value(3))
            .andExpect(jsonPath("$.questions[0].correctIndex").isNumber()).andReturn().getResponse();
        return mapper.readTree(result.getContentAsByteArray()).get("id").asText();
    }

    private byte[] draft(UUID requestId, int count) throws Exception {
        return mapper.writeValueAsBytes(Map.of("requestId", requestId, "topic", "RHYME", "questionCount", count));
    }

    private PathService.ResultInput observation(String id, String type, String result, long day, String sample) {
        return new PathService.ResultInput(id, "item-" + id, 0, "FOCUS", "M1", result,
            false, type, sample, null, day, 1, false);
    }
}

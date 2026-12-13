package vn.edu.uet.learning;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Transactional
class PracticeLessonDetailIntegrationTest extends ManagementApiTest {
    @Test
    void hidesDraftsAndProtectsAnswerKeysAndProfileScope() throws Exception {
        var parent = httpBasic("parent", "demo12345");
        var teacher = httpBasic("teacher", "demo12345");
        String collection = "/api/profiles/practice/practice-lessons";
        byte[] input = mapper.writeValueAsBytes(Map.of(
            "requestId", UUID.randomUUID(), "title", "Tưới cây", "passage", "Na tưới cây.",
            "question", "Ai tưới cây?", "options", List.of("Na", "Tí"), "correctIndex", 0, "status", "DRAFT"));
        var response = mvc.perform(post(collection).with(parent).contentType(MediaType.APPLICATION_JSON).content(input))
            .andExpect(status().isCreated()).andReturn().getResponse();
        String id = mapper.readTree(response.getContentAsByteArray()).path("id").asText();
        String detail = collection + "/" + id;

        mvc.perform(get(detail).with(parent)).andExpect(status().isNotFound());
        mvc.perform(get(detail).with(teacher)).andExpect(status().isNotFound());
        mvc.perform(get(detail).with(parent).param("authoring", "true")).andExpect(status().isOk())
            .andExpect(jsonPath("$.questions[0].correctIndex").value(0));
        mvc.perform(get(detail).with(teacher).param("authoring", "true")).andExpect(status().isForbidden());
        mvc.perform(get(detail).with(httpBasic("other-parent", "demo12345"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/profiles/advance/practice-lessons/" + id).with(parent)).andExpect(status().isNotFound());

        mvc.perform(post(detail + "/assign").with(parent)).andExpect(status().isOk());
        mvc.perform(get(detail).with(teacher)).andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ASSIGNED"))
            .andExpect(jsonPath("$.assignedAt").isNotEmpty())
            .andExpect(jsonPath("$.questions[0].correctIndex").doesNotExist());
        mvc.perform(get(detail)).andExpect(status().isUnauthorized());
    }
}

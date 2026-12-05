package vn.edu.uet.learning;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CatalogManagementIntegrationTest extends ManagementApiTest {
    @Test
    void managesPublicationAndPreservesHistoricalScoring() throws Exception {
        String id = "quan-tri-hoc-lieu";
        String adminPath = "/api/admin/lessons/" + id;
        String publicPath = "/api/lessons/" + id;
        var parent = httpBasic("parent", "demo12345");
        byte[] create = mapper.writeValueAsBytes(Map.of("id", id, "lesson", lesson("Tên lúc nộp")));
        mvc.perform(post("/api/admin/lessons").with(parent).contentType(MediaType.APPLICATION_JSON).content(create))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/lessons").with(admin()).contentType(MediaType.APPLICATION_JSON).content(create))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.version").value(1));
        mvc.perform(get(publicPath).with(parent)).andExpect(status().isOk())
            .andExpect(jsonPath("$.questions[0].correctIndex").doesNotExist());

        byte[] submitted = mapper.writeValueAsBytes(Map.of("requestId", UUID.randomUUID(), "lessonId", id, "mode", "TEXT",
            "assistance", "NONE", "answers", List.of(Map.of("questionId", id + "-q1", "version", 1, "selectedIndex", 0))));
        mvc.perform(post("/api/profiles/new/submissions").with(parent).contentType(MediaType.APPLICATION_JSON).content(submitted))
            .andExpect(status().isOk()).andExpect(jsonPath("$.correct").value(1));

        byte[] update = mapper.writeValueAsBytes(Map.of("version", 1, "lesson", lesson("Tên sau khi sửa")));
        mvc.perform(put(adminPath).with(admin()).contentType(MediaType.APPLICATION_JSON).content(update))
            .andExpect(status().isOk()).andExpect(jsonPath("$.version").value(2));
        mvc.perform(put(adminPath).with(admin()).contentType(MediaType.APPLICATION_JSON).content(update))
            .andExpect(status().isConflict());
        mvc.perform(get(publicPath).with(parent)).andExpect(jsonPath("$.questions[0].version").value(2));
        mvc.perform(delete(adminPath).queryParam("version", "2").with(admin())).andExpect(status().isNoContent());
        mvc.perform(get(publicPath).with(parent)).andExpect(status().isNotFound());
        mvc.perform(get(adminPath + "/versions/1").with(admin())).andExpect(jsonPath("$.lesson.title").value("Tên lúc nộp"));
        mvc.perform(get("/api/profiles/new/progress").with(parent))
            .andExpect(status().isOk()).andExpect(jsonPath("$.recentSubmissions[0].lessonTitle").value("Tên lúc nộp"));
    }

    private Map<String, Object> lesson(String title) {
        return Map.of("title", title, "skill", "DETAIL", "level", "BASIC", "content", "Bé Lan hái hoa.",
            "questions", List.of(Map.of("prompt", "Ai hái hoa?", "options", List.of("Lan", "Nam"),
                "correctIndex", 0, "explanation", "Lan hái hoa.")));
    }
}

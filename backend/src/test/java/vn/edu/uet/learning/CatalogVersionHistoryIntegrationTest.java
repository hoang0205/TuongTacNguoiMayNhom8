package vn.edu.uet.learning;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Transactional
class CatalogVersionHistoryIntegrationTest extends ManagementApiTest {
    private static final String LESSONS = "/api/admin/lessons";
    @Autowired Catalog catalog;

    @Test
    void listsAllRevisionsIncludingAnArchiveAndRequiresAdmin() throws Exception {
        String id = "catalog-version-history";
        String lesson = LESSONS + "/" + id;
        mvc.perform(post(LESSONS).with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsBytes(Map.of("id", id, "lesson", input("Bản đầu")))))
            .andExpect(status().isCreated());
        update(lesson);
        mvc.perform(delete(lesson).with(admin()).param("version", "2")).andExpect(status().isNoContent());

        mvc.perform(get(lesson + "/versions").with(admin())).andExpect(status().isOk())
            .andExpect(jsonPath("$[*].version").value(contains(3, 2, 1)))
            .andExpect(jsonPath("$[*].archived").value(contains(true, false, false)));
        mvc.perform(get(lesson + "/versions/1").with(admin())).andExpect(status().isOk())
            .andExpect(jsonPath("$.lesson.title").value("Bản đầu"));
        mvc.perform(get(lesson + "/versions").with(httpBasic("parent", "demo12345")))
            .andExpect(status().isForbidden());
        mvc.perform(get(lesson + "/versions")).andExpect(status().isUnauthorized());
        mvc.perform(get(LESSONS + "/no-such-lesson/versions").with(admin())).andExpect(status().isNotFound());
    }

    @Test
    void includesTheBundledEditionBeforeAndAfterAnUpdate() throws Exception {
        String lesson = LESSONS + "/" + catalog.activeLessons().get(0).id();
        mvc.perform(get(lesson + "/versions").with(admin())).andExpect(status().isOk())
            .andExpect(jsonPath("$[*].version").value(contains(1)));
        update(lesson);
        mvc.perform(get(lesson + "/versions").with(admin())).andExpect(status().isOk())
            .andExpect(jsonPath("$[*].version").value(contains(2, 1)));
    }

    private void update(String lessonUrl) throws Exception {
        mvc.perform(put(lessonUrl).with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsBytes(Map.of("version", 1, "lesson", input("Bản cập nhật")))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.version").value(2));
    }

    private Map<String, Object> input(String title) {
        return Map.of("title", title, "skill", "DETAIL", "level", "BASIC", "content", "Bé Lan hái hoa.",
            "questions", List.of(Map.of("prompt", "Ai hái hoa?", "options", List.of("Lan", "Nam"),
                "correctIndex", 0, "explanation", "Lan hái hoa.")));
    }
}

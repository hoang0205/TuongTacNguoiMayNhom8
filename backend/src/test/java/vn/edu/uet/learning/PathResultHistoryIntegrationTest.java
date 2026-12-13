package vn.edu.uet.learning;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Transactional
class PathResultHistoryIntegrationTest extends ManagementApiTest {
    private static final String RESULTS = "/api/profiles/practice/path-results";

    @Test
    void pagesResultsBySessionAndDateAndEnforcesProfileAccess() throws Exception {
        var parent = httpBasic("parent", "demo12345");
        var teacher = httpBasic("teacher", "demo12345");
        byte[] batch = mapper.writeValueAsBytes(List.of(
            result("first", 0, "2025-02-01"), result("second", 0, "2025-02-02"),
            result("another-session", 1, "2025-02-02"), result("another-day", 0, "2025-02-03")));
        mvc.perform(post(RESULTS).with(parent).contentType(MediaType.APPLICATION_JSON).content(batch))
            .andExpect(status().isOk()).andExpect(jsonPath("$.inserted").value(4));

        var request = get(RESULTS).with(teacher).param("sessionIndex", "0")
            .param("from", "2025-02-01").param("to", "2025-02-02").param("size", "1");
        mvc.perform(request).andExpect(status().isOk())
            .andExpect(jsonPath("$.hasNext").value(true))
            .andExpect(jsonPath("$.items[0].clientId").value("second"))
            .andExpect(jsonPath("$.items[0].sessionBaseNumber").value(1))
            .andExpect(jsonPath("$.items[0].sessionInserted").value(false));
        mvc.perform(request.param("page", "1")).andExpect(status().isOk())
            .andExpect(jsonPath("$.hasNext").value(false))
            .andExpect(jsonPath("$.items[0].clientId").value("first"));
        mvc.perform(get(RESULTS).with(parent).param("sessionIndex", "-1")).andExpect(status().isBadRequest());
        mvc.perform(get(RESULTS).with(parent).param("from", "2025-02-03").param("to", "2025-02-02"))
            .andExpect(status().isBadRequest());
        mvc.perform(get(RESULTS).with(httpBasic("other-parent", "demo12345"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/profiles/new/path-results").with(teacher)).andExpect(status().isForbidden());
        mvc.perform(get(RESULTS)).andExpect(status().isUnauthorized());
    }

    private Map<String, Object> result(String clientId, int index, String date) {
        return Map.of("clientId", clientId, "itemId", "an", "sessionIndex", index,
            "sessionBaseNumber", index + 1, "sessionInserted", false, "step", "REVIEW", "strand", "M1",
            "observation", "YES", "transfer", false, "day", LocalDate.parse(date).toEpochDay());
    }
}

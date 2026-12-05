package vn.edu.uet.learning;

import org.junit.jupiter.api.Test;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CaregiverManagementIntegrationTest extends ManagementApiTest {
    private static final String BASE = "/api/admin/profiles/private/caregivers";

    @Test
    void checksRoleAndKeepsTheLastCaregiver() throws Exception {
        mvc.perform(get(BASE).with(httpBasic("other-parent", "demo12345"))).andExpect(status().isForbidden());
        mvc.perform(put(BASE + "/" + accountId("teacher")).with(admin())).andExpect(status().isBadRequest());
        mvc.perform(delete(BASE + "/" + accountId("other-parent")).with(admin())).andExpect(status().isConflict());
    }

    @Test
    void linkingAndUnlinkingChangesExistingProfileAccess() throws Exception {
        String link = BASE + "/" + accountId("parent");
        String progress = "/api/profiles/private/progress";
        var parent = httpBasic("parent", "demo12345");
        mvc.perform(get(progress).with(parent)).andExpect(status().isForbidden());
        try {
            mvc.perform(put(link).with(admin())).andExpect(status().isNoContent());
            mvc.perform(put(link).with(admin())).andExpect(status().isNoContent());
            mvc.perform(get(BASE).with(admin())).andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist());
            mvc.perform(get(progress).with(parent)).andExpect(status().isOk());
        } finally {
            mvc.perform(delete(link).with(admin())).andExpect(status().isNoContent());
        }
        mvc.perform(delete(link).with(admin())).andExpect(status().isNoContent());
        mvc.perform(get(progress).with(parent)).andExpect(status().isForbidden());
    }
}

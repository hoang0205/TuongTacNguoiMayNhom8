package vn.edu.uet.learning;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AccountManagementIntegrationTest extends ManagementApiTest {
    private static final String BASE = "/api/admin/accounts";
    private static final String PASSWORD = "managed-test-password";

    @Test
    void restrictsAccountAdministrationAndProtectsAssignedTeachers() throws Exception {
        mvc.perform(get(BASE).with(httpBasic("parent", "demo12345"))).andExpect(status().isForbidden());
        mvc.perform(post(BASE).with(admin()).contentType(MediaType.APPLICATION_JSON).content(input("extra-admin", "ADMIN")))
            .andExpect(status().isBadRequest());
        mvc.perform(patch(BASE + "/" + accountId("teacher")).with(admin())
                .contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":false}"))
            .andExpect(status().isConflict());
    }

    @Test
    void createsRenamesDisablesAndReenablesManagedAccount() throws Exception {
        String username = "managed-parent";
        var created = mvc.perform(post(BASE).with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content(input("Managed-Parent", Account.PARENT)))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.username").value(username))
            .andExpect(jsonPath("$.passwordHash").doesNotExist()).andReturn();
        long id = mapper.readTree(created.getResponse().getContentAsByteArray()).path("id").asLong();
        String path = BASE + "/" + id;
        var auth = httpBasic(username, PASSWORD);
        try {
            mvc.perform(post(BASE).with(admin()).contentType(MediaType.APPLICATION_JSON).content(input(username, Account.PARENT)))
                .andExpect(status().isConflict());
            mvc.perform(get(BASE).with(admin())).andExpect(jsonPath("$[?(@.username == 'managed-parent')]").isNotEmpty());
            mvc.perform(get("/api/me").with(auth)).andExpect(status().isOk());
            mvc.perform(patch(path).with(admin()).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"displayName\":\"Tên mới\",\"enabled\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.enabled").value(false));
            mvc.perform(get("/api/me").with(auth)).andExpect(status().isUnauthorized());
            mvc.perform(get(path).with(admin())).andExpect(jsonPath("$.displayName").value("Tên mới"));
            mvc.perform(patch(path).with(admin()).contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":true}"))
                .andExpect(status().isOk());
            mvc.perform(get("/api/me").with(auth)).andExpect(status().isOk());
        } finally {
            accounts.deleteById(id);
        }
    }

    @Test
    void selfEditAdminResetAndDeleteUseTheCorrectActor() throws Exception {
        String username = "managed-reset-parent";
        mvc.perform(post(BASE).with(admin()).contentType(MediaType.APPLICATION_JSON)
            .content(input(username, Account.PARENT))).andExpect(status().isCreated());
        String path = BASE + "/" + accountId(username);
        var auth = httpBasic(username, PASSWORD);
        mvc.perform(patch("/api/me").with(auth).contentType(MediaType.APPLICATION_JSON)
            .content(mapper.writeValueAsBytes(Map.of("displayName", "Tên cá nhân"))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.displayName").value("Tên cá nhân"));
        byte[] reset = mapper.writeValueAsBytes(Map.of("newPassword", "replacement-password"));
        mvc.perform(put(path + "/password").with(auth).contentType(MediaType.APPLICATION_JSON).content(reset))
            .andExpect(status().isForbidden());
        mvc.perform(put(path + "/password").with(admin()).contentType(MediaType.APPLICATION_JSON).content(reset))
            .andExpect(status().isNoContent());
        mvc.perform(get("/api/me").with(auth)).andExpect(status().isUnauthorized());
        var newAuth = httpBasic(username, "replacement-password");
        mvc.perform(get("/api/me").with(newAuth)).andExpect(status().isOk());
        mvc.perform(delete(path).with(admin())).andExpect(status().isNoContent());
        mvc.perform(get("/api/me").with(newAuth)).andExpect(status().isUnauthorized());
    }

    private byte[] input(String username, String role) throws Exception {
        return mapper.writeValueAsBytes(Map.of("username", username, "password", PASSWORD, "displayName", "Tên thử", "role", role));
    }
}

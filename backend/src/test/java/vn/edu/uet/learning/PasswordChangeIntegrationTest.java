package vn.edu.uet.learning;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PasswordChangeIntegrationTest extends ManagementApiTest {
    private static final String URL = "/api/me/password";
    @Autowired PasswordEncoder encoder;

    @Test
    void requiresCurrentPasswordAndReplacesLoginCredential() throws Exception {
        String name = "password-change-parent";
        String oldPassword = "old-password-for-test";
        String newPassword = "new-password-for-test";
        Account account = accounts.save(new Account(name, encoder.encode(oldPassword), "Phụ huynh thử", Account.PARENT));
        var auth = httpBasic(name, oldPassword);
        try {
            mvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content(input(oldPassword, newPassword)))
                .andExpect(status().isUnauthorized());
            mvc.perform(put(URL).with(auth).contentType(MediaType.APPLICATION_JSON).content(input("wrong", newPassword)))
                .andExpect(status().isBadRequest());
            mvc.perform(put(URL).with(auth).contentType(MediaType.APPLICATION_JSON).content(input(oldPassword, "short")))
                .andExpect(status().isBadRequest());
            mvc.perform(put(URL).with(auth).contentType(MediaType.APPLICATION_JSON).content(input(oldPassword, newPassword)))
                .andExpect(status().isNoContent());
            mvc.perform(get("/api/me").with(auth)).andExpect(status().isUnauthorized());
            mvc.perform(get("/api/me").with(httpBasic(name, newPassword))).andExpect(status().isOk());
        } finally {
            accounts.deleteById(account.id);
        }
    }

    private byte[] input(String currentPassword, String newPassword) throws Exception {
        return mapper.writeValueAsBytes(Map.of("currentPassword", currentPassword, "newPassword", newPassword));
    }
}

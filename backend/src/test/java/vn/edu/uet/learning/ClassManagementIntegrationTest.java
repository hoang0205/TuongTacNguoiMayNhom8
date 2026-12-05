package vn.edu.uet.learning;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ClassManagementIntegrationTest extends ManagementApiTest {
    private static final String BASE = "/api/admin/classes";

    @Test
    void requiresAdminAndRejectsNonTeachers() throws Exception {
        mvc.perform(get(BASE)).andExpect(status().isUnauthorized());
        mvc.perform(get(BASE).with(httpBasic("teacher", "demo12345"))).andExpect(status().isForbidden());
        mvc.perform(post(BASE).with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content(input("Lớp quản trị", accountId("parent"))))
            .andExpect(status().isBadRequest());
    }

    @Test
    void managesClassesAndChangesTeacherAccess() throws Exception {
        long teacher = accountId("teacher");
        var created = mvc.perform(post(BASE).with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content(input("Lớp CRUD", teacher)))
            .andExpect(status().isCreated()).andReturn();
        long id = mapper.readTree(created.getResponse().getContentAsByteArray()).path("id").asLong();
        String path = BASE + "/" + id;
        String member = path + "/profiles/private";
        try {
            mvc.perform(put(member).with(admin())).andExpect(status().isNoContent());
            mvc.perform(put(member).with(admin())).andExpect(status().isNoContent());
            mvc.perform(get(path).with(admin())).andExpect(jsonPath("$.profileIds.length()").value(1));
            mvc.perform(get("/api/profiles/private/progress").with(httpBasic("teacher", "demo12345")))
                .andExpect(status().isOk());
            mvc.perform(put(path).with(admin()).contentType(MediaType.APPLICATION_JSON)
                    .content(input("Lớp đã đổi tên", teacher)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Lớp đã đổi tên"));
            mvc.perform(delete(member).with(admin())).andExpect(status().isNoContent());
            mvc.perform(get("/api/profiles/private/progress").with(httpBasic("teacher", "demo12345")))
                .andExpect(status().isForbidden());
            mvc.perform(put(member).with(admin())).andExpect(status().isNoContent());
        } finally {
            mvc.perform(delete(path).with(admin())).andExpect(status().isNoContent());
        }
        mvc.perform(get(path).with(admin())).andExpect(status().isNotFound());
    }

    private byte[] input(String name, long teacher) throws Exception {
        return mapper.writeValueAsBytes(Map.of("name", name, "teacherAccountId", teacher));
    }
}

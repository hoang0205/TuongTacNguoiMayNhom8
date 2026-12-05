package vn.edu.uet.learning;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:management;DB_CLOSE_DELAY=-1",
    "app.admin.username=api-admin",
    "app.admin.password=admin-test-password"
})
@AutoConfigureMockMvc
abstract class ManagementApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired AccountRepository accounts;

    RequestPostProcessor admin() { return httpBasic("api-admin", "admin-test-password"); }

    long accountId(String username) { return accounts.findByUsername(username).orElseThrow().id; }
}

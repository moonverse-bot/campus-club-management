package org.example.campusclubmanagement;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * 认证拦截与基础参数校验
 */
class SecurityAndValidationTest extends AbstractIntegrationTest {

    @Test
    void unauthenticatedRequestIsRejected() throws Exception {
        assertThat(httpStatus("/auth/current", null)).isEqualTo(401);

        MvcResult result = raw(post("/clubs"), null, Map.of("clubName", "SEC_CLUB_NO_AUTH", "clubCode", "SECNOAUTH"));
        assertThat(result.getResponse().getStatus()).isEqualTo(401);
    }

    @Test
    void studentCannotCreateClub() throws Exception {
        createUser("t_sec_student", "STUDENT");
        String token = login("t_sec_student");

        JsonNode node = httpPost("/clubs", token, Map.of("clubName", "SEC_CLUB", "clubCode", "SECCLUB"));
        assertThat(code(node)).isEqualTo(403);
    }

    @Test
    void blankClubNameTriggersValidation() throws Exception {
        createUser("t_sec_admin", "SUPER_ADMIN");
        String token = login("t_sec_admin");

        JsonNode node = httpPost("/clubs", token, Map.of("clubName", "   ", "clubCode", "SECBLANK"));
        assertThat(code(node)).isEqualTo(400);
        assertThat(message(node)).contains("社团名称");
    }

    @Test
    void loginWithoutPasswordIsRejectedByValidation() throws Exception {
        JsonNode node = httpPost("/auth/login", null, Map.of("username", "someone"));
        assertThat(code(node)).isEqualTo(400);
        assertThat(message(node)).contains("密码不能为空");
    }
}

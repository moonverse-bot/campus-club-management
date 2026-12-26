package org.example.campusclubmanagement;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * Token 主动失效：退出、禁用、改密后旧 Token 必须立即失效
 */
class TokenInvalidationTest extends AbstractIntegrationTest {

    @Test
    void logoutMakesTokenInvalid() throws Exception {
        createUser("t_logout", "STUDENT");
        String token = login("t_logout");
        assertThat(code(httpGet("/auth/current", token))).isEqualTo(200);

        assertThat(code(httpPost("/auth/logout", token, null))).isEqualTo(200);

        MvcResult afterLogout = raw(get("/auth/current"), token, null);
        assertThat(afterLogout.getResponse().getStatus()).isEqualTo(401);
    }

    @Test
    void disablingAccountInvalidatesToken() throws Exception {
        createUser("t_admin_disable", "SUPER_ADMIN");
        Long targetId = createUser("t_disabled", "PRESIDENT");
        String adminToken = login("t_admin_disable");
        String targetToken = login("t_disabled");
        assertThat(code(httpGet("/auth/current", targetToken))).isEqualTo(200);

        JsonNode updated = httpPut("/users/" + targetId + "/status?status=0", adminToken, null);
        assertThat(code(updated)).isEqualTo(200);

        MvcResult result = raw(get("/auth/current"), targetToken, null);
        assertThat(result.getResponse().getStatus()).isEqualTo(401);
        assertThat(message(body(result))).contains("禁用");
    }

    @Test
    void changingPasswordInvalidatesOldToken() throws Exception {
        createUser("t_pwd_change", "STUDENT");
        String token = login("t_pwd_change");

        JsonNode changed = httpPut("/auth/password", token,
                Map.of("oldPassword", DEFAULT_PASSWORD, "newPassword", "newpass987"));
        assertThat(code(changed)).isEqualTo(200);

        MvcResult result = raw(get("/auth/current"), token, null);
        assertThat(result.getResponse().getStatus()).isEqualTo(401);

        JsonNode oldPasswordLogin = httpPost("/auth/login", null,
                Map.of("username", "t_pwd_change", "password", DEFAULT_PASSWORD));
        assertThat(code(oldPasswordLogin)).isNotEqualTo(200);

        String newToken = login("t_pwd_change", "newpass987");
        assertThat(code(httpGet("/auth/current", newToken))).isEqualTo(200);
    }

    @Test
    void passwordRulesAreEnforced() throws Exception {
        createUser("t_pwd_rules", "STUDENT");
        String token = login("t_pwd_rules");

        JsonNode tooShort = httpPut("/auth/password", token,
                Map.of("oldPassword", DEFAULT_PASSWORD, "newPassword", "123"));
        assertThat(code(tooShort)).isEqualTo(400);

        JsonNode wrongOld = httpPut("/auth/password", token,
                Map.of("oldPassword", "wrong-old-pass", "newPassword", "newpass987"));
        assertThat(message(wrongOld)).contains("原密码");

        JsonNode samePassword = httpPut("/auth/password", token,
                Map.of("oldPassword", DEFAULT_PASSWORD, "newPassword", DEFAULT_PASSWORD));
        assertThat(message(samePassword)).contains("不能与原密码相同");
    }
}

package org.example.campusclubmanagement;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 用户管理数据范围与操作权限
 */
class UserManagementScopeTest extends AbstractIntegrationTest {

    private Long userId(String username) {
        return jdbcTemplate.queryForObject("SELECT id FROM user WHERE username = ?", Long.class, username);
    }

    private JsonNode pageUsers(String token) throws Exception {
        JsonNode resp = httpGet("/users?current=1&size=100", token);
        assertThat(code(resp)).as(message(resp)).isEqualTo(200);
        return resp.path("data");
    }

    private boolean containsUser(JsonNode page, Long id) {
        for (JsonNode record : page.path("records")) {
            if (record.path("id").asLong() == id) {
                return true;
            }
        }
        return false;
    }

    private Map<String, Object> profile(Long id, String nickname) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("id", id);
        payload.put("nickname", nickname);
        return payload;
    }

    @Test
    void superAdminSeesAllRolesBelowSuperAdmin() throws Exception {
        createUser("t_scope_super", "SUPER_ADMIN");
        createUser("t_scope_super_other", "SUPER_ADMIN");
        createUser("t_scope_admin", "ADMIN");
        createUser("t_scope_president", "PRESIDENT");
        createUser("t_scope_student", "STUDENT");
        String token = login("t_scope_super");

        JsonNode page = pageUsers(token);
        assertThat(containsUser(page, userId("t_scope_admin"))).isTrue();
        assertThat(containsUser(page, userId("t_scope_president"))).isTrue();
        assertThat(containsUser(page, userId("t_scope_student"))).isTrue();
        // 仍然看不到其他超级管理员
        assertThat(containsUser(page, userId("t_scope_super_other"))).isFalse();
    }

    @Test
    void superAdminCanManageNormalUsers() throws Exception {
        createUser("t_scope_manage_super", "SUPER_ADMIN");
        createUser("t_scope_manage_student", "STUDENT");
        createUser("t_scope_manage_admin", "ADMIN");
        String token = login("t_scope_manage_super");
        Long studentId = userId("t_scope_manage_student");
        Long adminId = userId("t_scope_manage_admin");

        // 编辑普通学生
        assertThat(code(httpPut("/users", token, profile(studentId, "学生新昵称")))).isEqualTo(200);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT nickname FROM user WHERE id = ?", String.class, studentId)).isEqualTo("学生新昵称");

        // 禁用普通学生
        assertThat(code(httpPut("/users/" + studentId + "/status?status=0", token, null))).isEqualTo(200);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT status FROM user WHERE id = ?", Integer.class, studentId)).isZero();

        // 可以管理管理员级别用户
        assertThat(code(httpPut("/users", token, profile(adminId, "管理员昵称")))).isEqualTo(200);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT nickname FROM user WHERE id = ?", String.class, adminId)).isEqualTo("管理员昵称");

        // 删除普通用户
        assertThat(code(httpDelete("/users/" + adminId, token))).isEqualTo(200);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT deleted FROM user WHERE id = ?", Integer.class, adminId)).isEqualTo(1);
    }

    @Test
    void superAdminCannotManageAnotherSuperAdmin() throws Exception {
        createUser("t_scope_block_super", "SUPER_ADMIN");
        createUser("t_scope_block_other", "SUPER_ADMIN");
        String token = login("t_scope_block_super");
        Long otherId = userId("t_scope_block_other");

        JsonNode update = httpPut("/users", token, profile(otherId, "越权昵称"));
        assertThat(code(update)).isEqualTo(403);
        assertThat(message(update)).contains("同级或上级");

        JsonNode disable = httpPut("/users/" + otherId + "/status?status=0", token, null);
        assertThat(code(disable)).isEqualTo(403);

        JsonNode delete = httpDelete("/users/" + otherId, token);
        assertThat(code(delete)).isEqualTo(403);

        JsonNode detail = httpGet("/users/" + otherId, token);
        assertThat(code(detail)).isEqualTo(403);

        assertThat(jdbcTemplate.queryForObject(
                "SELECT deleted FROM user WHERE id = ?", Integer.class, otherId)).isZero();
    }

    @Test
    void adminScopeUnchanged() throws Exception {
        createUser("t_scope_admin_a", "ADMIN");
        createUser("t_scope_admin_b", "ADMIN");
        createUser("t_scope_admin_target", "STUDENT");
        createUser("t_scope_admin_super", "SUPER_ADMIN");
        String token = login("t_scope_admin_a");

        JsonNode page = pageUsers(token);
        assertThat(containsUser(page, userId("t_scope_admin_target"))).isTrue();
        // 同级管理员、超级管理员都不可见
        assertThat(containsUser(page, userId("t_scope_admin_b"))).isFalse();
        assertThat(containsUser(page, userId("t_scope_admin_super"))).isFalse();

        assertThat(code(httpPut("/users", token, profile(userId("t_scope_admin_b"), "越权")))).isEqualTo(403);
        assertThat(code(httpPut("/users/" + userId("t_scope_admin_b") + "/status?status=0", token, null)))
                .isEqualTo(403);
        assertThat(code(httpDelete("/users/" + userId("t_scope_admin_b"), token))).isEqualTo(403);
    }

    @Test
    void presidentScopeStillLimitedToOwnClub() throws Exception {
        createUser("t_scope_club_president", "PRESIDENT");
        createUser("t_scope_club_member", "STUDENT");
        createUser("t_scope_club_outsider", "STUDENT");
        Long clubId = createClub("SCOPE_CLUB", "SCOPE_CLUB");
        addMember(clubId, userId("t_scope_club_president"), "president");
        addMember(clubId, userId("t_scope_club_member"), "member");
        String token = login("t_scope_club_president");

        JsonNode page = pageUsers(token);
        assertThat(containsUser(page, userId("t_scope_club_member"))).isTrue();
        assertThat(containsUser(page, userId("t_scope_club_outsider"))).isFalse();

        JsonNode denied = httpPut("/users", token, profile(userId("t_scope_club_outsider"), "越权"));
        assertThat(code(denied)).isEqualTo(403);
        assertThat(message(denied)).contains("本社团");
    }
}

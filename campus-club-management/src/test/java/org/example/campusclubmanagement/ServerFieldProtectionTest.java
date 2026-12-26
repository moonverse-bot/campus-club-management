package org.example.campusclubmanagement;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 请求 DTO 不接受服务端字段：伪造字段必须被忽略
 */
class ServerFieldProtectionTest extends AbstractIntegrationTest {

    @Test
    void clubCreateIgnoresStatisticFields() throws Exception {
        createUser("t_protect_admin", "SUPER_ADMIN");
        String adminToken = login("t_protect_admin");

        JsonNode created = httpPost("/clubs", adminToken,
                Map.of("clubName", "PROTECT_CLUB", "clubCode", "PROTECT", "memberCount", 999, "deleted", 1, "presidentId", 1));
        assertThat(code(created)).isEqualTo(200);

        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT member_count, president_id FROM club WHERE club_name = 'PROTECT_CLUB'");
        assertThat(((Number) row.get("member_count")).intValue()).isZero();
        assertThat(row.get("president_id")).isNull();

        JsonNode detail = httpGet("/clubs/" + jdbcTemplate.queryForObject(
                "SELECT id FROM club WHERE club_name = 'PROTECT_CLUB'", Long.class), adminToken).path("data");
        assertThat(detail.has("deleted")).isFalse();
    }

    @Test
    void userUpdateCannotChangePasswordOrStatus() throws Exception {
        Long adminId = createUser("t_protect_user", "SUPER_ADMIN");
        String adminToken = login("t_protect_user");
        String passwordBefore = jdbcTemplate.queryForObject(
                "SELECT password FROM `user` WHERE id = ?", String.class, adminId);

        JsonNode updated = httpPut("/users", adminToken,
                Map.of("id", adminId, "password", "hacked123", "status", 0, "username", "hacked"));
        assertThat(code(updated)).isEqualTo(200);

        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT username, password, status FROM `user` WHERE id = ?", adminId);
        assertThat(row.get("username")).isEqualTo("t_protect_user");
        assertThat(row.get("password")).isEqualTo(passwordBefore);
        assertThat(((Number) row.get("status")).intValue()).isEqualTo(1);
    }

    @Test
    void activityCreateIgnoresApprovalFields() throws Exception {
        Long clubId = createClub("PROTECT_ACT_CLUB", "PROTACT");
        Long presidentId = createUser("t_protect_president", "PRESIDENT");
        addMember(clubId, presidentId, "president");
        String presidentToken = login("t_protect_president");

        LocalDateTime startTime = LocalDateTime.now().plusDays(2).withNano(0);
        Map<String, Object> payload = new HashMap<>();
        payload.put("clubId", clubId);
        payload.put("title", "protect activity");
        payload.put("startTime", startTime.toString());
        payload.put("endTime", startTime.plusHours(1).toString());
        payload.put("maxParticipants", 10);
        payload.put("status", 2);
        payload.put("approvalStatus", 0);
        payload.put("currentParticipants", 50);
        payload.put("organizerId", 1);
        payload.put("reviewerId", 1);
        payload.put("reviewRemark", "forged");

        assertThat(code(httpPost("/activities", presidentToken, payload))).isEqualTo(200);

        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT approval_status, current_participants, organizer_id, reviewer_id, review_remark "
                        + "FROM activity WHERE title = 'protect activity'");
        // 社长发布默认审批通过，组织者为当前用户，其余审批字段由服务端维护
        assertThat(((Number) row.get("approval_status")).intValue()).isEqualTo(1);
        assertThat(((Number) row.get("current_participants")).intValue()).isZero();
        assertThat(((Number) row.get("organizer_id")).longValue()).isEqualTo(presidentId);
        assertThat(row.get("reviewer_id")).isNull();
        assertThat(row.get("review_remark")).isNull();
    }
}

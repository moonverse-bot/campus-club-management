package org.example.campusclubmanagement;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * 活动审批流转与报名人数上限
 */
class ActivityApprovalTest extends AbstractIntegrationTest {

    @Test
    void activityApprovalAndCapacityFlow() throws Exception {
        Long clubId = createClub("ACT_CLUB", "ACTCLUB");
        Long ministerId = createUser("t_act_minister", "MINISTER");
        addMember(clubId, ministerId, "minister");
        createUser("t_act_admin", "SUPER_ADMIN");
        Long firstStudentId = createUser("t_act_student_1", "STUDENT");
        Long secondStudentId = createUser("t_act_student_2", "STUDENT");

        String ministerToken = login("t_act_minister");
        String adminToken = login("t_act_admin");
        String firstStudentToken = login("t_act_student_1");
        String secondStudentToken = login("t_act_student_2");

        LocalDateTime startTime = LocalDateTime.now().plusDays(1).withNano(0);
        Map<String, Object> payload = new HashMap<>();
        payload.put("clubId", clubId);
        payload.put("title", "capacity test activity");
        payload.put("content", "content");
        payload.put("location", "room 101");
        payload.put("startTime", startTime.toString());
        payload.put("endTime", startTime.plusHours(2).toString());
        payload.put("maxParticipants", 1);
        payload.put("status", 2);
        // 客户端伪造的服务端字段，应被忽略
        payload.put("approvalStatus", 1);
        payload.put("currentParticipants", 99);
        payload.put("organizerId", 1);

        assertThat(code(httpPost("/activities", ministerToken, payload))).isEqualTo(200);

        Long activityId = jdbcTemplate.queryForObject(
                "SELECT id FROM activity WHERE title = 'capacity test activity'", Long.class);
        Map<String, Object> activityRow = jdbcTemplate.queryForMap(
                "SELECT approval_status, current_participants, organizer_id FROM activity WHERE id = ?", activityId);
        assertThat(((Number) activityRow.get("approval_status")).intValue()).isZero();
        assertThat(((Number) activityRow.get("current_participants")).intValue()).isZero();
        assertThat(((Number) activityRow.get("organizer_id")).longValue()).isEqualTo(ministerId);

        // 未审批通过的活动对普通学生不可见
        MvcResult hidden = raw(get("/activities/" + activityId), firstStudentToken, null);
        assertThat(code(body(hidden))).isEqualTo(403);

        assertThat(code(httpPut("/activities/" + activityId + "/review", adminToken, Map.of("status", 1)))).isEqualTo(200);
        assertThat(code(httpGet("/activities/" + activityId, firstStudentToken))).isEqualTo(200);

        assertThat(code(httpPost("/activities/" + activityId + "/registrations", firstStudentToken, null))).isEqualTo(200);
        assertThat(code(httpPost("/activities/" + activityId + "/registrations", secondStudentToken, null))).isEqualTo(200);

        Long firstRegistrationId = jdbcTemplate.queryForObject(
                "SELECT id FROM activity_registration WHERE activity_id = ? AND user_id = ?",
                Long.class, activityId, firstStudentId);
        Long secondRegistrationId = jdbcTemplate.queryForObject(
                "SELECT id FROM activity_registration WHERE activity_id = ? AND user_id = ?",
                Long.class, activityId, secondStudentId);

        assertThat(code(httpPut("/activities/registrations/" + firstRegistrationId + "/review",
                ministerToken, Map.of("status", 1)))).isEqualTo(200);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT current_participants FROM activity WHERE id = ?", Integer.class, activityId)).isEqualTo(1);

        // 名额已满，第二个报名不能通过
        JsonNode overflow = httpPut("/activities/registrations/" + secondRegistrationId + "/review",
                ministerToken, Map.of("status", 1));
        assertThat(message(overflow)).contains("已满");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT current_participants FROM activity WHERE id = ?", Integer.class, activityId)).isEqualTo(1);
    }
}

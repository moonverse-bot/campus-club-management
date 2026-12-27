package org.example.campusclubmanagement;

import com.fasterxml.jackson.databind.JsonNode;
import org.example.campusclubmanagement.service.ActivityService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 活动生命周期：状态流转、报名截止、取消活动与取消报名
 */
class ActivityLifecycleTest extends AbstractIntegrationTest {

    @Autowired
    private ActivityService activityService;

    private Long createActivity(String token, Long clubId, String title,
                                LocalDateTime startTime, LocalDateTime endTime,
                                LocalDateTime registrationDeadline) throws Exception {
        Map<String, Object> payload = new HashMap<>();
        payload.put("clubId", clubId);
        payload.put("title", title);
        payload.put("content", "content");
        payload.put("location", "room 101");
        payload.put("startTime", startTime.toString());
        payload.put("endTime", endTime.toString());
        payload.put("maxParticipants", 10);
        if (registrationDeadline != null) {
            payload.put("registrationDeadline", registrationDeadline.toString());
        }
        JsonNode resp = httpPost("/activities", token, payload);
        assertThat(code(resp)).as(message(resp)).isEqualTo(200);
        return jdbcTemplate.queryForObject("SELECT id FROM activity WHERE title = ?", Long.class, title);
    }

    private void updateActivity(String token, Long activityId, Long clubId, String title,
                                LocalDateTime startTime, LocalDateTime endTime,
                                LocalDateTime registrationDeadline) throws Exception {
        Map<String, Object> payload = new HashMap<>();
        payload.put("id", activityId);
        payload.put("clubId", clubId);
        payload.put("title", title);
        payload.put("startTime", startTime.toString());
        payload.put("endTime", endTime.toString());
        if (registrationDeadline != null) {
            payload.put("registrationDeadline", registrationDeadline.toString());
        }
        JsonNode resp = httpPut("/activities", token, payload);
        assertThat(code(resp)).as(message(resp)).isEqualTo(200);
    }

    private Integer activityStatus(Long activityId) {
        return jdbcTemplate.queryForObject("SELECT status FROM activity WHERE id = ?", Integer.class, activityId);
    }

    private LocalDateTime baseTime() {
        return LocalDateTime.now().withNano(0);
    }

    @Test
    void createAndUpdateComputeStatus() throws Exception {
        Long clubId = createClub("LC_CLUB_STATUS", "LCSTATUS");
        Long presidentId = createUser("t_lc_president_status");
        addMember(clubId, presidentId, "president");
        String presidentToken = login("t_lc_president_status");
        LocalDateTime now = baseTime();

        // 客户端伪造 status=0，服务端按开始时间计算为未开始
        Map<String, Object> payload = new HashMap<>();
        payload.put("clubId", clubId);
        payload.put("title", "lifecycle future activity");
        payload.put("content", "content");
        payload.put("location", "room 102");
        payload.put("startTime", now.plusHours(2).toString());
        payload.put("endTime", now.plusHours(4).toString());
        payload.put("status", 0);
        assertThat(code(httpPost("/activities", presidentToken, payload))).isEqualTo(200);
        Long activityId = jdbcTemplate.queryForObject(
                "SELECT id FROM activity WHERE title = 'lifecycle future activity'", Long.class);
        assertThat(activityStatus(activityId)).isEqualTo(2);

        // 编辑为进行中时间范围，状态自动变为进行中
        updateActivity(presidentToken, activityId, clubId, "lifecycle future activity",
                now.minusHours(1), now.plusHours(1), null);
        assertThat(activityStatus(activityId)).isEqualTo(1);

        // 编辑为已结束时间范围，状态变为已结束
        updateActivity(presidentToken, activityId, clubId, "lifecycle future activity",
                now.minusHours(4), now.minusHours(2), null);
        assertThat(activityStatus(activityId)).isEqualTo(0);

        // 已结束活动不允许再次编辑
        Map<String, Object> endedUpdate = new HashMap<>();
        endedUpdate.put("id", activityId);
        endedUpdate.put("clubId", clubId);
        endedUpdate.put("title", "lifecycle future activity");
        JsonNode resp = httpPut("/activities", presidentToken, endedUpdate);
        assertThat(code(resp)).isEqualTo(500);
        assertThat(message(resp)).contains("已结束的活动不能编辑");
    }

    @Test
    void refreshActivityStatusesByTime() throws Exception {
        Long clubId = createClub("LC_CLUB_REFRESH", "LCREFRESH");
        Long presidentId = createUser("t_lc_president_refresh");
        addMember(clubId, presidentId, "president");
        String presidentToken = login("t_lc_president_refresh");
        LocalDateTime now = baseTime();

        Long toEnd = createActivity(presidentToken, clubId, "lifecycle refresh end",
                now.plusHours(2), now.plusHours(4), null);
        Long toStart = createActivity(presidentToken, clubId, "lifecycle refresh ongoing",
                now.plusHours(2), now.plusHours(4), null);
        Long cancelled = createActivity(presidentToken, clubId, "lifecycle refresh cancelled",
                now.plusHours(2), now.plusHours(4), null);

        jdbcTemplate.update("UPDATE activity SET start_time = ?, end_time = ? WHERE id = ?",
                now.minusHours(4), now.minusHours(2), toEnd);
        jdbcTemplate.update("UPDATE activity SET start_time = ?, end_time = ? WHERE id = ?",
                now.minusMinutes(10), now.plusMinutes(10), toStart);
        jdbcTemplate.update("UPDATE activity SET status = 3, start_time = ?, end_time = ? WHERE id = ?",
                now.minusHours(4), now.minusHours(2), cancelled);

        int updated = activityService.refreshActivityStatuses();
        assertThat(updated).isGreaterThanOrEqualTo(2);
        assertThat(activityStatus(toEnd)).isEqualTo(0);
        assertThat(activityStatus(toStart)).isEqualTo(1);
        // 已取消活动永远保持已取消
        assertThat(activityStatus(cancelled)).isEqualTo(3);
    }

    @Test
    void registrationDeadlineControlsRegistration() throws Exception {
        Long clubId = createClub("LC_CLUB_DEADLINE", "LCDEADLINE");
        Long presidentId = createUser("t_lc_president_deadline");
        addMember(clubId, presidentId, "president");
        createUser("t_lc_student_deadline");
        createUser("t_lc_student_closed");
        String presidentToken = login("t_lc_president_deadline");
        String studentToken = login("t_lc_student_deadline");
        String closedStudentToken = login("t_lc_student_closed");
        LocalDateTime now = baseTime();

        Long openActivity = createActivity(presidentToken, clubId, "lifecycle deadline open",
                now.plusHours(2), now.plusHours(4), now.plusHours(1));
        assertThat(code(httpPost("/activities/" + openActivity + "/registrations", studentToken, null)))
                .isEqualTo(200);
        assertThat(httpGet("/activities/" + openActivity, closedStudentToken)
                .path("data").path("canRegister").asBoolean()).isTrue();

        Long closedActivity = createActivity(presidentToken, clubId, "lifecycle deadline closed",
                now.plusHours(2), now.plusHours(4), now.minusHours(1));
        JsonNode closed = httpPost("/activities/" + closedActivity + "/registrations", closedStudentToken, null);
        assertThat(code(closed)).isEqualTo(500);
        assertThat(message(closed)).contains("报名已截止");
        assertThat(httpGet("/activities/" + closedActivity, closedStudentToken)
                .path("data").path("canRegister").asBoolean()).isFalse();

        // 报名截止时间不能晚于开始时间
        Map<String, Object> invalid = new HashMap<>();
        invalid.put("clubId", clubId);
        invalid.put("title", "lifecycle deadline invalid");
        invalid.put("content", "content");
        invalid.put("location", "room 103");
        invalid.put("startTime", now.plusHours(2).toString());
        invalid.put("endTime", now.plusHours(4).toString());
        invalid.put("registrationDeadline", now.plusHours(3).toString());
        JsonNode resp = httpPost("/activities", presidentToken, invalid);
        assertThat(code(resp)).isEqualTo(500);
        assertThat(message(resp)).contains("报名截止时间不能晚于活动开始时间");
    }

    @Test
    void cancelActivityPermissionAndStatus() throws Exception {
        Long clubId = createClub("LC_CLUB_CANCEL", "LCCANCEL");
        Long otherClubId = createClub("LC_CLUB_OTHER", "LCOTHER");
        Long presidentId = createUser("t_lc_president_cancel");
        addMember(clubId, presidentId, "president");
        Long ministerId = createUser("t_lc_minister_cancel");
        addMember(clubId, ministerId, "minister");
        Long otherMinisterId = createUser("t_lc_other_minister");
        addMember(otherClubId, otherMinisterId, "minister");
        createUser("t_lc_student_cancel");
        createUser("t_lc_student_cancel_2");
        createUser("t_lc_admin_cancel", "ADMIN");

        String presidentToken = login("t_lc_president_cancel");
        String ministerToken = login("t_lc_minister_cancel");
        String otherMinisterToken = login("t_lc_other_minister");
        String studentToken = login("t_lc_student_cancel");
        String adminToken = login("t_lc_admin_cancel");
        LocalDateTime now = baseTime();

        Long activityId = createActivity(presidentToken, clubId, "lifecycle cancel target",
                now.plusHours(2), now.plusHours(4), null);
        // 取消前先产生一条待审核报名
        assertThat(code(httpPost("/activities/" + activityId + "/registrations", studentToken, null)))
                .isEqualTo(200);

        assertThat(code(httpPost("/activities/" + activityId + "/cancel", studentToken,
                Map.of("reason", "个人原因")))).isEqualTo(403);
        assertThat(code(httpPost("/activities/" + activityId + "/cancel", otherMinisterToken,
                Map.of("reason", "越权取消")))).isEqualTo(403);

        JsonNode cancelled = httpPost("/activities/" + activityId + "/cancel", ministerToken,
                Map.of("reason", "天气原因"));
        assertThat(code(cancelled)).as(message(cancelled)).isEqualTo(200);
        assertThat(activityStatus(activityId)).isEqualTo(3);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT cancel_reason FROM activity WHERE id = ?", String.class, activityId))
                .isEqualTo("天气原因");

        // 重复取消
        JsonNode again = httpPost("/activities/" + activityId + "/cancel", presidentToken,
                Map.of("reason", "重复取消"));
        assertThat(code(again)).isEqualTo(500);
        assertThat(message(again)).contains("已取消");

        // 已取消活动不能报名，也不能通过待审核报名
        String newStudentToken = login("t_lc_student_cancel_2");
        JsonNode registerAfterCancel = httpPost("/activities/" + activityId + "/registrations", newStudentToken, null);
        assertThat(code(registerAfterCancel)).isEqualTo(500);
        assertThat(message(registerAfterCancel)).contains("不可报名");

        Long pendingRegistrationId = jdbcTemplate.queryForObject(
                "SELECT id FROM activity_registration WHERE activity_id = ? AND status = 0",
                Long.class, activityId);
        JsonNode approveAfterCancel = httpPut("/activities/registrations/" + pendingRegistrationId + "/review",
                ministerToken, Map.of("status", 1));
        assertThat(code(approveAfterCancel)).isEqualTo(500);
        assertThat(message(approveAfterCancel)).contains("已取消");

        // 系统管理员可以取消，已结束活动不能取消
        Long adminActivity = createActivity(presidentToken, clubId, "lifecycle admin cancel",
                now.plusHours(5), now.plusHours(6), null);
        assertThat(code(httpPost("/activities/" + adminActivity + "/cancel", adminToken,
                Map.of("reason", "管理员取消")))).isEqualTo(200);
        assertThat(activityStatus(adminActivity)).isEqualTo(3);

        Long endedActivity = createActivity(presidentToken, clubId, "lifecycle cancel ended",
                now.minusHours(4), now.minusHours(2), null);
        JsonNode endedCancel = httpPost("/activities/" + endedActivity + "/cancel", presidentToken,
                Map.of("reason", "结束取消"));
        assertThat(code(endedCancel)).isEqualTo(500);
        assertThat(message(endedCancel)).contains("已结束的活动不能取消");
    }

    @Test
    void cancelApprovedRegistrationDecrementsParticipantsAndAllowsReapply() throws Exception {
        Long clubId = createClub("LC_CLUB_REG_CANCEL", "LCRECANCEL");
        Long presidentId = createUser("t_lc_president_reg_cancel");
        addMember(clubId, presidentId, "president");
        Long ministerId = createUser("t_lc_minister_reg_cancel");
        addMember(clubId, ministerId, "minister");
        Long studentId = createUser("t_lc_student_reg_cancel");
        createUser("t_lc_student_other");
        String presidentToken = login("t_lc_president_reg_cancel");
        String ministerToken = login("t_lc_minister_reg_cancel");
        String studentToken = login("t_lc_student_reg_cancel");
        String otherStudentToken = login("t_lc_student_other");
        LocalDateTime now = baseTime();

        Long activityId = createActivity(presidentToken, clubId, "lifecycle registration cancel",
                now.plusHours(2), now.plusHours(4), null);
        assertThat(code(httpPost("/activities/" + activityId + "/registrations", studentToken, null))).isEqualTo(200);
        assertThat(code(httpPost("/activities/" + activityId + "/registrations", otherStudentToken, null))).isEqualTo(200);

        Long firstRegistrationId = jdbcTemplate.queryForObject(
                "SELECT id FROM activity_registration WHERE activity_id = ? AND user_id = ?",
                Long.class, activityId, studentId);
        Long secondRegistrationId = jdbcTemplate.queryForObject(
                "SELECT id FROM activity_registration WHERE activity_id = ? AND user_id = ?",
                Long.class, activityId,
                jdbcTemplate.queryForObject("SELECT id FROM user WHERE username = 't_lc_student_other'", Long.class));
        assertThat(code(httpPut("/activities/registrations/" + firstRegistrationId + "/review",
                ministerToken, Map.of("status", 1)))).isEqualTo(200);
        assertThat(code(httpPut("/activities/registrations/" + secondRegistrationId + "/review",
                ministerToken, Map.of("status", 1)))).isEqualTo(200);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT current_participants FROM activity WHERE id = ?", Integer.class, activityId)).isEqualTo(2);

        // 取消已通过的报名：状态变为已取消，人数减 1
        JsonNode cancel = httpPost("/activities/" + activityId + "/registrations/cancel", studentToken, null);
        assertThat(code(cancel)).as(message(cancel)).isEqualTo(200);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT status FROM activity_registration WHERE id = ?", Integer.class, firstRegistrationId))
                .isEqualTo(3);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT current_participants FROM activity WHERE id = ?", Integer.class, activityId)).isEqualTo(1);

        // 报名列表能返回已取消记录
        JsonNode registrations = httpGet("/activities/" + activityId + "/registrations", ministerToken);
        assertThat(code(registrations)).isEqualTo(200);
        boolean hasCancelled = false;
        for (JsonNode record : registrations.path("data")) {
            if (record.path("id").asLong() == firstRegistrationId && record.path("status").asInt() == 3) {
                hasCancelled = true;
            }
        }
        assertThat(hasCancelled).isTrue();

        // 已取消后可以重新报名，重置为待审核
        assertThat(code(httpPost("/activities/" + activityId + "/registrations", studentToken, null))).isEqualTo(200);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT status FROM activity_registration WHERE id = ?", Integer.class, firstRegistrationId))
                .isEqualTo(0);
    }

    @Test
    void cancelledOrEndedActivityCannotBeEditedOrRegistered() throws Exception {
        Long clubId = createClub("LC_CLUB_LOCK", "LCLOCK");
        Long presidentId = createUser("t_lc_president_lock");
        addMember(clubId, presidentId, "president");
        createUser("t_lc_student_lock");
        String presidentToken = login("t_lc_president_lock");
        String studentToken = login("t_lc_student_lock");
        LocalDateTime now = baseTime();

        Long cancelledActivity = createActivity(presidentToken, clubId, "lifecycle lock cancelled",
                now.plusHours(2), now.plusHours(4), null);
        assertThat(code(httpPost("/activities/" + cancelledActivity + "/cancel", presidentToken,
                Map.of("reason", "取消")))).isEqualTo(200);

        Map<String, Object> cancelledUpdate = new HashMap<>();
        cancelledUpdate.put("id", cancelledActivity);
        cancelledUpdate.put("clubId", clubId);
        cancelledUpdate.put("title", "lifecycle lock cancelled");
        JsonNode editCancelled = httpPut("/activities", presidentToken, cancelledUpdate);
        assertThat(code(editCancelled)).isEqualTo(500);
        assertThat(message(editCancelled)).contains("已取消的活动不能编辑");

        JsonNode registerCancelled = httpPost("/activities/" + cancelledActivity + "/registrations", studentToken, null);
        assertThat(code(registerCancelled)).isEqualTo(500);
        assertThat(message(registerCancelled)).contains("当前活动不可报名");

        Long endedActivity = createActivity(presidentToken, clubId, "lifecycle lock ended",
                now.minusHours(4), now.minusHours(2), null);
        JsonNode editEnded = httpPut("/activities", presidentToken, Map.of(
                "id", endedActivity, "clubId", clubId, "title", "lifecycle lock ended"));
        assertThat(code(editEnded)).isEqualTo(500);
        assertThat(message(editEnded)).contains("已结束的活动不能编辑");

        JsonNode registerEnded = httpPost("/activities/" + endedActivity + "/registrations", studentToken, null);
        assertThat(code(registerEnded)).isEqualTo(500);
        assertThat(message(registerEnded)).contains("当前活动不可报名");
    }
}

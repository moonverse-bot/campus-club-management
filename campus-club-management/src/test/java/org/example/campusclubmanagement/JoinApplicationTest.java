package org.example.campusclubmanagement;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 入社申请与审批集成测试
 */
class JoinApplicationTest extends AbstractIntegrationTest {

    private Long latestApplicationId(Long clubId, Long userId) {
        return jdbcTemplate.queryForObject(
                "SELECT MAX(id) FROM club_join_application WHERE club_id = ? AND user_id = ?",
                Long.class, clubId, userId);
    }

    private Integer applicationStatus(Long id) {
        return jdbcTemplate.queryForObject(
                "SELECT status FROM club_join_application WHERE id = ?", Integer.class, id);
    }

    private int applicationCount(Long clubId, Long userId) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM club_join_application WHERE club_id = ? AND user_id = ?",
                Integer.class, clubId, userId);
    }

    private int activeMemberCount(Long clubId, Long userId) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM club_member WHERE club_id = ? AND user_id = ? AND status = 1",
                Integer.class, clubId, userId);
    }

    private int roleCount(Long userId, String roleCode) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_role ur JOIN role r ON r.id = ur.role_id "
                        + "WHERE ur.user_id = ? AND r.role_code = ?",
                Integer.class, userId, roleCode);
    }

    private void submitApplication(Long clubId, Long userId, String username, String reason)
            throws Exception {
        JsonNode resp = httpPost("/join-applications", login(username),
                Map.of("clubId", clubId, "reason", reason));
        assertThat(code(resp)).as(message(resp)).isEqualTo(200);
        assertThat(applicationCount(clubId, userId)).isEqualTo(1);
    }

    @Test
    void submitApplicationCreatesPendingRecord() throws Exception {
        Long clubId = createClub("JA_CLUB_SUBMIT", "JAS");
        Long studentId = createUser("t_ja_student");
        String token = login("t_ja_student");

        JsonNode resp = httpPost("/join-applications", token,
                Map.of("clubId", clubId, "reason", "希望加入社团学习"));
        assertThat(code(resp)).isEqualTo(200);

        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT user_id, status, reason FROM club_join_application "
                        + "WHERE club_id = ? AND user_id = ? ORDER BY id DESC LIMIT 1",
                clubId, studentId);
        assertThat(((Number) row.get("status")).intValue()).isEqualTo(0);
        assertThat(((Number) row.get("user_id")).longValue()).isEqualTo(studentId);
        assertThat(row.get("reason")).isEqualTo("希望加入社团学习");

        JsonNode my = httpGet("/join-applications/my?current=1&size=10", token);
        assertThat(code(my)).isEqualTo(200);
        assertThat(my.path("data").path("total").asLong()).isEqualTo(1);
        assertThat(my.path("data").path("records").get(0).path("clubName").asText())
                .isEqualTo("JA_CLUB_SUBMIT");
    }

    @Test
    void duplicatePendingApplicationRejected() throws Exception {
        Long clubId = createClub("JA_CLUB_DUP", "JAD");
        Long applicantId = createUser("t_ja_dup");
        submitApplication(clubId, applicantId, "t_ja_dup", "第一次申请");

        JsonNode second = httpPost("/join-applications", login("t_ja_dup"),
                Map.of("clubId", clubId, "reason", "重复申请"));
        assertThat(code(second)).isEqualTo(500);
        assertThat(message(second)).contains("已有待审批");
    }

    @Test
    void existingMemberCannotApply() throws Exception {
        Long clubId = createClub("JA_CLUB_MEMBER", "JAM");
        Long memberId = createUser("t_ja_member");
        addMember(clubId, memberId, "member");

        JsonNode resp = httpPost("/join-applications", login("t_ja_member"),
                Map.of("clubId", clubId, "reason", "已在社团"));
        assertThat(code(resp)).isEqualTo(500);
        assertThat(message(resp)).contains("已是该社团成员");
    }

    @Test
    void cannotApplyToUnavailableClub() throws Exception {
        Long clubId = createClub("JA_CLUB_CLOSED", "JAC");
        jdbcTemplate.update("UPDATE club SET status = 0 WHERE id = ?", clubId);
        Long applicantId = createUser("t_ja_closed_applicant");

        JsonNode resp = httpPost("/join-applications", login("t_ja_closed_applicant"),
                Map.of("clubId", clubId, "reason", "申请加入"));
        assertThat(code(resp)).isEqualTo(500);
        assertThat(message(resp)).contains("该社团当前不可申请");
        assertThat(applicationCount(clubId, applicantId)).isZero();
    }

    @Test
    void approveCreatesMemberAndSyncsRoles() throws Exception {
        Long clubId = createClub("JA_CLUB_APPROVE", "JAA");
        Long ministerId = createUser("t_ja_minister", "MINISTER");
        addMember(clubId, ministerId, "minister");
        Long applicantId = createUser("t_ja_applicant", "STUDENT");
        submitApplication(clubId, applicantId, "t_ja_applicant", "想参加社团活动");
        Long applicationId = latestApplicationId(clubId, applicantId);

        JsonNode resp = httpPut("/join-applications/" + applicationId + "/review",
                login("t_ja_minister"), Map.of("status", 1, "reviewRemark", "欢迎加入"));
        assertThat(code(resp)).as(message(resp)).isEqualTo(200);

        assertThat(applicationStatus(applicationId)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT reviewer_id FROM club_join_application WHERE id = ?", Long.class, applicationId))
                .isEqualTo(ministerId);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT position FROM club_member WHERE club_id = ? AND user_id = ? AND status = 1",
                String.class, clubId, applicantId)).isEqualTo("member");
        // 审批通过后角色与社团统计同步
        assertThat(roleCount(applicantId, "MEMBER")).isEqualTo(1);
        assertThat(roleCount(applicantId, "STUDENT")).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT member_count FROM club WHERE id = ?", Integer.class, clubId)).isEqualTo(2);
    }

    @Test
    void rejectOnlyUpdatesReviewInfo() throws Exception {
        Long clubId = createClub("JA_CLUB_REJECT", "JAR");
        Long ministerId = createUser("t_ja_reject_minister");
        addMember(clubId, ministerId, "minister");
        Long applicantId = createUser("t_ja_rejected");
        submitApplication(clubId, applicantId, "t_ja_rejected", "申请理由");
        Long applicationId = latestApplicationId(clubId, applicantId);

        JsonNode resp = httpPut("/join-applications/" + applicationId + "/review",
                login("t_ja_reject_minister"), Map.of("status", 2, "reviewRemark", "暂不接收"));
        assertThat(code(resp)).as(message(resp)).isEqualTo(200);

        assertThat(applicationStatus(applicationId)).isEqualTo(2);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT review_remark FROM club_join_application WHERE id = ?", String.class, applicationId))
                .isEqualTo("暂不接收");
        assertThat(activeMemberCount(clubId, applicantId)).isZero();
    }

    @Test
    void rejectedApplicantCanApplyAgain() throws Exception {
        Long clubId = createClub("JA_CLUB_RETRY", "JAT");
        Long ministerId = createUser("t_ja_retry_minister");
        addMember(clubId, ministerId, "minister");
        Long applicantId = createUser("t_ja_retry");
        submitApplication(clubId, applicantId, "t_ja_retry", "第一次申请");
        Long firstId = latestApplicationId(clubId, applicantId);

        JsonNode reject = httpPut("/join-applications/" + firstId + "/review",
                login("t_ja_retry_minister"), Map.of("status", 2, "reviewRemark", "请补充材料"));
        assertThat(code(reject)).as(message(reject)).isEqualTo(200);

        JsonNode again = httpPost("/join-applications", login("t_ja_retry"),
                Map.of("clubId", clubId, "reason", "已补充材料，再次申请"));
        assertThat(code(again)).as(message(again)).isEqualTo(200);

        assertThat(applicationCount(clubId, applicantId)).isEqualTo(2);
        Long secondId = latestApplicationId(clubId, applicantId);
        assertThat(secondId).isNotEqualTo(firstId);
        assertThat(applicationStatus(secondId)).isEqualTo(0);
    }

    @Test
    void outsiderCannotViewOrReview() throws Exception {
        Long clubId = createClub("JA_CLUB_PRIVATE", "JAP");
        Long ministerId = createUser("t_ja_private_minister");
        addMember(clubId, ministerId, "minister");
        Long applicantId = createUser("t_ja_private_applicant");
        submitApplication(clubId, applicantId, "t_ja_private_applicant", "申请加入");
        Long applicationId = latestApplicationId(clubId, applicantId);

        createUser("t_ja_outsider");
        String outsiderToken = login("t_ja_outsider");

        JsonNode list = httpGet("/join-applications/club/" + clubId, outsiderToken);
        assertThat(code(list)).isEqualTo(403);

        JsonNode review = httpPut("/join-applications/" + applicationId + "/review",
                outsiderToken, Map.of("status", 1));
        assertThat(code(review)).isEqualTo(403);
        assertThat(applicationStatus(applicationId)).isEqualTo(0);
    }

    @Test
    void duplicateReviewRejected() throws Exception {
        Long clubId = createClub("JA_CLUB_TWICE", "JAW");
        Long ministerId = createUser("t_ja_twice_minister");
        addMember(clubId, ministerId, "minister");
        Long applicantId = createUser("t_ja_twice_applicant");
        submitApplication(clubId, applicantId, "t_ja_twice_applicant", "申请加入");
        Long applicationId = latestApplicationId(clubId, applicantId);

        String ministerToken = login("t_ja_twice_minister");
        JsonNode first = httpPut("/join-applications/" + applicationId + "/review",
                ministerToken, Map.of("status", 1));
        assertThat(code(first)).as(message(first)).isEqualTo(200);

        JsonNode second = httpPut("/join-applications/" + applicationId + "/review",
                ministerToken, Map.of("status", 2));
        assertThat(code(second)).isEqualTo(500);
        assertThat(message(second)).contains("已处理");
        assertThat(applicationStatus(applicationId)).isEqualTo(1);
    }

    @Test
    void systemAdminCanReview() throws Exception {
        Long clubId = createClub("JA_CLUB_ADMIN", "JAX");
        Long applicantId = createUser("t_ja_admin_applicant");
        submitApplication(clubId, applicantId, "t_ja_admin_applicant", "申请加入");
        Long applicationId = latestApplicationId(clubId, applicantId);

        createUser("t_ja_admin", "SUPER_ADMIN");
        JsonNode resp = httpPut("/join-applications/" + applicationId + "/review",
                login("t_ja_admin"), Map.of("status", 1, "reviewRemark", "管理员通过"));
        assertThat(code(resp)).as(message(resp)).isEqualTo(200);

        assertThat(applicationStatus(applicationId)).isEqualTo(1);
        assertThat(activeMemberCount(clubId, applicantId)).isEqualTo(1);
    }

    @Test
    void cannotReviewOwnApplication() throws Exception {
        Long clubId = createClub("JA_CLUB_SELF", "JAY");
        Long applicantId = createUser("t_ja_self");
        submitApplication(clubId, applicantId, "t_ja_self", "申请加入");
        Long applicationId = latestApplicationId(clubId, applicantId);
        // 申请提交后成为该社团副社长，从而具备审批权限
        addMember(clubId, applicantId, "vice_president");

        JsonNode resp = httpPut("/join-applications/" + applicationId + "/review",
                login("t_ja_self"), Map.of("status", 1));
        assertThat(code(resp)).isEqualTo(403);
        assertThat(message(resp)).contains("不能审批自己");
        assertThat(applicationStatus(applicationId)).isEqualTo(0);
    }
}

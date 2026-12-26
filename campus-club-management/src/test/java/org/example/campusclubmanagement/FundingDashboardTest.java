package org.example.campusclubmanagement;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 经费申请状态筛选、我的申请分页、首页统计权限
 */
class FundingDashboardTest extends AbstractIntegrationTest {

    private Long insertFunding(Long clubId, Long applicantId, int status, String reason) {
        jdbcTemplate.update("INSERT INTO activity_funding_application "
                        + "(activity_id, club_id, applicant_id, amount, reason, status, deleted) VALUES (?, ?, ?, ?, ?, ?, 0)",
                1L, clubId, applicantId, new BigDecimal("100.00"), reason, status);
        return jdbcTemplate.queryForObject(
                "SELECT id FROM activity_funding_application WHERE applicant_id = ? AND reason = ? ORDER BY id DESC LIMIT 1",
                Long.class, applicantId, reason);
    }

    @Test
    void fundingStatusFilterIsAppliedOnServer() throws Exception {
        Long clubId = createClub("FUND_CLUB", "FUNDCLUB");
        Long ministerId = createUser("t_fund_minister", "MINISTER");
        addMember(clubId, ministerId, "minister");
        createUser("t_fund_admin", "SUPER_ADMIN");
        insertFunding(clubId, ministerId, 0, "pending reason");
        insertFunding(clubId, ministerId, 1, "approved reason");
        insertFunding(clubId, ministerId, 2, "rejected reason");

        String adminToken = login("t_fund_admin");

        JsonNode approved = httpGet("/funding-applications?current=1&size=50&status=1", adminToken).path("data");
        assertThat(approved.path("total").asLong()).isGreaterThanOrEqualTo(1);
        for (JsonNode record : approved.path("records")) {
            assertThat(record.path("status").asInt()).as("状态筛选应只返回已通过").isEqualTo(1);
        }

        JsonNode invalid = httpGet("/funding-applications?current=1&size=10&status=3", adminToken);
        assertThat(message(invalid)).contains("审批状态参数不合法");
    }

    @Test
    void myFundingApplicationsArePaged() throws Exception {
        Long clubId = createClub("FUND_MY_CLUB", "FUNDMY");
        Long ministerId = createUser("t_fund_my_minister", "MINISTER");
        addMember(clubId, ministerId, "minister");
        insertFunding(clubId, ministerId, 0, "my pending");
        insertFunding(clubId, ministerId, 1, "my approved");
        insertFunding(clubId, ministerId, 2, "my rejected");

        String ministerToken = login("t_fund_my_minister");
        JsonNode firstPage = httpGet("/funding-applications/my?current=1&size=2", ministerToken).path("data");
        assertThat(firstPage.path("total").asLong()).isEqualTo(3);
        assertThat(firstPage.path("current").asLong()).isEqualTo(1);
        assertThat(firstPage.path("records")).hasSize(2);

        JsonNode secondPage = httpGet("/funding-applications/my?current=2&size=2", ministerToken).path("data");
        assertThat(secondPage.path("current").asLong()).isEqualTo(2);
        assertThat(secondPage.path("records")).hasSize(1);
    }

    @Test
    void dashboardStatsRespectPermissions() throws Exception {
        createUser("t_dash_student", "STUDENT");
        createUser("t_dash_admin", "ADMIN");
        String studentToken = login("t_dash_student");
        String adminToken = login("t_dash_admin");

        JsonNode studentStats = httpGet("/dashboard/stats", studentToken).path("data");
        assertThat(studentStats.path("canViewUsers").asBoolean()).isFalse();
        assertThat(studentStats.path("userCount").isNull()).isTrue();
        assertThat(studentStats.path("clubCount").asLong()).isEqualTo(
                jdbcTemplate.queryForObject("SELECT COUNT(*) FROM club WHERE deleted = 0", Long.class));

        JsonNode adminStats = httpGet("/dashboard/stats", adminToken).path("data");
        assertThat(adminStats.path("canViewUsers").asBoolean()).isTrue();
        assertThat(adminStats.path("userCount").asLong()).isEqualTo(
                jdbcTemplate.queryForObject("SELECT COUNT(*) FROM `user` WHERE deleted = 0", Long.class));
        assertThat(adminStats.path("activityCount").asLong()).isEqualTo(
                jdbcTemplate.queryForObject("SELECT COUNT(*) FROM activity WHERE deleted = 0 AND approval_status = 1", Long.class));
        assertThat(adminStats.path("announcementCount").asLong()).isEqualTo(
                jdbcTemplate.queryForObject("SELECT COUNT(*) FROM announcement WHERE deleted = 0", Long.class));
    }

    @Test
    void studentHasNoAccessToFundingCenterPage() throws Exception {
        createUser("t_fund_student", "STUDENT");
        String studentToken = login("t_fund_student");
        assertThat(code(httpGet("/funding-applications?current=1&size=10", studentToken))).isEqualTo(403);
    }
}

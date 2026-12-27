package org.example.campusclubmanagement;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 首页图表统计
 */
class DashboardChartsTest extends AbstractIntegrationTest {

    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");

    private JsonNode charts(String token) throws Exception {
        JsonNode resp = httpGet("/dashboard/charts", token);
        assertThat(code(resp)).as(message(resp)).isEqualTo(200);
        return resp.path("data");
    }

    private long itemValue(JsonNode list, String name) {
        for (JsonNode item : list) {
            if (name.equals(item.path("name").asText())) {
                return item.path("value").asLong();
            }
        }
        return 0L;
    }

    private Long insertActivity(Long clubId, Long organizerId, String title,
                                int status, int approvalStatus,
                                LocalDateTime startTime, LocalDateTime endTime) {
        jdbcTemplate.update("INSERT INTO activity (club_id, title, start_time, end_time, status, "
                        + "approval_status, organizer_id) VALUES (?, ?, ?, ?, ?, ?, ?)",
                clubId, title, startTime, endTime, status, approvalStatus, organizerId);
        return jdbcTemplate.queryForObject("SELECT id FROM activity WHERE title = ?", Long.class, title);
    }

    @Test
    void studentChartsReturnCompleteStructure() throws Exception {
        createUser("t_chart_student");
        String token = login("t_chart_student");

        JsonNode data = charts(token);
        assertThat(data.path("clubCategoryStats").isArray()).isTrue();
        assertThat(data.path("activityStatusStats").isArray()).isTrue();
        assertThat(data.path("activityTrend").isArray()).isTrue();
        assertThat(data.path("myRegistrationStats").isArray()).isTrue();
        assertThat(data.path("fundingStatusStats").isArray()).isTrue();

        // 新用户没有任何报名记录，返回空列表而不是 null
        assertThat(data.path("myRegistrationStats").size()).isZero();
        // 普通学生看不到经费审批统计
        assertThat(data.path("fundingStatusStats").size()).isZero();
        // 趋势固定 6 个点，最后一个是当前月
        assertThat(data.path("activityTrend").size()).isEqualTo(6);
        assertThat(data.path("activityTrend").get(5).path("name").asText())
                .isEqualTo(YearMonth.now().format(MONTH_FORMATTER));
    }

    @Test
    void activityTrendHasSixSequentialMonths() throws Exception {
        createUser("t_chart_trend");
        String token = login("t_chart_trend");
        Long clubId = createClub("CHART_TREND_CLUB", "CHART_TREND");
        Long userId = jdbcTemplate.queryForObject(
                "SELECT id FROM user WHERE username = ?", Long.class, "t_chart_trend");
        LocalDateTime now = LocalDateTime.now();
        insertActivity(clubId, userId, "chart trend activity", 2, 1, now, now.plusHours(2));

        JsonNode trend = charts(token).path("activityTrend");
        assertThat(trend.size()).isEqualTo(6);

        YearMonth current = YearMonth.now();
        for (int i = 0; i < 6; i++) {
            YearMonth expected = current.minusMonths(5 - i);
            assertThat(trend.get(i).path("name").asText()).isEqualTo(expected.format(MONTH_FORMATTER));
        }
        // 当前月新增的已审批活动必须被统计
        assertThat(trend.get(5).path("value").asLong()).isGreaterThanOrEqualTo(1L);
    }

    @Test
    void registrationStatsOnlyContainOwnRecords() throws Exception {
        createUser("t_chart_reg_a");
        createUser("t_chart_reg_b");
        String tokenA = login("t_chart_reg_a");
        String tokenB = login("t_chart_reg_b");
        Long userA = jdbcTemplate.queryForObject(
                "SELECT id FROM user WHERE username = ?", Long.class, "t_chart_reg_a");
        Long userB = jdbcTemplate.queryForObject(
                "SELECT id FROM user WHERE username = ?", Long.class, "t_chart_reg_b");
        Long clubId = createClub("CHART_REG_CLUB", "CHART_REG");
        LocalDateTime now = LocalDateTime.now();
        Long activityId = insertActivity(clubId, userA, "chart reg activity", 2, 1, now, now.plusHours(2));

        jdbcTemplate.update("INSERT INTO activity_registration (activity_id, user_id, status) VALUES (?, ?, ?)",
                activityId, userA, 1);
        jdbcTemplate.update("INSERT INTO activity_registration (activity_id, user_id, status) VALUES (?, ?, ?)",
                activityId, userB, 0);

        JsonNode statsA = charts(tokenA).path("myRegistrationStats");
        assertThat(itemValue(statsA, "已通过")).isEqualTo(1L);
        assertThat(itemValue(statsA, "待审核")).isZero();

        JsonNode statsB = charts(tokenB).path("myRegistrationStats");
        assertThat(itemValue(statsB, "待审核")).isEqualTo(1L);
        assertThat(itemValue(statsB, "已通过")).isZero();

        // 活动状态统计只包含审批通过的活动
        JsonNode activityStats = charts(tokenA).path("activityStatusStats");
        int dbNotStarted = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM activity WHERE deleted = 0 AND approval_status = 1 AND status = 2",
                Integer.class);
        assertThat(itemValue(activityStats, "未开始")).isEqualTo(dbNotStarted);
    }

    @Test
    void fundingStatsVisibleOnlyToSuperAdmin() throws Exception {
        createUser("t_chart_funding_student");
        createUser("t_chart_funding_admin", "SUPER_ADMIN");
        String studentToken = login("t_chart_funding_student");
        String adminToken = login("t_chart_funding_admin");
        Long studentId = jdbcTemplate.queryForObject(
                "SELECT id FROM user WHERE username = ?", Long.class, "t_chart_funding_student");
        Long clubId = createClub("CHART_FUND_CLUB", "CHART_FUND");
        LocalDateTime now = LocalDateTime.now();
        Long activityId = insertActivity(clubId, studentId, "chart funding activity", 2, 1,
                now, now.plusHours(2));
        jdbcTemplate.update("INSERT INTO activity_funding_application "
                        + "(activity_id, club_id, applicant_id, amount, reason, status) VALUES (?, ?, ?, ?, ?, ?)",
                activityId, clubId, studentId, new BigDecimal("100.00"), "图表统计测试", 1);

        assertThat(charts(studentToken).path("fundingStatusStats").size()).isZero();

        JsonNode fundingStats = charts(adminToken).path("fundingStatusStats");
        int dbApproved = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM activity_funding_application WHERE deleted = 0 AND status = 1",
                Integer.class);
        assertThat(itemValue(fundingStats, "已通过")).isEqualTo(dbApproved);
        assertThat(dbApproved).isGreaterThanOrEqualTo(1);
    }

    @Test
    void clubCategoryAndActivityStatusAccuracy() throws Exception {
        createUser("t_chart_accuracy");
        String token = login("t_chart_accuracy");
        Long userId = jdbcTemplate.queryForObject(
                "SELECT id FROM user WHERE username = ?", Long.class, "t_chart_accuracy");
        Long categorizedClubId = createClub("CHART_CAT_CLUB", "CHART_CAT");
        jdbcTemplate.update("UPDATE club SET category = ? WHERE id = ?", "图表测试类别", categorizedClubId);
        Long uncategorizedClubId = createClub("CHART_NO_CAT_CLUB", "CHART_NO_CAT");
        jdbcTemplate.update("UPDATE club SET category = NULL WHERE id = ?", uncategorizedClubId);

        LocalDateTime now = LocalDateTime.now();
        insertActivity(categorizedClubId, userId, "chart accuracy approved", 2, 1,
                now, now.plusHours(2));
        // 未审批通过的活动不应计入状态分布
        insertActivity(categorizedClubId, userId, "chart accuracy pending", 2, 0,
                now, now.plusHours(2));

        JsonNode data = charts(token);
        assertThat(itemValue(data.path("clubCategoryStats"), "图表测试类别")).isEqualTo(1L);
        assertThat(itemValue(data.path("clubCategoryStats"), "未分类")).isGreaterThanOrEqualTo(1L);

        int dbNotStartedApproved = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM activity WHERE deleted = 0 AND approval_status = 1 AND status = 2",
                Integer.class);
        assertThat(itemValue(data.path("activityStatusStats"), "未开始")).isEqualTo(dbNotStartedApproved);

        // 状态分布中的数值合计应等于审批通过活动总数
        long statusSum = 0;
        for (JsonNode item : data.path("activityStatusStats")) {
            statusSum += item.path("value").asLong();
        }
        int dbApprovedActivities = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM activity WHERE deleted = 0 AND approval_status = 1", Integer.class);
        assertThat(statusSum).isEqualTo(dbApprovedActivities);
    }
}

package org.example.campusclubmanagement.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.example.campusclubmanagement.dto.ChartItemVO;
import org.example.campusclubmanagement.dto.DashboardChartsVO;
import org.example.campusclubmanagement.dto.DashboardStatsVO;
import org.example.campusclubmanagement.entity.Activity;
import org.example.campusclubmanagement.entity.ActivityRegistration;
import org.example.campusclubmanagement.entity.Announcement;
import org.example.campusclubmanagement.entity.Club;
import org.example.campusclubmanagement.entity.User;
import org.example.campusclubmanagement.exception.BusinessException;
import org.example.campusclubmanagement.mapper.ActivityMapper;
import org.example.campusclubmanagement.mapper.ActivityRegistrationMapper;
import org.example.campusclubmanagement.mapper.AnnouncementMapper;
import org.example.campusclubmanagement.mapper.ClubMapper;
import org.example.campusclubmanagement.mapper.DashboardChartMapper;
import org.example.campusclubmanagement.mapper.UserMapper;
import org.example.campusclubmanagement.mapper.UserRoleMapper;
import org.example.campusclubmanagement.util.UserContext;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 首页统计服务
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");

    /** 活动状态：0-已结束，1-进行中，2-未开始，3-已取消 */
    private static final Map<String, String> ACTIVITY_STATUS_LABELS = new LinkedHashMap<>();
    /** 报名状态：0-待审核，1-已通过，2-已拒绝，3-已取消 */
    private static final Map<String, String> REGISTRATION_STATUS_LABELS = new LinkedHashMap<>();
    /** 经费审批状态：0-待审批，1-已通过，2-已拒绝 */
    private static final Map<String, String> FUNDING_STATUS_LABELS = new LinkedHashMap<>();

    static {
        ACTIVITY_STATUS_LABELS.put("0", "已结束");
        ACTIVITY_STATUS_LABELS.put("1", "进行中");
        ACTIVITY_STATUS_LABELS.put("2", "未开始");
        ACTIVITY_STATUS_LABELS.put("3", "已取消");

        REGISTRATION_STATUS_LABELS.put("0", "待审核");
        REGISTRATION_STATUS_LABELS.put("1", "已通过");
        REGISTRATION_STATUS_LABELS.put("2", "已拒绝");
        REGISTRATION_STATUS_LABELS.put("3", "已取消");

        FUNDING_STATUS_LABELS.put("0", "待审批");
        FUNDING_STATUS_LABELS.put("1", "已通过");
        FUNDING_STATUS_LABELS.put("2", "已拒绝");
    }

    private final ClubMapper clubMapper;
    private final ActivityMapper activityMapper;
    private final AnnouncementMapper announcementMapper;
    private final UserMapper userMapper;
    private final UserRoleMapper userRoleMapper;
    private final ActivityRegistrationMapper registrationMapper;
    private final DashboardChartMapper dashboardChartMapper;

    public DashboardStatsVO getStats() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(401, "未登录");
        }

        List<String> roles = userRoleMapper.findRoleCodesByUserId(userId);
        boolean canViewUsers = roles != null
                && (roles.contains("SUPER_ADMIN") || roles.contains("ADMIN"));

        DashboardStatsVO stats = new DashboardStatsVO();
        stats.setClubCount(clubMapper.selectCount(new LambdaQueryWrapper<Club>()));
        stats.setActivityCount(activityMapper.selectCount(new LambdaQueryWrapper<Activity>()
                .eq(Activity::getApprovalStatus, 1)));
        stats.setAnnouncementCount(announcementMapper.selectCount(new LambdaQueryWrapper<Announcement>()));
        stats.setCanViewUsers(canViewUsers);
        stats.setUserCount(canViewUsers
                ? userMapper.selectCount(new LambdaQueryWrapper<User>()) : null);
        stats.setMyRegistrationCount(registrationMapper.selectCount(new LambdaQueryWrapper<ActivityRegistration>()
                .eq(ActivityRegistration::getUserId, userId)
                .in(ActivityRegistration::getStatus, 0, 1)));
        return stats;
    }

    /**
     * 首页图表统计：全部按当前用户权限聚合，不返回他人报名数据
     */
    public DashboardChartsVO getCharts() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(401, "未登录");
        }
        List<String> roles = userRoleMapper.findRoleCodesByUserId(userId);
        boolean isSuperAdmin = roles != null && roles.contains("SUPER_ADMIN");

        DashboardChartsVO charts = new DashboardChartsVO();
        charts.setClubCategoryStats(emptyIfNull(dashboardChartMapper.selectClubCategoryStats()));
        charts.setActivityStatusStats(
                mapStatusNames(dashboardChartMapper.selectActivityStatusStats(), ACTIVITY_STATUS_LABELS));
        charts.setActivityTrend(buildActivityTrend());
        charts.setMyRegistrationStats(
                mapStatusNames(dashboardChartMapper.selectMyRegistrationStats(userId), REGISTRATION_STATUS_LABELS));
        charts.setFundingStatusStats(isSuperAdmin
                ? mapStatusNames(dashboardChartMapper.selectFundingStatusStats(), FUNDING_STATUS_LABELS)
                : List.of());
        return charts;
    }

    /** 近6个月（含当前月）活动趋势，固定返回 6 个点，无数据月份补 0 */
    private List<ChartItemVO> buildActivityTrend() {
        YearMonth currentMonth = YearMonth.now();
        LocalDateTime start = currentMonth.minusMonths(5).atDay(1).atStartOfDay();
        Map<String, Long> counts = emptyIfNull(dashboardChartMapper.selectMonthlyActivityStats(start))
                .stream()
                .collect(Collectors.toMap(ChartItemVO::getName, ChartItemVO::getValue, (a, b) -> a));
        List<ChartItemVO> trend = new ArrayList<>();
        for (int i = 5; i >= 0; i--) {
            String name = currentMonth.minusMonths(i).format(MONTH_FORMATTER);
            ChartItemVO item = new ChartItemVO();
            item.setName(name);
            item.setValue(counts.getOrDefault(name, 0L));
            trend.add(item);
        }
        return trend;
    }

    /** 将状态编码转换为中文名称，并按状态编码升序排列 */
    private List<ChartItemVO> mapStatusNames(List<ChartItemVO> rows, Map<String, String> labels) {
        return emptyIfNull(rows).stream()
                .filter(row -> labels.containsKey(row.getName()))
                .sorted((a, b) -> Integer.compare(Integer.parseInt(a.getName()), Integer.parseInt(b.getName())))
                .map(row -> {
                    ChartItemVO item = new ChartItemVO();
                    item.setName(labels.get(row.getName()));
                    item.setValue(row.getValue());
                    return item;
                })
                .toList();
    }

    private List<ChartItemVO> emptyIfNull(List<ChartItemVO> rows) {
        return rows == null ? List.of() : rows;
    }
}

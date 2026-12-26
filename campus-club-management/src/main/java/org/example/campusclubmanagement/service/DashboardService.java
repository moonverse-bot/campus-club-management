package org.example.campusclubmanagement.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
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
import org.example.campusclubmanagement.mapper.UserMapper;
import org.example.campusclubmanagement.mapper.UserRoleMapper;
import org.example.campusclubmanagement.util.UserContext;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 首页统计服务
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final ClubMapper clubMapper;
    private final ActivityMapper activityMapper;
    private final AnnouncementMapper announcementMapper;
    private final UserMapper userMapper;
    private final UserRoleMapper userRoleMapper;
    private final ActivityRegistrationMapper registrationMapper;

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
}

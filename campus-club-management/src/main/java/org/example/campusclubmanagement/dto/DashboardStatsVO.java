package org.example.campusclubmanagement.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 首页统计数据
 */
@Data
public class DashboardStatsVO implements Serializable {

    private Long clubCount;

    private Long activityCount;

    private Long announcementCount;

    private Boolean canViewUsers;

    private Long userCount;

    private Long myRegistrationCount;
}

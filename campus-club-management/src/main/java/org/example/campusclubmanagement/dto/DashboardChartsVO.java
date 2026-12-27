package org.example.campusclubmanagement.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 首页图表统计
 */
@Data
public class DashboardChartsVO implements Serializable {

    /** 社团类别分布 */
    private List<ChartItemVO> clubCategoryStats;

    /** 活动状态分布 */
    private List<ChartItemVO> activityStatusStats;

    /** 近6个月活动趋势 */
    private List<ChartItemVO> activityTrend;

    /** 当前用户报名状态统计 */
    private List<ChartItemVO> myRegistrationStats;

    /** 经费审批状态统计（仅超级管理员） */
    private List<ChartItemVO> fundingStatusStats;
}

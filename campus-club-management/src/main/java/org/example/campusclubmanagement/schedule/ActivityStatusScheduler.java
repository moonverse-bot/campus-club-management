package org.example.campusclubmanagement.schedule;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.campusclubmanagement.service.ActivityService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 活动状态定时刷新任务：每分钟按开始/结束时间刷新活动状态
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ActivityStatusScheduler {

    private final ActivityService activityService;

    @Scheduled(cron = "0 * * * * ?")
    public void refreshActivityStatuses() {
        try {
            int updated = activityService.refreshActivityStatuses();
            if (updated > 0) {
                log.info("活动状态定时刷新完成，共更新 {} 个活动", updated);
            }
        } catch (Exception e) {
            log.error("活动状态定时刷新失败", e);
        }
    }
}

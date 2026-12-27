package org.example.campusclubmanagement.service;

import org.example.campusclubmanagement.common.PageResult;
import org.example.campusclubmanagement.dto.ActivityCancelDTO;
import org.example.campusclubmanagement.dto.ActivityCreateDTO;
import org.example.campusclubmanagement.dto.ActivityManageOptionDTO;
import org.example.campusclubmanagement.dto.ActivityQueryDTO;
import org.example.campusclubmanagement.dto.ActivityRegistrationVO;
import org.example.campusclubmanagement.dto.ActivityReviewDTO;
import org.example.campusclubmanagement.dto.ActivityUpdateDTO;
import org.example.campusclubmanagement.dto.ActivityVO;

import java.util.List;

/**
 * 活动服务接口
 */
public interface ActivityService {

    PageResult<ActivityVO> pageList(ActivityQueryDTO queryDTO);

    ActivityVO getById(Long id);

    List<ActivityManageOptionDTO> listManageOptions();

    void add(ActivityCreateDTO activity);

    void update(ActivityUpdateDTO activity);

    void delete(Long id);

    void reviewActivity(Long id, ActivityReviewDTO reviewDTO);

    /** 按开始/结束时间刷新未取消活动的状态，返回更新的活动数 */
    int refreshActivityStatuses();

    void cancelActivity(Long id, ActivityCancelDTO cancelDTO);

    void register(Long activityId);

    void cancelRegistration(Long activityId);

    List<ActivityRegistrationVO> listRegistrations(Long activityId);

    void reviewRegistration(Long registrationId, ActivityReviewDTO reviewDTO);
}

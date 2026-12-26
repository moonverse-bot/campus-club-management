package org.example.campusclubmanagement.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 入社申请实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("club_join_application")
public class ClubJoinApplication extends BaseEntity {

    private Long clubId;

    private Long userId;

    private String reason;

    /** 0-待审批，1-已通过，2-已拒绝 */
    private Integer status;

    private Long reviewerId;

    private String reviewRemark;

    private LocalDateTime reviewTime;
}

package org.example.campusclubmanagement.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 入社申请记录
 */
@Data
public class ClubJoinApplicationVO implements Serializable {

    private Long id;

    private Long clubId;

    private String clubName;

    private Long userId;

    private String username;

    private String realName;

    private String nickname;

    private String college;

    private String major;

    private String grade;

    private String reason;

    /** 0-待审批，1-已通过，2-已拒绝 */
    private Integer status;

    private Long reviewerId;

    private String reviewerName;

    private String reviewRemark;

    private LocalDateTime reviewTime;

    private LocalDateTime createTime;
}

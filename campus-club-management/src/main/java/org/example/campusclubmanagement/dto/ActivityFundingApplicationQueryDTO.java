package org.example.campusclubmanagement.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 经费申请中心查询参数
 */
@Data
public class ActivityFundingApplicationQueryDTO implements Serializable {

    private String keyword;

    /** 审批状态：0-待审批 1-已通过 2-已拒绝 */
    private Integer status;

    private Long current = 1L;

    private Long size = 10L;
}

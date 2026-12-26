package org.example.campusclubmanagement.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 入社申请审批请求
 */
@Data
public class ClubJoinApplicationReviewDTO implements Serializable {

    /** 审批结果：1-已通过，2-已拒绝 */
    @NotNull(message = "审批结果不能为空")
    private Integer status;

    @Size(max = 500, message = "审批意见不能超过500个字符")
    private String reviewRemark;
}

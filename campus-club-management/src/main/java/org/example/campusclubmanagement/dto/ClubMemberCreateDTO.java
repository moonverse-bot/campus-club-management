package org.example.campusclubmanagement.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 新增社团成员请求
 */
@Data
public class ClubMemberCreateDTO implements Serializable {

    @NotNull(message = "社团ID不能为空")
    private Long clubId;

    @NotNull(message = "用户ID不能为空")
    private Long userId;

    private Long departmentId;

    private String position;

    private LocalDate joinDate;

    @Size(max = 255, message = "备注不能超过255个字符")
    private String remark;
}

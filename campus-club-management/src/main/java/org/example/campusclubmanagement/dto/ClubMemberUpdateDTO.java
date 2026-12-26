package org.example.campusclubmanagement.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 更新社团成员请求
 */
@Data
public class ClubMemberUpdateDTO implements Serializable {

    @NotNull(message = "成员ID不能为空")
    private Long id;

    private Long departmentId;

    private String position;

    private LocalDate joinDate;

    @Size(max = 255, message = "备注不能超过255个字符")
    private String remark;
}

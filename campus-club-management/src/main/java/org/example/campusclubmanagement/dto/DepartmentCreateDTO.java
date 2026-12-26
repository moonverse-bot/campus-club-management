package org.example.campusclubmanagement.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 新增部门请求
 */
@Data
public class DepartmentCreateDTO implements Serializable {

    @NotNull(message = "所属社团不能为空")
    @Min(value = 1, message = "所属社团不合法")
    private Long clubId;

    @NotBlank(message = "部门名称不能为空")
    @Size(max = 50, message = "部门名称不能超过50个字符")
    private String deptName;

    @Size(max = 255, message = "部门描述不能超过255个字符")
    private String description;

    private Long parentId;

    @Min(value = 0, message = "排序值不能小于0")
    @Max(value = 9999, message = "排序值过大")
    private Integer sortOrder;
}

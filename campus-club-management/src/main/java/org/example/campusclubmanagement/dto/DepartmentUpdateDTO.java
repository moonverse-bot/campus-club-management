package org.example.campusclubmanagement.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 更新部门请求，所属社团不可通过更新接口变更
 */
@Data
public class DepartmentUpdateDTO implements Serializable {

    @NotNull(message = "部门ID不能为空")
    private Long id;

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

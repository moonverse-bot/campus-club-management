package org.example.campusclubmanagement.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 更新社团请求，成员数不可由客户端设置
 */
@Data
public class ClubUpdateDTO implements Serializable {

    @NotNull(message = "社团ID不能为空")
    private Long id;

    @NotBlank(message = "社团名称不能为空")
    @Size(max = 100, message = "社团名称不能超过100个字符")
    private String clubName;

    /** 社团编码只允许字母、数字、下划线和中划线 */
    @Size(max = 50, message = "社团编码不能超过50个字符")
    @Pattern(regexp = "^$|^[A-Za-z0-9_-]+$", message = "社团编码只能包含字母、数字、下划线和中划线")
    private String clubCode;

    @Size(max = 65535, message = "社团简介过长")
    private String description;

    @Size(max = 255, message = "社团Logo地址不能超过255个字符")
    private String logo;

    @Size(max = 50, message = "社团类别不能超过50个字符")
    private String category;

    @Size(max = 50, message = "指导老师不能超过50个字符")
    private String advisor;

    @Min(value = 0, message = "社团状态无效")
    @Max(value = 2, message = "社团状态无效")
    private Integer status;
}

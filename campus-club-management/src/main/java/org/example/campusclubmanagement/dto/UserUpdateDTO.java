package org.example.campusclubmanagement.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 更新用户请求，只允许修改个人资料字段
 */
@Data
public class UserUpdateDTO implements Serializable {

    @NotNull(message = "用户ID不能为空")
    private Long id;

    @Size(max = 50, message = "昵称不能超过50个字符")
    private String nickname;

    @Size(max = 50, message = "真实姓名不能超过50个字符")
    private String realName;

    @Min(value = 0, message = "性别无效")
    @Max(value = 2, message = "性别无效")
    private Integer gender;

    @Size(max = 255, message = "头像地址不能超过255个字符")
    private String avatar;

    @Size(max = 20, message = "手机号不能超过20个字符")
    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    @Size(max = 100, message = "邮箱不能超过100个字符")
    @Email(message = "邮箱格式不正确")
    private String email;

    @Size(max = 100, message = "学院不能超过100个字符")
    private String college;

    @Size(max = 100, message = "专业不能超过100个字符")
    private String major;

    @Size(max = 20, message = "年级不能超过20个字符")
    private String grade;
}

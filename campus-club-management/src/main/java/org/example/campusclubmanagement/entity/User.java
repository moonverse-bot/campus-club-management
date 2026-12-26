package org.example.campusclubmanagement.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 用户实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("user")
public class User extends BaseEntity {

    private String username;

    @JsonIgnore
    private String password;

    private String nickname;

    private String realName;

    private Integer gender;

    private String avatar;

    private String phone;

    private String email;

    private String college;

    private String major;

    private String grade;

    private Integer status;

    /** Token版本号，递增后旧Token立即失效 */
    private Integer tokenVersion;

    private LocalDateTime lastLoginTime;

    private LocalDateTime lastActiveTime;
}

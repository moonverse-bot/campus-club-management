package org.example.campusclubmanagement.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 社团成员展示VO（不包含手机号等隐私字段）
 */
@Data
public class ClubMemberVO implements Serializable {

    private Long id;

    private Long clubId;

    private Long userId;

    private String username;

    private String realName;

    private String nickname;

    private String college;

    private String major;

    private String grade;

    private Long departmentId;

    private String departmentName;

    private String position;

    private LocalDate joinDate;

    private Integer status;

    private String remark;

    private LocalDateTime createTime;
}

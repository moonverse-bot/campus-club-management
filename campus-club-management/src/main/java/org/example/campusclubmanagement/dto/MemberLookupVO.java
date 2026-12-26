package org.example.campusclubmanagement.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 按学号查找到的可添加用户信息
 */
@Data
public class MemberLookupVO implements Serializable {

    private Long id;

    private String username;

    private String realName;

    private String college;

    private String major;

    private String grade;
}

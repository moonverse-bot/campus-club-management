package org.example.campusclubmanagement.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 当前用户所在的社团及职位信息
 */
@Data
public class CurrentClubVO implements Serializable {

    private Long clubId;

    private String clubName;

    private Long departmentId;

    private String position;
}

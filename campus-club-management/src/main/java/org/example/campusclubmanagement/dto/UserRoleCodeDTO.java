package org.example.campusclubmanagement.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 用户角色编码，用于批量查询角色避免 N+1
 */
@Data
public class UserRoleCodeDTO implements Serializable {

    private Long userId;

    private String roleCode;
}

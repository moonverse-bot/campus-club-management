package org.example.campusclubmanagement.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.example.campusclubmanagement.dto.UserRoleCodeDTO;
import org.example.campusclubmanagement.entity.UserRole;

import java.util.List;

@Mapper
public interface UserRoleMapper extends BaseMapper<UserRole> {

    @Select("SELECT r.role_code FROM user_role ur " +
            "LEFT JOIN role r ON ur.role_id = r.id " +
            "WHERE ur.user_id = #{userId} AND r.deleted = 0")
    List<String> findRoleCodesByUserId(Long userId);

    /**
     * 批量查询多个用户的角色编码，用于列表展示避免 N+1
     */
    @Select("<script>" +
            "SELECT ur.user_id AS userId, r.role_code AS roleCode FROM user_role ur " +
            "LEFT JOIN role r ON ur.role_id = r.id " +
            "WHERE r.deleted = 0 AND ur.user_id IN " +
            "<foreach collection='userIds' item='userId' open='(' separator=',' close=')'>#{userId}</foreach>" +
            "</script>")
    List<UserRoleCodeDTO> findRoleCodesByUserIds(@Param("userIds") List<Long> userIds);
}

package org.example.campusclubmanagement.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.example.campusclubmanagement.dto.CurrentClubVO;
import org.example.campusclubmanagement.entity.ClubMember;

import java.util.List;

@Mapper
public interface ClubMemberMapper extends BaseMapper<ClubMember> {

    @Select("""
            SELECT cm.club_id, c.club_name, cm.department_id, cm.position
            FROM club_member cm
            INNER JOIN club c ON c.id = cm.club_id AND c.deleted = 0
            WHERE cm.user_id = #{userId} AND cm.status = 1 AND cm.deleted = 0
            ORDER BY cm.club_id, cm.id
            """)
    List<CurrentClubVO> selectCurrentClubs(@Param("userId") Long userId);
}

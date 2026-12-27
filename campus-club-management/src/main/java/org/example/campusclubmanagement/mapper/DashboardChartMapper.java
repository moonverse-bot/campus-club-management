package org.example.campusclubmanagement.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.example.campusclubmanagement.dto.ChartItemVO;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 首页图表聚合查询
 */
@Mapper
public interface DashboardChartMapper {

    @Select("SELECT IFNULL(NULLIF(TRIM(category), ''), '未分类') AS name, COUNT(*) AS value "
            + "FROM club WHERE deleted = 0 GROUP BY name ORDER BY value DESC")
    List<ChartItemVO> selectClubCategoryStats();

    @Select("SELECT CAST(status AS CHAR) AS name, COUNT(*) AS value "
            + "FROM activity WHERE deleted = 0 AND approval_status = 1 GROUP BY status ORDER BY status")
    List<ChartItemVO> selectActivityStatusStats();

    @Select("SELECT DATE_FORMAT(start_time, '%Y-%m') AS name, COUNT(*) AS value "
            + "FROM activity WHERE deleted = 0 AND approval_status = 1 "
            + "AND start_time IS NOT NULL AND start_time >= #{start} "
            + "GROUP BY name ORDER BY name")
    List<ChartItemVO> selectMonthlyActivityStats(@Param("start") LocalDateTime start);

    @Select("SELECT CAST(status AS CHAR) AS name, COUNT(*) AS value "
            + "FROM activity_registration WHERE deleted = 0 AND user_id = #{userId} "
            + "GROUP BY status ORDER BY status")
    List<ChartItemVO> selectMyRegistrationStats(@Param("userId") Long userId);

    @Select("SELECT CAST(status AS CHAR) AS name, COUNT(*) AS value "
            + "FROM activity_funding_application WHERE deleted = 0 GROUP BY status ORDER BY status")
    List<ChartItemVO> selectFundingStatusStats();
}

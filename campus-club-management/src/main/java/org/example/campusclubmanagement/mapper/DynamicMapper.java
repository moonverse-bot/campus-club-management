package org.example.campusclubmanagement.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
import org.example.campusclubmanagement.entity.Dynamic;

@Mapper
public interface DynamicMapper extends BaseMapper<Dynamic> {

    @Update("UPDATE dynamic SET like_count = like_count + 1 WHERE id = #{id} AND deleted = 0")
    int increaseLikeCount(@Param("id") Long id);

    @Update("UPDATE dynamic SET like_count = like_count - 1 "
            + "WHERE id = #{id} AND deleted = 0 AND like_count > 0")
    int decreaseLikeCount(@Param("id") Long id);

    @Update("UPDATE dynamic SET comment_count = comment_count + 1 WHERE id = #{id} AND deleted = 0")
    int increaseCommentCount(@Param("id") Long id);

    @Update("UPDATE dynamic SET comment_count = comment_count - 1 "
            + "WHERE id = #{id} AND deleted = 0 AND comment_count > 0")
    int decreaseCommentCount(@Param("id") Long id);
}

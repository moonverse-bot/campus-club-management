package org.example.campusclubmanagement.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 动态点赞（取消点赞为物理删除，不做逻辑删除）
 */
@Data
@TableName("dynamic_like")
public class DynamicLike {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long dynamicId;

    private Long userId;

    private LocalDateTime createTime;
}

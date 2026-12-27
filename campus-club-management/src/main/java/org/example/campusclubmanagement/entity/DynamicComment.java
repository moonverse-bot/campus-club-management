package org.example.campusclubmanagement.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 动态评论
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("dynamic_comment")
public class DynamicComment extends BaseEntity {

    private Long dynamicId;

    private Long userId;

    private String content;
}

package org.example.campusclubmanagement.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 动态实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("dynamic")
public class Dynamic extends BaseEntity {

    /** 为空表示校园级动态 */
    private Long clubId;

    private Long userId;

    @NotBlank(message = "动态内容不能为空")
    private String content;

    private String images;

    private Integer likeCount;

    private Integer commentCount;
}

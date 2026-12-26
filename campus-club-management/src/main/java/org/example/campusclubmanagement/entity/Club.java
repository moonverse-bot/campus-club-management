package org.example.campusclubmanagement.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 社团实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("club")
public class Club extends BaseEntity {

    @NotBlank(message = "社团名称不能为空")
    private String clubName;

    @NotBlank(message = "社团编码不能为空")
    private String clubCode;

    private String description;

    private String logo;

    private String category;

    private String advisor;

    private Long presidentId;

    private Integer memberCount;

    private Integer status;

    /** 社长姓名，仅在社团详情中填充 */
    @TableField(exist = false)
    private String presidentName;
}

package org.example.campusclubmanagement.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 更新活动请求，未传字段沿用原值；参与人数、组织者、审批信息不可由客户端设置
 */
@Data
public class ActivityUpdateDTO implements Serializable {

    @NotNull(message = "活动ID不能为空")
    private Long id;

    @Min(value = 1, message = "负责社团不合法")
    private Long clubId;

    @NotBlank(message = "活动标题不能为空")
    @Size(max = 200, message = "活动标题不能超过200个字符")
    private String title;

    @Size(max = 65535, message = "活动内容过长")
    private String content;

    @Size(max = 255, message = "封面图片地址不能超过255个字符")
    private String coverImage;

    @Size(max = 200, message = "活动地点不能超过200个字符")
    private String location;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    /** 报名截止时间，传 null 表示清空（按开始时间处理） */
    private LocalDateTime registrationDeadline;

    @Min(value = 0, message = "最大参与人数不能小于0")
    @Max(value = 100000, message = "最大参与人数过大")
    private Integer maxParticipants;

    @Min(value = 0, message = "活动状态无效")
    @Max(value = 3, message = "活动状态无效")
    private Integer status;
}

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
 * 新增活动请求，服务端字段（参与人数、组织者、审批信息）不可由客户端设置
 */
@Data
public class ActivityCreateDTO implements Serializable {

    @NotNull(message = "负责社团不能为空")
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

    @NotNull(message = "活动开始时间不能为空")
    private LocalDateTime startTime;

    @NotNull(message = "活动结束时间不能为空")
    private LocalDateTime endTime;

    /** 报名截止时间，可为空，不为空时不能晚于开始时间 */
    private LocalDateTime registrationDeadline;

    @Min(value = 0, message = "最大参与人数不能小于0")
    @Max(value = 100000, message = "最大参与人数过大")
    private Integer maxParticipants;

    @Min(value = 0, message = "活动状态无效")
    @Max(value = 3, message = "活动状态无效")
    private Integer status;
}

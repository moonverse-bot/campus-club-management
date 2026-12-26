package org.example.campusclubmanagement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 发布公告请求，clubId 为空表示全校公告
 */
@Data
public class AnnouncementCreateDTO implements Serializable {

    private Long clubId;

    @NotBlank(message = "公告标题不能为空")
    @Size(max = 200, message = "公告标题不能超过200个字符")
    private String title;

    @NotBlank(message = "公告内容不能为空")
    @Size(max = 5000, message = "公告内容不能超过5000个字符")
    private String content;

    private Integer isTop;
}

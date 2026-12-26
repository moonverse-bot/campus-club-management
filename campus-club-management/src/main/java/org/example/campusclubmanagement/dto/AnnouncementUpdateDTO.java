package org.example.campusclubmanagement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 更新公告请求，仅允许修改标题、内容与置顶
 */
@Data
public class AnnouncementUpdateDTO implements Serializable {

    @NotNull(message = "公告ID不能为空")
    private Long id;

    @NotBlank(message = "公告标题不能为空")
    @Size(max = 200, message = "公告标题不能超过200个字符")
    private String title;

    @NotBlank(message = "公告内容不能为空")
    @Size(max = 5000, message = "公告内容不能超过5000个字符")
    private String content;

    private Integer isTop;
}

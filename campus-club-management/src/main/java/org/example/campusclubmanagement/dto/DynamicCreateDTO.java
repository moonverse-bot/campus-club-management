package org.example.campusclubmanagement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 发布动态请求，clubId 为空表示校园级动态
 */
@Data
public class DynamicCreateDTO implements Serializable {

    private Long clubId;

    @NotBlank(message = "动态内容不能为空")
    @Size(max = 500, message = "动态内容不能超过500个字符")
    private String content;

    @Size(max = 1000, message = "图片地址不能超过1000个字符")
    private String images;
}

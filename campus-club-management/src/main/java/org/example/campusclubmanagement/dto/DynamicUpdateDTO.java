package org.example.campusclubmanagement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 更新动态请求，仅允许修改内容与图片
 */
@Data
public class DynamicUpdateDTO implements Serializable {

    @NotNull(message = "动态ID不能为空")
    private Long id;

    @NotBlank(message = "动态内容不能为空")
    @Size(max = 500, message = "动态内容不能超过500个字符")
    private String content;

    @Size(max = 1000, message = "图片地址不能超过1000个字符")
    private String images;
}

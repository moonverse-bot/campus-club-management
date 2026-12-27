package org.example.campusclubmanagement.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 取消活动请求
 */
@Data
public class ActivityCancelDTO implements Serializable {

    @Size(max = 500, message = "取消原因不能超过500个字符")
    private String reason;
}

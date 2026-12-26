package org.example.campusclubmanagement.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 提交入社申请请求
 */
@Data
public class ClubJoinApplicationCreateDTO implements Serializable {

    @NotNull(message = "社团ID不能为空")
    private Long clubId;

    @Size(max = 500, message = "申请理由不能超过500个字符")
    private String reason;
}

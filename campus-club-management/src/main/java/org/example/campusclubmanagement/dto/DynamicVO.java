package org.example.campusclubmanagement.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;
import org.example.campusclubmanagement.entity.Dynamic;

/**
 * 动态响应，附带当前用户的点赞状态
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class DynamicVO extends Dynamic {

    private Boolean liked;
}

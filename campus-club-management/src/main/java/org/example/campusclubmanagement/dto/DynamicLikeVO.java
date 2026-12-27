package org.example.campusclubmanagement.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 点赞/取消点赞结果
 */
@Data
public class DynamicLikeVO implements Serializable {

    private Boolean liked;

    private Integer likeCount;
}

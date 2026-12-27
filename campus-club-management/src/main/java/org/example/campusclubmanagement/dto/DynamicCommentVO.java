package org.example.campusclubmanagement.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 动态评论响应
 */
@Data
public class DynamicCommentVO implements Serializable {

    private Long id;

    private Long dynamicId;

    private Long userId;

    private String username;

    private String realName;

    private String nickname;

    private String avatar;

    private String content;

    private LocalDateTime createTime;
}

package org.example.campusclubmanagement.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 公告展示VO
 */
@Data
public class AnnouncementVO implements Serializable {

    private Long id;

    private String title;

    private String content;

    private Integer isTop;

    private LocalDateTime createTime;

    private Long clubId;

    private Long publisherId;

    /** 发布人姓名，包含昵称/学号兜底 */
    private String publisherName;

    /** 所属社团名称，全校公告为空 */
    private String clubName;
}

package org.example.campusclubmanagement.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 文件上传结果
 */
@Data
public class FileUploadVO implements Serializable {

    /** 带 context-path 的相对访问地址，例如 /api/uploads/20261227/uuid.png */
    private String url;

    private String originalName;

    private Long size;

    private String contentType;
}

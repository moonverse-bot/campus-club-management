package org.example.campusclubmanagement.service;

import org.example.campusclubmanagement.dto.FileUploadVO;
import org.springframework.web.multipart.MultipartFile;

/**
 * 文件存储服务
 */
public interface FileStorageService {

    FileUploadVO upload(MultipartFile file);
}

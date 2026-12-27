package org.example.campusclubmanagement.service.impl;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.example.campusclubmanagement.dto.FileUploadVO;
import org.example.campusclubmanagement.exception.BusinessException;
import org.example.campusclubmanagement.service.FileStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 图片上传与本地存储
 */
@Slf4j
@Service
public class FileStorageServiceImpl implements FileStorageService {

    private static final long MAX_SIZE = 5 * 1024 * 1024L;

    /** 扩展名 -> 允许的 Content-Type */
    private static final Map<String, Set<String>> ALLOWED_TYPES = Map.of(
            "jpg", Set.of("image/jpeg"),
            "jpeg", Set.of("image/jpeg"),
            "png", Set.of("image/png"),
            "gif", Set.of("image/gif")
    );

    @Value("${app.upload.dir:./uploads}")
    private String uploadDir;

    @Value("${server.servlet.context-path:}")
    private String contextPath;

    private Path root;

    @PostConstruct
    void init() {
        this.root = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @Override
    public FileUploadVO upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("上传文件不能为空");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BusinessException("上传文件不能超过5MB");
        }
        String originalName = StringUtils.cleanPath(
                file.getOriginalFilename() == null ? "" : file.getOriginalFilename());
        if (originalName.isBlank()) {
            throw new BusinessException("文件名不能为空");
        }
        if (originalName.contains("..")) {
            throw new BusinessException("文件名不合法");
        }
        String extension = extensionOf(originalName);
        Set<String> allowedContentTypes = ALLOWED_TYPES.get(extension);
        if (allowedContentTypes == null) {
            throw new BusinessException("仅支持 jpg、jpeg、png、gif 格式的图片");
        }
        String contentType = file.getContentType();
        if (contentType == null
                || !allowedContentTypes.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new BusinessException("文件类型与扩展名不匹配");
        }
        if (!isImage(file)) {
            throw new BusinessException("文件内容不是有效的图片");
        }

        String day = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String storedName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        Path targetDir = root.resolve(day).normalize();
        Path target = targetDir.resolve(storedName).normalize();
        if (!target.startsWith(root)) {
            throw new BusinessException("文件保存路径不合法");
        }
        try {
            Files.createDirectories(targetDir);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            log.error("保存上传文件失败：{}", target, e);
            throw new BusinessException("文件保存失败，请稍后重试");
        }

        FileUploadVO vo = new FileUploadVO();
        vo.setUrl(buildUrl(day, storedName));
        vo.setOriginalName(Paths.get(originalName).getFileName().toString());
        vo.setSize(file.getSize());
        vo.setContentType(contentType);
        return vo;
    }

    private boolean isImage(MultipartFile file) {
        try (InputStream inputStream = file.getInputStream()) {
            BufferedImage image = ImageIO.read(inputStream);
            return image != null && image.getWidth() > 0 && image.getHeight() > 0;
        } catch (IOException e) {
            return false;
        }
    }

    private String extensionOf(String fileName) {
        int index = fileName.lastIndexOf('.');
        if (index < 0 || index == fileName.length() - 1) {
            throw new BusinessException("文件缺少扩展名，仅支持 jpg、jpeg、png、gif 格式的图片");
        }
        return fileName.substring(index + 1).toLowerCase(Locale.ROOT);
    }

    private String buildUrl(String day, String storedName) {
        String base = contextPath == null ? "" : contextPath;
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + "/uploads/" + day + "/" + storedName;
    }
}

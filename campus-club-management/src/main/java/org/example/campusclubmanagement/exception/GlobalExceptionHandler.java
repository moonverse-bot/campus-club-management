package org.example.campusclubmanagement.exception;

import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.example.campusclubmanagement.common.Result;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 全局异常处理
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public Result<?> handleBusinessException(BusinessException e) {
        log.error("业务异常：{}", e.getMessage());
        return Result.error(e.getCode(), e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<?> handleValidException(MethodArgumentNotValidException e) {
        org.springframework.validation.FieldError fieldError = e.getBindingResult().getFieldError();
        if (fieldError == null) {
            return Result.error(400, "参数校验失败");
        }
        if (fieldError.isBindingFailure() || "typeMismatch".equals(fieldError.getCode())) {
            return Result.error(400, "参数「" + fieldError.getField() + "」格式不正确");
        }
        return Result.error(400, fieldError.getDefaultMessage());
    }

    @ExceptionHandler(BindException.class)
    public Result<?> handleBindException(BindException e) {
        org.springframework.validation.FieldError fieldError = e.getBindingResult().getFieldError();
        if (fieldError == null) {
            return Result.error(400, "参数绑定失败");
        }
        // 类型转换失败时返回中文友好提示，避免暴露 Spring 内部转换信息
        if (fieldError.isBindingFailure() || "typeMismatch".equals(fieldError.getCode())) {
            return Result.error(400, "参数「" + fieldError.getField() + "」格式不正确");
        }
        return Result.error(400, fieldError.getDefaultMessage());
    }

    /**
     * 请求体 JSON 解析失败
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public Result<?> handleMessageNotReadable(HttpMessageNotReadableException e) {
        log.warn("请求体解析失败：{}", e.getMessage());
        return Result.error(400, "请求体格式不正确，请检查提交内容");
    }

    /**
     * 路径变量或查询参数类型不匹配
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public Result<?> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return Result.error(400, "参数「" + e.getName() + "」格式不正确");
    }

    /**
     * 缺少必需的请求参数
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public Result<?> handleMissingParameter(MissingServletRequestParameterException e) {
        return Result.error(400, "缺少必要参数「" + e.getParameterName() + "」");
    }

    /**
     * 方法参数上的约束校验失败
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public Result<?> handleConstraintViolation(ConstraintViolationException e) {
        String message = e.getConstraintViolations() == null || e.getConstraintViolations().isEmpty()
                ? "参数校验失败"
                : e.getConstraintViolations().iterator().next().getMessage();
        return Result.error(400, message);
    }

    /**
     * 唯一键冲突等数据库重复写入
     */
    @ExceptionHandler(DuplicateKeyException.class)
    public Result<?> handleDuplicateKey(DuplicateKeyException e) {
        log.warn("数据重复：{}", e.getMessage());
        return Result.error(400, "数据已存在，请勿重复提交");
    }

    /**
     * 请求的接口不存在（例如生产环境已关闭的 Swagger 文档）
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public Result<?> handleNoResourceFound(NoResourceFoundException e) {
        return Result.error(404, "接口不存在");
    }

    /**
     * 上传文件超过大小限制
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Result<?> handleMaxUploadSize(MaxUploadSizeExceededException e) {
        log.warn("上传文件过大：{}", e.getMessage());
        return Result.error(400, "上传文件过大，单个文件不能超过5MB");
    }

    @ExceptionHandler(Exception.class)
    public Result<?> handleException(Exception e) {
        log.error("系统异常", e);
        return Result.error("系统异常，请稍后重试");
    }
}

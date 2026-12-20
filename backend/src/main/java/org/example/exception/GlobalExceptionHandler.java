package org.example.exception;

import org.example.dto.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.ErrorResponse;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 统一异常出口：任何非法输入 / 越权 / 状态冲突 / 未预料错误都变成 { code, message, data, success } 结构，
 * 前端只看 success=false + message 就能提示用户，不会看到 Java 堆栈和内部细节。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private ResponseEntity<ApiResponse<Void>> body(int status, String message) {
        return ResponseEntity.status(status).body(ApiResponse.error(status, message));
    }

    /**
     * 权限不足。@PreAuthorize 拒绝请求时抛出的是 AccessDeniedException，
     * 一旦下面有了 Exception 兜底处理，这个异常会先被兜底接住变成 500，所以必须单独处理。
     * 与 Spring Security 默认行为保持一致：已登录但没权限 → 403；未登录 → 401。
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException e) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return body(401, "请先登录");
        }
        return body(403, "没有权限执行此操作");
    }

    /**
     * Spring MVC 自带的请求错误：路径不存在（404）、请求方法不支持（405）、
     * 缺少必填参数（400）、Content-Type 不支持（415）等。它们都实现了 ErrorResponse 接口。
     * 保留它原本的状态码，只统一返回格式。
     */
    @ExceptionHandler({
            NoResourceFoundException.class,
            NoHandlerFoundException.class,
            HttpRequestMethodNotSupportedException.class,
            HttpMediaTypeNotSupportedException.class,
            HttpMediaTypeNotAcceptableException.class,
            ServletRequestBindingException.class,
            HandlerMethodValidationException.class
    })
    public ResponseEntity<ApiResponse<Void>> handleRequestError(Exception e) {
        if (!(e instanceof ErrorResponse errorResponse)) {
            return body(400, "请求参数不合法");
        }
        int status = errorResponse.getStatusCode().value();
        String message;
        switch (status) {
            case 404 -> message = "请求的接口或资源不存在";
            case 405 -> message = "该接口不支持此请求方法";
            case 415 -> message = "请求的 Content-Type 不受支持";
            case 406 -> message = "服务端无法返回请求要求的数据格式";
            default -> {
                ProblemDetail detail = errorResponse.getBody();
                message = detail == null || detail.getDetail() == null ? "请求不合法" : detail.getDetail();
            }
        }
        return body(status, message);
    }

    /**
     * 兜底：任何没有预料到的异常。只记录在服务器日志里，返回给前端的是固定提示，
     * 不包含异常信息（里面可能有 SQL、路径等内部细节）。
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception e) {
        log.error("未处理的异常：{}", e.toString(), e);
        return body(500, "服务器内部错误，请稍后重试");
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiResponse<Void>> handleApi(ApiException e) {
        return body(e.getStatus(), e.getMessage());
    }

    /** @Valid 校验失败：把第一条字段错误信息返回给前端 */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(err -> err.getDefaultMessage())
                .orElse("请求参数不合法");
        return body(400, message);
    }

    /** 请求体缺失 / JSON 格式错误 */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleBadBody(HttpMessageNotReadableException e) {
        return body(400, "请求参数格式不正确");
    }

    /** ?page=abc 这种类型不匹配 */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return body(400, "参数 " + e.getName() + " 格式不正确");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> handleIllegalArgument(IllegalArgumentException e) {
        return body(400, e.getMessage() == null ? "非法参数" : e.getMessage());
    }
}

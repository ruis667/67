package org.example.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.dto.ApiResponse;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * 统一返回格式：把 Controller 返回的对象自动包成 { code, message, data, success }。
 *
 * 只包装 2xx —— 错误响应已经由 GlobalExceptionHandler 输出 {success:false,message}，
 * 再包一层反而会丢掉 message。
 */
@RestControllerAdvice
public class ApiResponseAdvice implements ResponseBodyAdvice<Object> {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return true;
    }

    @Override
    public Object beforeBodyWrite(Object body,
                                  MethodParameter returnType,
                                  MediaType selectedContentType,
                                  Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                  ServerHttpRequest request,
                                  ServerHttpResponse response) {

        // 已经是统一格式的，不再二次包装
        if (body instanceof ApiResponse) {
            return body;
        }

        // 接口文档（springdoc）的响应有自己的结构，不能套壳，否则序列化会失败
        String uri = request.getURI().getPath();
        if (uri.contains("/v3/api-docs") || uri.contains("/swagger-ui")) {
            return body;
        }

        int status = 200;
        if (response instanceof ServletServerHttpResponse servletResponse) {
            status = servletResponse.getServletResponse().getStatus();
        }
        // 错误响应保持 GlobalExceptionHandler 的原样
        if (status >= 400) {
            return body;
        }

        // SpringDoc 等框架返回的 String 不能直接替换成对象（消息转换器不匹配）
        if (body instanceof String) {
            return body;
        }

        return ApiResponse.ok(body);
    }
}

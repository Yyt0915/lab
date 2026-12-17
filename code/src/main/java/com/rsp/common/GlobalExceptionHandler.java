package com.rsp.common;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Object> biz(ApiException e) {
        return ResponseEntity.status(e.err.http).body(R.fail(e.err.code, e.getMessage()));
    }

    /** @PreAuthorize 拒绝时抛的是 AccessDeniedException，必须单独映射成 40301 */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Object> denied(AccessDeniedException e) {
        return ResponseEntity.status(403).body(R.fail(Err.FORBID.code, "无权限访问该接口"));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Object> unauth(AuthenticationException e) {
        return ResponseEntity.status(401).body(R.fail(Err.UNAUTH.code, "未登录或令牌失效"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> other(Exception e) {
        e.printStackTrace();
        return ResponseEntity.status(500).body(R.fail(Err.SERVER.code, "服务异常"));
    }
}

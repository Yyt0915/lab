package com.rsp.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rsp.entity.User;
import com.rsp.mapper.PermissionMapper;
import com.rsp.mapper.UserMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class JwtFilter extends OncePerRequestFilter {

    public static final ConcurrentHashMap<String, Long> BLACK = new ConcurrentHashMap<>();

    private final JwtUtil jwt;
    private final UserMapper userMapper;
    private final PermissionMapper permissionMapper;
    private final ObjectMapper json;

    public JwtFilter(JwtUtil jwt, UserMapper userMapper, PermissionMapper permissionMapper, ObjectMapper json) {
        this.jwt = jwt;
        this.userMapper = userMapper;
        this.permissionMapper = permissionMapper;
        this.json = json;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws ServletException, IOException {

        String header = req.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);

            Long expireAt = BLACK.get(token);
            if (expireAt != null && expireAt > System.currentTimeMillis()) {
                write(resp, 401, Err.UNAUTH.code, "令牌已失效，请重新登录");
                return;
            }

            Long userId;
            try {
                userId = jwt.parse(token);
            } catch (Exception e) {
                write(resp, 401, Err.UNAUTH.code, "未登录或令牌失效");
                return;
            }

            User user = userMapper.selectById(userId);
            if (user == null || user.getStatus() == null || user.getStatus() != 0) {
                write(resp, 403, Err.DISABLED.code, "账号被禁用或注销");
                return;
            }

            List<SimpleGrantedAuthority> authorities = permissionMapper.permCodes(userId).stream()
                    .map(SimpleGrantedAuthority::new)
                    .toList();
            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken(userId, null, authorities));
            UserCtx.set(userId);
        }

        try {
            chain.doFilter(req, resp);
        } finally {
            UserCtx.clear();
        }
    }

    private void write(HttpServletResponse resp, int http, String code, String message) throws IOException {
        resp.setStatus(http);
        resp.setContentType("application/json;charset=UTF-8");
        resp.getWriter().write(json.writeValueAsString(R.fail(code, message)));
    }
}
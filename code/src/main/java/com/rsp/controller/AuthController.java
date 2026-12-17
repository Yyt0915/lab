package com.rsp.controller;

import com.rsp.common.R;
import com.rsp.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    public record RegisterReq(String username, String password, String nickname, Long classId) {}
    public record LoginReq(String username, String password) {}
    public record ProfileReq(String nickname, Long avatarAssetId) {}
    public record PwdReq(String oldPassword, String newPassword) {}

    private final AuthService service;

    public AuthController(AuthService s) { this.service = s; }

    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody RegisterReq r) {
        return R.ok(service.register(r.username(), r.password(), r.nickname(), r.classId()));
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody LoginReq r) {
        return R.ok(service.login(r.username(), r.password()));
    }

    @PostMapping("/logout")
    public Map<String, Object> logout(HttpServletRequest req) {
        String h = req.getHeader("Authorization");
        if (h != null && h.startsWith("Bearer ")) service.logout(h.substring(7));
        return R.ok(null);
    }

    @GetMapping("/me")
    public Map<String, Object> me() { return R.ok(service.me()); }

    @PutMapping("/profile")
    public Map<String, Object> profile(@RequestBody ProfileReq r) {
        service.profile(r.nickname(), r.avatarAssetId());
        return R.ok(null);
    }

    @PutMapping("/password")
    public Map<String, Object> password(@RequestBody PwdReq r) {
        service.changePassword(r.oldPassword(), r.newPassword());
        return R.ok(null);
    }
}
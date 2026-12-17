package com.rsp.controller;

import com.rsp.common.R;
import com.rsp.service.UserService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasAuthority('user:manage')")
public class AdminUserController {

    public record StatusReq(Integer status) {}
    public record RolesReq(List<Long> roleIds) {}
    public record ResetReq(String newPassword) {}

    private final UserService service;

    public AdminUserController(UserService s) { this.service = s; }

    @GetMapping
    public Map<String, Object> list(@RequestParam(defaultValue = "1") long page,
                                    @RequestParam(defaultValue = "10") long size,
                                    @RequestParam(required = false) String keyword,
                                    @RequestParam(required = false) Integer status,
                                    @RequestParam(required = false) Long classId) {
        return R.ok(service.page(page, Math.min(size, 50), keyword, status, classId));
    }

    @PutMapping("/{id}/status")
    public Map<String, Object> status(@PathVariable Long id, @RequestBody StatusReq r) {
        service.status(id, r.status());
        return R.ok(null);
    }

    @PutMapping("/{id}/roles")
    public Map<String, Object> roles(@PathVariable Long id, @RequestBody RolesReq r) {
        service.roles(id, r.roleIds());
        return R.ok(null);
    }

    @PutMapping("/{id}/reset-password")
    public Map<String, Object> reset(@PathVariable Long id, @RequestBody ResetReq r) {
        service.resetPassword(id, r.newPassword());
        return R.ok(null);
    }
}
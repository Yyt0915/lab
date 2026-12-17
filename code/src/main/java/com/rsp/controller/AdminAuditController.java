package com.rsp.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rsp.common.PageResult;
import com.rsp.common.R;
import com.rsp.entity.AuditLog;
import com.rsp.mapper.AuditLogMapper;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/audit-logs")
@PreAuthorize("hasAuthority('audit:view')")
public class AdminAuditController {

    private final AuditLogMapper mapper;

    public AdminAuditController(AuditLogMapper m) { this.mapper = m; }

    @GetMapping
    public Map<String, Object> list(@RequestParam(defaultValue = "1") long page,
                                    @RequestParam(defaultValue = "10") long size,
                                    @RequestParam(required = false) String objectType) {
        Page<AuditLog> p = mapper.selectPage(new Page<>(page, Math.min(size, 50)),
                Wrappers.<AuditLog>lambdaQuery()
                        .eq(objectType != null, AuditLog::getObjectType, objectType)
                        .orderByDesc(AuditLog::getAuditId));
        return R.ok(new PageResult<>(p.getRecords(), p.getTotal(), page, size));
    }
}
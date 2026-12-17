package com.rsp.controller;

import com.rsp.common.R;
import com.rsp.entity.SourceMaterial;
import com.rsp.service.SourceService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 史料来源维护接口（题库域，新增，不修改已定契约接口）。 */
@RestController
@RequestMapping("/api/admin/sources")
@PreAuthorize("hasAuthority('question:manage')")
public class AdminSourceController {

    private final SourceService service;

    public AdminSourceController(SourceService s) { this.service = s; }

    @GetMapping
    public Map<String, Object> list(@RequestParam(defaultValue = "1") long page,
                                    @RequestParam(defaultValue = "10") long size,
                                    @RequestParam(required = false) String keyword,
                                    @RequestParam(required = false) Integer sourceType) {
        return R.ok(service.list(page, Math.min(size, 50), keyword, sourceType));
    }

    @GetMapping("/{id}")
    public Map<String, Object> detail(@PathVariable Long id) {
        return R.ok(service.get(id));
    }

    @PostMapping
    public Map<String, Object> create(@RequestBody SourceMaterial s) {
        return R.ok(R.m("sourceId", service.create(s)));
    }

    @PutMapping("/{id}")
    public Map<String, Object> update(@PathVariable Long id, @RequestBody SourceMaterial s) {
        s.setSourceId(id);
        service.update(s);
        return R.ok(null);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> delete(@PathVariable Long id) {
        service.delete(id);
        return R.ok(null);
    }
}

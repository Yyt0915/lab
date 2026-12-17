package com.rsp.controller;

import com.rsp.common.R;
import com.rsp.entity.KnowledgePoint;
import com.rsp.service.KnowledgeService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 知识点维护接口（题库域，新增，不修改已定契约接口）。 */
@RestController
@RequestMapping("/api/admin/knowledge-points")
@PreAuthorize("hasAuthority('question:manage')")
public class AdminKnowledgeController {

    private final KnowledgeService service;

    public AdminKnowledgeController(KnowledgeService s) { this.service = s; }

    @GetMapping
    public Map<String, Object> list(@RequestParam(defaultValue = "1") long page,
                                    @RequestParam(defaultValue = "10") long size,
                                    @RequestParam(required = false) Long chapterId,
                                    @RequestParam(required = false) String keyword) {
        return R.ok(service.list(page, Math.min(size, 50), chapterId, keyword));
    }

    @GetMapping("/{id}")
    public Map<String, Object> detail(@PathVariable Long id) {
        return R.ok(service.get(id));
    }

    @PostMapping
    public Map<String, Object> create(@RequestBody KnowledgePoint k) {
        return R.ok(R.m("knowledgeId", service.create(k)));
    }

    @PutMapping("/{id}")
    public Map<String, Object> update(@PathVariable Long id, @RequestBody KnowledgePoint k) {
        k.setKnowledgeId(id);
        service.update(k);
        return R.ok(null);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> delete(@PathVariable Long id) {
        service.delete(id);
        return R.ok(null);
    }
}

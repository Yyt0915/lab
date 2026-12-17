package com.rsp.controller;

import com.rsp.common.R;
import com.rsp.entity.Level;
import com.rsp.entity.LevelQuestion;
import com.rsp.service.LevelService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/levels")
@PreAuthorize("hasAuthority('level:manage')")
public class AdminLevelController {

    public record LevelReq(Level level, List<LevelQuestion> items) {}

    private final LevelService service;

    public AdminLevelController(LevelService s) { this.service = s; }

    @GetMapping
    public Map<String, Object> list(@RequestParam(required = false) Long chapterId,
                                    @RequestParam(required = false) Integer status) {
        return R.ok(service.list(chapterId, status));
    }

    @GetMapping("/{id}")
    public Map<String, Object> detail(@PathVariable Long id) {
        return R.ok(service.detail(id));
    }

    @PostMapping
    public Map<String, Object> create(@RequestBody LevelReq r) {
        return R.ok(R.m("levelId", service.create(r.level(), r.items())));
    }

    /** 修改 / 发布（status=1）/ 下架（status=2）都走这一个接口，与契约表 10 一致 */
    @PutMapping("/{id}")
    public Map<String, Object> update(@PathVariable Long id, @RequestBody LevelReq r) {
        r.level().setLevelId(id);
        service.update(r.level(), r.items());
        return R.ok(null);
    }
}